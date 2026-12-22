//! Slots para Windows: bandeja, atajos globales, captura del portapapeles y ventanas.
//! Las reglas de datos viven en `datos.rs`.

mod datos;
mod log;
mod paste;
mod portapapeles;

use datos::{Accion, Contenido, Datos};
use serde::Serialize;
use std::path::PathBuf;
use std::sync::atomic::{AtomicIsize, AtomicU32, AtomicU64, Ordering};
use std::sync::Mutex;
use std::thread::sleep;
use std::time::Duration;
use tauri::menu::{Menu, MenuItem};
use tauri::tray::{MouseButton, MouseButtonState, TrayIconBuilder, TrayIconEvent};
use tauri::{AppHandle, Emitter, LogicalSize, Manager, PhysicalPosition, Theme, WindowEvent};
use tauri_plugin_autostart::ManagerExt;
use tauri_plugin_global_shortcut::{GlobalShortcutExt, Shortcut, ShortcutState};

struct Estado {
    datos: Mutex<Datos>,
    carpeta: PathBuf,
    /// Número de secuencia de lo que escribimos nosotros: no va al historial.
    ignorar: AtomicU32,
    /// Ventana que estaba adelante al abrir el panel.
    previa: AtomicIsize,
    /// Atajos registrados y qué hace cada uno.
    atajos: Mutex<Vec<(Shortcut, Atajo)>>,
    fallidos: Mutex<Vec<String>>,
    turno_aviso: AtomicU64,
}

#[derive(Clone, Copy)]
enum Atajo {
    Panel,
    Pegar(usize),
    Guardar(usize),
}

impl Estado {
    fn imagenes(&self) -> PathBuf {
        self.carpeta.join("imagenes")
    }
    fn archivo(&self) -> PathBuf {
        self.carpeta.join("slots.json")
    }
}

#[derive(Serialize, Clone)]
struct Vista {
    datos: Datos,
    atajos_fallidos: Vec<String>,
    version: &'static str,
}

fn vista(app: &AppHandle) -> Vista {
    let e = app.state::<Estado>();
    let mut datos = e.datos.lock().unwrap().clone();
    // La interfaz no necesita textos enormes.
    for item in &mut datos.historial {
        if let Contenido::Texto(t) = &mut item.contenido {
            if let Some((corte, _)) = t.char_indices().nth(600) {
                t.truncate(corte);
            }
        }
    }
    let atajos_fallidos = e.fallidos.lock().unwrap().clone();
    Vista { datos, atajos_fallidos, version: env!("CARGO_PKG_VERSION") }
}

/// Persiste y refresca la interfaz.
fn confirmar(app: &AppHandle) {
    let e = app.state::<Estado>();
    if let Err(err) = e.datos.lock().unwrap().guardar(&e.archivo()) {
        log!("ERROR al guardar los datos: {err}");
    }
    let _ = app.emit_to("panel", "estado", vista(app));
}

fn sonar(app: &AppHandle, bien: bool) {
    if app.state::<Estado>().datos.lock().unwrap().ajustes.sonidos {
        paste::sonar(bien);
    }
}

#[derive(Serialize, Clone)]
struct Aviso {
    clave: &'static str,
    n: Option<usize>,
    atencion: bool,
    idioma: Option<String>,
    apariencia: Option<String>,
}

/// Aviso breve arriba al centro, sin sacar el foco (equivale al aviso del notch del Mac).
fn avisar(app: &AppHandle, clave: &'static str, n: Option<usize>, atencion: bool) {
    let e = app.state::<Estado>();
    let (activos, idioma, apariencia) = {
        let d = e.datos.lock().unwrap();
        (d.ajustes.avisos, d.ajustes.idioma.clone(), d.ajustes.apariencia.clone())
    };
    if !activos && !atencion {
        return;
    }
    let Some(w) = app.get_webview_window("aviso") else { return };
    let turno = e.turno_aviso.fetch_add(1, Ordering::SeqCst) + 1;
    if let Ok(Some(m)) = w.primary_monitor() {
        let area = m.work_area();
        let ancho = (380.0 * m.scale_factor()) as i32;
        let _ = w.set_position(PhysicalPosition::new(area.position.x + (area.size.width as i32 - ancho) / 2, area.position.y + 12));
    }
    let _ = app.emit_to("aviso", "aviso", Aviso { clave, n, atencion, idioma, apariencia });
    let _ = w.show();
    let app = app.clone();
    std::thread::spawn(move || {
        sleep(Duration::from_millis(1800));
        if app.state::<Estado>().turno_aviso.load(Ordering::SeqCst) == turno {
            if let Some(w) = app.get_webview_window("aviso") {
                let _ = w.hide();
            }
        }
    });
}

fn escribir_propio(app: &AppHandle, contenido: &Contenido) -> Result<(), String> {
    let e = app.state::<Estado>();
    portapapeles::escribir(contenido, &e.imagenes())?;
    e.ignorar.store(portapapeles::secuencia(), Ordering::SeqCst);
    Ok(())
}

/// Copia y manda Ctrl+V a `destino`.
fn pegar_en(app: &AppHandle, contenido: &Contenido, destino: isize, n: Option<usize>) {
    if let Err(err) = escribir_propio(app, contenido) {
        log!("pegar: no se pudo escribir el portapapeles: {err}");
        sonar(app, false);
        avisar(app, if err == "archivo_no_esta" { "archivo_no_esta" } else { "error" }, None, true);
        return;
    }
    let programa = paste::programa(destino).unwrap_or_default();
    if paste::elevada(destino) {
        log!("pegar: {programa} corre como administrador; queda copiado");
        sonar(app, false);
        avisar(app, "copiado_sin_pegar", n, true);
        return;
    }
    sleep(Duration::from_millis(40));
    let ok = paste::pegar();
    log!("pegar en {programa}: {}", if ok { "Ctrl+V enviado" } else { "FALLÓ SendInput" });
    sonar(app, ok);
    avisar(app, if ok { "pegado" } else { "copiado_sin_pegar" }, n, !ok);
}

fn pegar_slot(app: &AppHandle, n: usize) {
    let contenido = app.state::<Estado>().datos.lock().unwrap().contenido_slot(n);
    match contenido {
        Some(c) => pegar_en(app, &c, paste::ventana_activa(), Some(n)),
        None => {
            sonar(app, false);
            avisar(app, "slot_vacio", Some(n), true);
        }
    }
}

/// Atajo de guardar: la selección actual.
fn guardar_slot(app: &AppHandle, n: usize) {
    let destino = paste::ventana_activa();
    let antes = portapapeles::secuencia();
    let copiado = !paste::elevada(destino) && paste::copiar() && (0..30).any(|_| {
        sleep(Duration::from_millis(20));
        portapapeles::secuencia() != antes
    });
    let e = app.state::<Estado>();
    let contenido = copiado.then(|| portapapeles::leer(&e.imagenes())).flatten();
    log!("guardar slot {}: {}", n + 1, if contenido.is_some() { "ok" } else { "sin selección" });
    let guardado = contenido.is_some_and(|c| e.datos.lock().unwrap().guardar_en_slot(n, c));
    sonar(app, guardado);
    avisar(app, if guardado { "guardado" } else { "sin_seleccion" }, Some(n), !guardado);
    if guardado {
        confirmar(app);
    }
}

/// Sigue lo que se copia en cualquier programa.
fn vigilar(app: AppHandle) {
    let mut ultima = portapapeles::secuencia();
    loop {
        sleep(Duration::from_millis(250));
        let actual = portapapeles::secuencia();
        if actual == ultima {
            continue;
        }
        ultima = actual;
        let e = app.state::<Estado>();
        if actual == e.ignorar.load(Ordering::SeqCst) || portapapeles::excluido() {
            continue;
        }
        if let Some(c) = portapapeles::leer(&e.imagenes()) {
            let origen = paste::programa(paste::ventana_activa()).filter(|p| p != "slots");
            e.datos.lock().unwrap().sumar_al_historial(c, origen);
            confirmar(&app);
        }
    }
}

// MARK: ventanas

fn ocultar_panel(app: &AppHandle) {
    if let Some(w) = app.get_webview_window("panel") {
        let _ = w.hide();
    }
}

fn mostrar_panel(app: &AppHandle) {
    let Some(w) = app.get_webview_window("panel") else { return };
    let e = app.state::<Estado>();
    if !w.is_visible().unwrap_or(false) {
        e.previa.store(paste::ventana_activa(), Ordering::SeqCst);
        // El panel se achica en pantallas chicas o con escala alta.
        if let Ok(Some(m)) = w.current_monitor() {
            let (area, escala) = (m.work_area(), m.scale_factor());
            let ancho = (area.size.width as f64 / escala - 24.0).min(1060.0);
            let alto = (area.size.height as f64 / escala - 24.0).min(700.0);
            let _ = w.set_size(LogicalSize::new(ancho, alto));
            let _ = w.set_position(PhysicalPosition::new(
                area.position.x + ((area.size.width as f64 - ancho * escala) / 2.0) as i32,
                area.position.y + ((area.size.height as f64 - alto * escala) / 2.0) as i32,
            ));
        }
    }
    let _ = w.show();
    let _ = w.set_focus();
    let _ = app.emit_to("panel", "abierto", vista(app));
}

fn alternar_panel(app: &AppHandle) {
    let Some(w) = app.get_webview_window("panel") else { return };
    if w.is_visible().unwrap_or(false) && w.is_focused().unwrap_or(false) {
        ocultar_panel(app);
    } else {
        mostrar_panel(app);
    }
}

// MARK: ajustes del sistema

fn registrar_atajos(app: &AppHandle) {
    let e = app.state::<Estado>();
    let ajustes = e.datos.lock().unwrap().ajustes.clone();
    let gs = app.global_shortcut();
    let _ = gs.unregister_all();
    let mut lista = vec![(ajustes.atajo_panel.clone(), Atajo::Panel)];
    lista.extend(ajustes.atajos_pegar.iter().enumerate().map(|(n, a)| (a.clone(), Atajo::Pegar(n))));
    lista.extend(ajustes.atajos_guardar.iter().enumerate().map(|(n, a)| (a.clone(), Atajo::Guardar(n))));

    let mut registrados = vec![];
    let mut fallidos = vec![];
    for (texto, que) in lista.into_iter().filter(|(t, _)| !t.is_empty()) {
        match texto.parse::<Shortcut>() {
            Ok(s) if gs.register(s).is_ok() => registrados.push((s, que)),
            _ => {
                log!("no se pudo registrar el atajo {texto} (¿lo usa otro programa?)");
                fallidos.push(texto);
            }
        }
    }
    *e.atajos.lock().unwrap() = registrados;
    *e.fallidos.lock().unwrap() = fallidos;
}

fn aplicar_ajustes(app: &AppHandle) {
    let ajustes = app.state::<Estado>().datos.lock().unwrap().ajustes.clone();
    app.set_theme(match ajustes.apariencia.as_deref() {
        Some("claro") => Some(Theme::Light),
        Some("oscuro") => Some(Theme::Dark),
        _ => None,
    });
    let auto = app.autolaunch();
    let resultado = if ajustes.iniciar_con_windows {
        auto.enable()
    } else if auto.is_enabled().unwrap_or(false) {
        auto.disable()
    } else {
        Ok(())
    };
    if let Err(err) = resultado {
        log!("inicio con Windows: {err}");
    }
}

// MARK: comandos de la interfaz

#[tauri::command]
fn estado(app: AppHandle) -> Vista {
    vista(&app)
}

#[tauri::command]
fn accion(app: AppHandle, accion: Accion) {
    let cambia_ajustes = matches!(accion, Accion::Ajustar { .. });
    app.state::<Estado>().datos.lock().unwrap().aplicar(accion);
    if cambia_ajustes {
        aplicar_ajustes(&app);
        registrar_atajos(&app);
    }
    confirmar(&app);
}

/// Clic en un slot (`n`) o en un ítem del historial (`id`). Devuelve "copiado" o "pegado".
#[tauri::command]
fn usar(app: AppHandle, n: Option<usize>, id: Option<u64>) -> Option<&'static str> {
    let e = app.state::<Estado>();
    let (contenido, pegar) = {
        let d = e.datos.lock().unwrap();
        let c = n.and_then(|n| d.contenido_slot(n)).or_else(|| id.and_then(|id| d.contenido_item(id)));
        (c?, d.ajustes.clic == "pegar")
    };
    if !pegar {
        let ok = escribir_propio(&app, &contenido).is_ok();
        sonar(&app, ok);
        return ok.then_some("copiado");
    }
    let destino = e.previa.load(Ordering::SeqCst);
    ocultar_panel(&app);
    let app = app.clone();
    std::thread::spawn(move || {
        paste::activar(destino);
        sleep(Duration::from_millis(120));
        pegar_en(&app, &contenido, destino, n);
    });
    Some("pegado")
}

/// Guarda lo que hay en el portapapeles: en el slot `n` o en el primer vacío.
#[tauri::command]
fn guardar_portapapeles(app: AppHandle, n: Option<usize>) -> Option<usize> {
    let e = app.state::<Estado>();
    let Some(c) = portapapeles::leer(&e.imagenes()) else {
        sonar(&app, false);
        return None;
    };
    let destino = {
        let mut d = e.datos.lock().unwrap();
        match n {
            Some(n) => d.guardar_en_slot(n, c).then_some(n),
            None => Some(d.guardar_en_primer_vacio(c)),
        }
    };
    sonar(&app, destino.is_some());
    confirmar(&app);
    destino
}

#[tauri::command]
fn imagen(app: AppHandle, nombre: String) -> Option<String> {
    use base64::Engine;
    // Solo nombres de archivo: nada de rutas.
    if nombre.contains(['/', '\\']) || !nombre.ends_with(".png") {
        return None;
    }
    let bytes = std::fs::read(app.state::<Estado>().imagenes().join(nombre)).ok()?;
    Some(format!("data:image/png;base64,{}", base64::engine::general_purpose::STANDARD.encode(bytes)))
}

/// Mientras se graba un atajo en Ajustes, los globales se sueltan.
#[tauri::command]
fn grabando(app: AppHandle, activo: bool) {
    if activo {
        let _ = app.global_shortcut().unregister_all();
    } else {
        registrar_atajos(&app);
        let _ = app.emit_to("panel", "estado", vista(&app));
    }
}

#[tauri::command]
fn atajos_de_fabrica(app: AppHandle) {
    {
        let e = app.state::<Estado>();
        let mut d = e.datos.lock().unwrap();
        let (pegar, guardar) = datos::atajos_de_fabrica();
        d.ajustes.atajo_panel = datos::atajo_panel_de_fabrica();
        d.ajustes.atajos_pegar = pegar;
        d.ajustes.atajos_guardar = guardar;
    }
    registrar_atajos(&app);
    confirmar(&app);
}

#[tauri::command]
fn ocultar(app: AppHandle) {
    let destino = app.state::<Estado>().previa.load(Ordering::SeqCst);
    ocultar_panel(&app);
    paste::activar(destino);
}

#[tauri::command]
fn abrir_carpeta() {
    let _ = std::process::Command::new("explorer").arg(log::carpeta()).spawn();
}

/// Borra las imágenes que ya no usa nadie.
fn limpiar_imagenes(e: &Estado) {
    let datos = e.datos.lock().unwrap();
    let en_uso = datos.imagenes_en_uso();
    let Ok(archivos) = std::fs::read_dir(e.imagenes()) else { return };
    for a in archivos.flatten() {
        if !en_uso.contains(a.file_name().to_string_lossy().as_ref()) {
            let _ = std::fs::remove_file(a.path());
        }
    }
}

pub fn run() {
    let carpeta = log::carpeta();
    let estado_inicial = Estado {
        datos: Mutex::new(Datos::cargar(&carpeta.join("slots.json"))),
        carpeta,
        ignorar: AtomicU32::new(0),
        previa: AtomicIsize::new(0),
        atajos: Mutex::new(vec![]),
        fallidos: Mutex::new(vec![]),
        turno_aviso: AtomicU64::new(0),
    };

    tauri::Builder::default()
        // Tiene que ir primero: abrir Slots de nuevo muestra el panel.
        .plugin(tauri_plugin_single_instance::init(|app, _, _| mostrar_panel(app)))
        .plugin(tauri_plugin_autostart::init(tauri_plugin_autostart::MacosLauncher::LaunchAgent, Some(vec!["--inicio"])))
        .plugin(
            tauri_plugin_global_shortcut::Builder::new()
                .with_handler(|app, atajo, evento| {
                    if evento.state() != ShortcutState::Pressed {
                        return;
                    }
                    let que = app.state::<Estado>().atajos.lock().unwrap().iter().find(|(s, _)| s == atajo).map(|x| x.1);
                    let app = app.clone();
                    match que {
                        Some(Atajo::Panel) => alternar_panel(&app),
                        Some(Atajo::Pegar(n)) => {
                            std::thread::spawn(move || pegar_slot(&app, n));
                        }
                        Some(Atajo::Guardar(n)) => {
                            std::thread::spawn(move || guardar_slot(&app, n));
                        }
                        None => {}
                    }
                })
                .build(),
        )
        .manage(estado_inicial)
        .invoke_handler(tauri::generate_handler![
            estado, accion, usar, guardar_portapapeles, imagen, grabando, atajos_de_fabrica, ocultar, abrir_carpeta
        ])
        .on_window_event(|w, evento| {
            if w.label() != "panel" {
                return;
            }
            match evento {
                // Se cierra al pasarse a otro programa, como en Mac. Windows avisa pérdidas de foco
                // momentáneas (al arrastrar la ventana o abrir un desplegable), así que se confirma.
                WindowEvent::Focused(false) => {
                    let w = w.clone();
                    std::thread::spawn(move || {
                        sleep(Duration::from_millis(150));
                        if !paste::es_nuestra(paste::ventana_activa()) {
                            let _ = w.hide();
                        }
                    });
                }
                WindowEvent::CloseRequested { api, .. } => {
                    api.prevent_close();
                    let _ = w.hide();
                }
                _ => {}
            }
        })
        .setup(|app| {
            let h = app.handle();
            log!("--- Slots {} arrancó ---", env!("CARGO_PKG_VERSION"));
            aplicar_ajustes(h);
            registrar_atajos(h);
            limpiar_imagenes(&h.state::<Estado>());

            #[cfg(windows)]
            if let Some(w) = app.get_webview_window("aviso") {
                if let Ok(hwnd) = w.hwnd() {
                    paste::sin_activar(hwnd.0 as isize);
                }
                let _ = w.set_ignore_cursor_events(true);
            }

            let ingles = match h.state::<Estado>().datos.lock().unwrap().ajustes.idioma.clone() {
                Some(i) => i == "en",
                None => !sys_locale::get_locale().unwrap_or_default().starts_with("es"),
            };
            let t = |es: &'static str, en: &'static str| if ingles { en } else { es };
            let abrir = MenuItem::with_id(app, "abrir", t("Abrir Slots", "Open Slots"), true, None::<&str>)?;
            let logs = MenuItem::with_id(app, "logs", t("Abrir carpeta de datos", "Open data folder"), true, None::<&str>)?;
            let salir = MenuItem::with_id(app, "salir", t("Salir", "Quit"), true, None::<&str>)?;
            let menu = Menu::with_items(app, &[&abrir, &logs, &salir])?;
            let mut bandeja = TrayIconBuilder::new()
                .tooltip("Slots")
                .menu(&menu)
                .show_menu_on_left_click(false)
                .on_menu_event(|app, e| match e.id.as_ref() {
                    "abrir" => mostrar_panel(app),
                    "logs" => abrir_carpeta(),
                    "salir" => app.exit(0),
                    _ => {}
                })
                .on_tray_icon_event(|icono, e| {
                    if let TrayIconEvent::Click { button: MouseButton::Left, button_state: MouseButtonState::Up, .. } = e {
                        mostrar_panel(icono.app_handle());
                    }
                });
            if let Some(i) = app.default_window_icon() {
                bandeja = bandeja.icon(i.clone());
            }
            bandeja.build(app)?;

            let vigia = h.clone();
            std::thread::spawn(move || vigilar(vigia));

            // Abierto a mano se muestra; al iniciar con Windows queda en la bandeja.
            if !std::env::args().any(|a| a == "--inicio") {
                mostrar_panel(h);
            }
            Ok(())
        })
        .run(tauri::generate_context!())
        .expect("error al iniciar Slots");
}

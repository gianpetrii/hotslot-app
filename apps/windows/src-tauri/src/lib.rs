//! Spike del hito 0: bandeja, atajos globales, panel que no roba el foco, guardar y pegar en slots en memoria.
//! Atajos: pegar Ctrl+Shift+A/S/D/Q/W · guardar Ctrl+Shift+Alt+A/S/D/Q/W · panel Ctrl+Shift+Espacio.

mod apariencia;
mod log;
mod paste;

use std::sync::Mutex;
use std::time::Duration;
use tauri::menu::{CheckMenuItem, Menu, MenuItem, Submenu};
use tauri::tray::TrayIconBuilder;
use tauri::{AppHandle, Emitter, Manager, Theme};
use tauri_plugin_clipboard_manager::ClipboardExt;
use tauri_plugin_global_shortcut::{Code, GlobalShortcutExt, Modifiers, Shortcut, ShortcutState};

const TECLAS: [Code; 5] = [Code::KeyA, Code::KeyS, Code::KeyD, Code::KeyQ, Code::KeyW];

#[derive(Default)]
struct Slots(Mutex<[Option<String>; 5]>);

fn destino() -> String {
    let h = paste::ventana_activa();
    format!("ventana activa: \"{}\"", paste::titulo(h))
}

fn pegar_slot(app: &AppHandle, i: usize) {
    log!("pegar slot {} · {}", i + 1, destino());
    let texto = app.state::<Slots>().0.lock().unwrap()[i].clone();
    let Some(texto) = texto else {
        log!("  slot {} vacío, no se pega nada", i + 1);
        return;
    };
    if let Err(e) = app.clipboard().write_text(texto.clone()) {
        log!("  ERROR al escribir el portapapeles: {e}");
        return;
    }
    std::thread::sleep(Duration::from_millis(40));
    if paste::pegar() {
        log!("  Ctrl+V enviado ({} caracteres)", texto.chars().count());
    } else {
        log!("  FALLÓ SendInput (¿ventana elevada?); el contenido queda copiado");
    }
}

fn guardar_slot(app: &AppHandle, i: usize) {
    log!("guardar slot {} · {}", i + 1, destino());
    let antes = app.clipboard().read_text().ok();
    if !paste::copiar() {
        log!("  FALLÓ SendInput al copiar la selección (¿ventana elevada?)");
        return;
    }
    std::thread::sleep(Duration::from_millis(120));
    if let Ok(texto) = app.clipboard().read_text() {
        // Si el portapapeles no cambió, no había selección.
        if Some(&texto) != antes.as_ref() || !texto.is_empty() {
            log!("  guardado ({} caracteres, cambió el portapapeles: {})", texto.chars().count(), Some(&texto) != antes.as_ref());
            app.state::<Slots>().0.lock().unwrap()[i] = Some(texto);
        }
    } else {
        log!("  no se pudo leer el portapapeles después de copiar");
    }
    refrescar(app);
}

fn refrescar(app: &AppHandle) {
    let slots = app.state::<Slots>().0.lock().unwrap().clone();
    let _ = app.emit("slots", slots);
}

fn alternar_panel(app: &AppHandle) {
    let Some(w) = app.get_webview_window("panel") else { return };
    let antes = destino();
    if w.is_visible().unwrap_or(false) {
        let _ = w.hide();
        log!("panel oculto");
    } else {
        refrescar(app);
        let _ = w.show();
        log!("panel mostrado · antes: {antes} · después: {}", destino());
    }
}

pub fn run() {
    let pegar_mod = Modifiers::CONTROL | Modifiers::SHIFT;
    let guardar_mod = Modifiers::CONTROL | Modifiers::SHIFT | Modifiers::ALT;
    let panel = Shortcut::new(Some(pegar_mod), Code::Space);

    tauri::Builder::default()
        .manage(Slots::default())
        .plugin(tauri_plugin_clipboard_manager::init())
        .plugin(
            tauri_plugin_global_shortcut::Builder::new()
                .with_handler(move |app, atajo, evento| {
                    if evento.state() != ShortcutState::Pressed {
                        return;
                    }
                    let app = app.clone();
                    if *atajo == panel {
                        alternar_panel(&app);
                        return;
                    }
                    for (i, code) in TECLAS.iter().enumerate() {
                        if *atajo == Shortcut::new(Some(pegar_mod), *code) {
                            std::thread::spawn(move || pegar_slot(&app, i));
                            return;
                        }
                        if *atajo == Shortcut::new(Some(guardar_mod), *code) {
                            std::thread::spawn(move || guardar_slot(&app, i));
                            return;
                        }
                    }
                })
                .build(),
        )
        .setup(move |app| {
            log!("--- Slots spike {} arrancó ---", env!("CARGO_PKG_VERSION"));
            let gs = app.global_shortcut();
            match gs.register(panel) {
                Ok(()) => log!("atajo registrado: Ctrl+Shift+Espacio"),
                Err(e) => log!("ERROR registrando Ctrl+Shift+Espacio: {e}"),
            }
            for code in TECLAS {
                for (m, nombre) in [(pegar_mod, "Ctrl+Shift"), (guardar_mod, "Ctrl+Shift+Alt")] {
                    match gs.register(Shortcut::new(Some(m), code)) {
                        Ok(()) => log!("atajo registrado: {nombre}+{code:?}"),
                        Err(e) => log!("ERROR registrando {nombre}+{code:?} (¿lo usa otro programa?): {e}"),
                    }
                }
            }

            if let Some(w) = app.get_webview_window("panel") {
                #[cfg(windows)]
                if let Ok(h) = w.hwnd() {
                    paste::sin_activar(h.0 as isize);
                }
            }

            let logs = MenuItem::with_id(app, "logs", "Abrir carpeta del log", true, None::<&str>)?;
            let salir = MenuItem::with_id(app, "salir", "Salir", true, None::<&str>)?;
            // Apariencia: cuando exista la ventana de Ajustes, el selector se muda ahí.
            let actual = apariencia::leer();
            app.handle().set_theme(actual);
            let opcion = |id: &str, texto: &str, tema: Option<Theme>| {
                CheckMenuItem::with_id(app, id, texto, true, actual == tema, None::<&str>)
            };
            let auto = opcion("automatico", "Automático", None)?;
            let claro = opcion("claro", "Claro", Some(Theme::Light))?;
            let oscuro = opcion("oscuro", "Oscuro", Some(Theme::Dark))?;
            let apariencia_menu = Submenu::with_items(app, "Apariencia", true, &[&auto, &claro, &oscuro])?;
            let menu = Menu::with_items(app, &[&apariencia_menu, &logs, &salir])?;
            TrayIconBuilder::new()
                .tooltip("Slots")
                .menu(&menu)
                .on_menu_event(move |app, e| {
                    match e.id.as_ref() {
                        "salir" => app.exit(0),
                        "logs" => {
                            let _ = std::process::Command::new("explorer").arg(log::carpeta()).spawn();
                        }
                        id @ ("automatico" | "claro" | "oscuro") => {
                            let tema = match id {
                                "claro" => Some(Theme::Light),
                                "oscuro" => Some(Theme::Dark),
                                _ => None,
                            };
                            app.set_theme(tema);
                            apariencia::guardar(id);
                            for (item, nombre) in [(&auto, "automatico"), (&claro, "claro"), (&oscuro, "oscuro")] {
                                let _ = item.set_checked(id == nombre);
                            }
                            log!("apariencia: {id}");
                        }
                        _ => {}
                    }
                })
                .build(app)?;
            Ok(())
        })
        .run(tauri::generate_context!())
        .expect("error al iniciar Slots");
}

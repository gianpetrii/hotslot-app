//! Spike del hito 0: bandeja, atajos globales, panel que no roba el foco, guardar y pegar en slots en memoria.
//! Atajos: pegar Ctrl+Shift+A/S/D/Q/W · guardar Ctrl+Shift+Alt+A/S/D/Q/W · panel Ctrl+Shift+Espacio.

mod paste;

use std::sync::Mutex;
use std::time::Duration;
use tauri::menu::{Menu, MenuItem};
use tauri::tray::TrayIconBuilder;
use tauri::{AppHandle, Emitter, Manager};
use tauri_plugin_clipboard_manager::ClipboardExt;
use tauri_plugin_global_shortcut::{Code, GlobalShortcutExt, Modifiers, Shortcut, ShortcutState};

const TECLAS: [Code; 5] = [Code::KeyA, Code::KeyS, Code::KeyD, Code::KeyQ, Code::KeyW];

#[derive(Default)]
struct Slots(Mutex<[Option<String>; 5]>);

fn pegar_slot(app: &AppHandle, i: usize) {
    let texto = app.state::<Slots>().0.lock().unwrap()[i].clone();
    let Some(texto) = texto else { return };
    if app.clipboard().write_text(texto).is_err() {
        return;
    }
    std::thread::sleep(Duration::from_millis(40));
    if !paste::pegar() {
        eprintln!("[slots] no se pudo pegar (¿ventana elevada?); queda copiado");
    }
}

fn guardar_slot(app: &AppHandle, i: usize) {
    let antes = app.clipboard().read_text().ok();
    if !paste::copiar() {
        eprintln!("[slots] no se pudo copiar la selección");
        return;
    }
    std::thread::sleep(Duration::from_millis(120));
    if let Ok(texto) = app.clipboard().read_text() {
        // Si el portapapeles no cambió, no había selección.
        if Some(&texto) != antes.as_ref() || !texto.is_empty() {
            app.state::<Slots>().0.lock().unwrap()[i] = Some(texto);
        }
    }
    refrescar(app);
}

fn refrescar(app: &AppHandle) {
    let slots = app.state::<Slots>().0.lock().unwrap().clone();
    let _ = app.emit("slots", slots);
}

fn alternar_panel(app: &AppHandle) {
    let Some(w) = app.get_webview_window("panel") else { return };
    if w.is_visible().unwrap_or(false) {
        let _ = w.hide();
    } else {
        refrescar(app);
        let _ = w.show();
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
            let gs = app.global_shortcut();
            gs.register(panel)?;
            for code in TECLAS {
                gs.register(Shortcut::new(Some(pegar_mod), code))?;
                gs.register(Shortcut::new(Some(guardar_mod), code))?;
            }

            if let Some(w) = app.get_webview_window("panel") {
                #[cfg(windows)]
                if let Ok(h) = w.hwnd() {
                    paste::sin_activar(h.0 as isize);
                }
            }

            let salir = MenuItem::with_id(app, "salir", "Salir", true, None::<&str>)?;
            let menu = Menu::with_items(app, &[&salir])?;
            TrayIconBuilder::new()
                .tooltip("Slots")
                .menu(&menu)
                .on_menu_event(|app, e| {
                    if e.id.as_ref() == "salir" {
                        app.exit(0);
                    }
                })
                .build(app)?;
            Ok(())
        })
        .run(tauri::generate_context!())
        .expect("error al iniciar Slots");
}

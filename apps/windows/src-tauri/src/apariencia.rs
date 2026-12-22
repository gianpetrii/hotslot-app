//! Apariencia: Automático (sigue a Windows), Claro u Oscuro. Solo en este equipo.
//! Ver `shared/design/dark-theme.md`.

use tauri::Theme;

/// `None` = Automático.
pub fn leer() -> Option<Theme> {
    match std::fs::read_to_string(crate::log::carpeta().join("apariencia.txt")) {
        Ok(s) if s.trim() == "claro" => Some(Theme::Light),
        Ok(s) if s.trim() == "oscuro" => Some(Theme::Dark),
        _ => None,
    }
}

pub fn guardar(valor: &str) {
    let dir = crate::log::carpeta();
    let _ = std::fs::create_dir_all(&dir);
    if let Err(e) = std::fs::write(dir.join("apariencia.txt"), valor) {
        crate::log!("ERROR al guardar la apariencia: {e}");
    }
}

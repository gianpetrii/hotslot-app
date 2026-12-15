//! Log a archivo para el spike: %LOCALAPPDATA%\Slots\spike.log.
//! Nunca escribe el contenido copiado, solo largos y resultados.

use std::fs::{create_dir_all, OpenOptions};
use std::io::Write;
use std::path::PathBuf;
use std::time::{SystemTime, UNIX_EPOCH};

pub fn carpeta() -> PathBuf {
    let base = std::env::var_os("LOCALAPPDATA")
        .map(PathBuf::from)
        .unwrap_or_else(std::env::temp_dir);
    base.join("Slots")
}

pub fn escribir(mensaje: &str) {
    let dir = carpeta();
    let _ = create_dir_all(&dir);
    let t = SystemTime::now().duration_since(UNIX_EPOCH).unwrap_or_default();
    let seg = t.as_secs() % 86_400; // hora UTC del día
    let linea = format!(
        "{:02}:{:02}:{:02}.{:03} UTC  {}\n",
        seg / 3600,
        (seg % 3600) / 60,
        seg % 60,
        t.subsec_millis(),
        mensaje
    );
    if let Ok(mut f) = OpenOptions::new().create(true).append(true).open(dir.join("spike.log")) {
        let _ = f.write_all(linea.as_bytes());
    }
}

#[macro_export]
macro_rules! log {
    ($($arg:tt)*) => { $crate::log::escribir(&format!($($arg)*)) };
}

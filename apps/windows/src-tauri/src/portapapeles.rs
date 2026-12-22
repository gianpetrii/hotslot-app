//! Leer y escribir el portapapeles: texto, imagen y archivos.

use crate::datos::Contenido;
use std::collections::hash_map::DefaultHasher;
use std::hash::{Hash, Hasher};
use std::path::{Path, PathBuf};

/// Un solo acceso a la vez: la captura y los atajos corren en hilos distintos.
static TURNO: std::sync::Mutex<()> = std::sync::Mutex::new(());

/// Textos más grandes que esto no se guardan (para no inflar el historial).
const MAX_TEXTO: usize = 1_000_000;

/// Cambia cada vez que alguien escribe en el portapapeles.
#[cfg(windows)]
pub fn secuencia() -> u32 {
    unsafe { windows::Win32::System::DataExchange::GetClipboardSequenceNumber() }
}
#[cfg(not(windows))]
pub fn secuencia() -> u32 {
    0
}

/// Los gestores de contraseñas marcan lo que no se debe guardar.
#[cfg(windows)]
pub fn excluido() -> bool {
    use windows::core::w;
    use windows::Win32::System::DataExchange::{IsClipboardFormatAvailable, RegisterClipboardFormatW};
    [w!("ExcludeClipboardContentFromMonitorProcessing"), w!("Clipboard Viewer Ignore")]
        .into_iter()
        .any(|nombre| unsafe {
            let formato = RegisterClipboardFormatW(nombre);
            formato != 0 && IsClipboardFormatAvailable(formato).is_ok()
        })
}
#[cfg(not(windows))]
pub fn excluido() -> bool {
    false
}

pub fn leer(carpeta_imagenes: &Path) -> Option<Contenido> {
    let _turno = TURNO.lock().unwrap_or_else(|e| e.into_inner());
    let mut p = arboard::Clipboard::new().ok()?;
    if let Ok(archivos) = p.get().file_list() {
        if !archivos.is_empty() {
            return Some(Contenido::Archivo(archivos.iter().map(|a| a.display().to_string()).collect()));
        }
    }
    // El texto gana sobre la imagen: Excel y Word ponen los dos.
    if let Ok(texto) = p.get_text() {
        if !texto.trim().is_empty() {
            return (texto.len() <= MAX_TEXTO).then_some(Contenido::Texto(texto));
        }
    }
    let imagen = p.get_image().ok()?;
    let mut hash = DefaultHasher::new();
    (imagen.width, imagen.height, imagen.bytes.as_ref()).hash(&mut hash);
    let nombre = format!("{:016x}.png", hash.finish());
    let destino = carpeta_imagenes.join(&nombre);
    if !destino.exists() {
        std::fs::create_dir_all(carpeta_imagenes).ok()?;
        image::RgbaImage::from_raw(imagen.width as u32, imagen.height as u32, imagen.bytes.into_owned())?
            .save(&destino)
            .ok()?;
    }
    Some(Contenido::Imagen(nombre))
}

pub fn escribir(contenido: &Contenido, carpeta_imagenes: &Path) -> Result<(), String> {
    let _turno = TURNO.lock().unwrap_or_else(|e| e.into_inner());
    let mut p = arboard::Clipboard::new().map_err(|e| e.to_string())?;
    match contenido {
        Contenido::Texto(t) => p.set_text(t.as_str()).map_err(|e| e.to_string()),
        Contenido::Archivo(rutas) => {
            let rutas: Vec<PathBuf> = rutas.iter().map(PathBuf::from).filter(|r| r.exists()).collect();
            if rutas.is_empty() {
                return Err("archivo_no_esta".into());
            }
            p.set().file_list(&rutas).map_err(|e| e.to_string())
        }
        Contenido::Imagen(nombre) => {
            let imagen = image::open(carpeta_imagenes.join(nombre)).map_err(|e| e.to_string())?.to_rgba8();
            let (ancho, alto) = imagen.dimensions();
            p.set_image(arboard::ImageData { width: ancho as usize, height: alto as usize, bytes: imagen.into_raw().into() })
                .map_err(|e| e.to_string())
        }
    }
}

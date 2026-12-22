//! Modelo y reglas de Slots (sin nada de Windows, para poder probarlo en cualquier lado).
//! Referencia de comportamiento: `HistoryStore.swift` y `LibraryWorkspaceStore.swift` del Mac.

use serde::{Deserialize, Serialize};
use std::collections::HashSet;
use std::path::Path;
use std::time::{SystemTime, UNIX_EPOCH};

/// Slots que tiene una biblioteca nueva. Son los que traen atajo de fábrica.
pub const SLOTS_FIJOS: usize = 5;

#[derive(Serialize, Deserialize, Clone, Debug, PartialEq)]
#[serde(tag = "tipo", content = "valor", rename_all = "lowercase")]
pub enum Contenido {
    Texto(String),
    /// Nombre del PNG dentro de la carpeta de imágenes.
    Imagen(String),
    /// Rutas copiadas desde el Explorador (se guarda la referencia, no el archivo).
    Archivo(Vec<String>),
}

#[derive(Serialize, Deserialize, Clone, Debug, Default, PartialEq)]
#[serde(default)]
pub struct Slot {
    pub titulo: Option<String>,
    pub contenido: Option<Contenido>,
    pub color: Option<String>,
}

#[derive(Serialize, Deserialize, Clone, Debug)]
pub struct Biblioteca {
    pub id: u64,
    pub nombre: String,
    pub slots: Vec<Slot>,
}

#[derive(Serialize, Deserialize, Clone, Debug)]
pub struct Item {
    pub id: u64,
    pub contenido: Contenido,
    pub creado_ms: u64,
    #[serde(default)]
    pub origen: Option<String>,
    #[serde(default)]
    pub fijado: bool,
}

#[derive(Serialize, Deserialize, Clone, Debug)]
#[serde(default)]
pub struct Ajustes {
    pub limite_historial: usize,
    pub sonidos: bool,
    pub avisos: bool,
    pub iniciar_con_windows: bool,
    /// "copiar" o "pegar".
    pub clic: String,
    /// `None` = automático; "claro" u "oscuro".
    pub apariencia: Option<String>,
    /// `None` = el del sistema; "es" o "en".
    pub idioma: Option<String>,
    pub confirmar_borrar_biblioteca: bool,
    pub tutorial_visto: bool,
    pub atajo_panel: String,
    /// Por posición de slot. Vacío = sin atajo.
    pub atajos_pegar: Vec<String>,
    pub atajos_guardar: Vec<String>,
}

const LETRAS: [&str; SLOTS_FIJOS] = ["A", "S", "D", "Q", "W"];

pub fn atajo_panel_de_fabrica() -> String {
    "control+shift+Space".into()
}

/// Nunca Ctrl+Alt+letra: es AltGr en teclados en español.
pub fn atajos_de_fabrica() -> (Vec<String>, Vec<String>) {
    (
        LETRAS.iter().map(|l| format!("control+shift+Key{l}")).collect(),
        LETRAS.iter().map(|l| format!("control+shift+alt+Key{l}")).collect(),
    )
}

impl Default for Ajustes {
    fn default() -> Self {
        let (atajos_pegar, atajos_guardar) = atajos_de_fabrica();
        Ajustes {
            limite_historial: 50,
            sonidos: true,
            avisos: true,
            iniciar_con_windows: false,
            clic: "copiar".into(),
            apariencia: None,
            idioma: None,
            confirmar_borrar_biblioteca: true,
            tutorial_visto: false,
            atajo_panel: atajo_panel_de_fabrica(),
            atajos_pegar,
            atajos_guardar,
        }
    }
}

#[derive(Serialize, Deserialize, Clone, Debug)]
#[serde(default)]
pub struct Datos {
    pub bibliotecas: Vec<Biblioteca>,
    pub activa: u64,
    pub historial: Vec<Item>,
    pub ajustes: Ajustes,
    pub siguiente_id: u64,
}

impl Default for Datos {
    fn default() -> Self {
        let bibliotecas = ["Trabajo", "Personal", "Clientes"]
            .iter()
            .enumerate()
            .map(|(i, n)| Biblioteca { id: i as u64 + 1, nombre: n.to_string(), slots: vec![Slot::default(); SLOTS_FIJOS] })
            .collect();
        Datos { bibliotecas, activa: 1, historial: vec![], ajustes: Ajustes::default(), siguiente_id: 4 }
    }
}

pub fn ahora_ms() -> u64 {
    SystemTime::now().duration_since(UNIX_EPOCH).map(|d| d.as_millis() as u64).unwrap_or(0)
}

/// Cambios que no tocan el sistema. Las posiciones de slot (`n`) empiezan en 0.
#[derive(Deserialize, Debug)]
#[serde(tag = "tipo", rename_all = "snake_case")]
pub enum Accion {
    ActivarBiblioteca { id: u64 },
    CrearBiblioteca { nombre: String },
    RenombrarBiblioteca { id: u64, nombre: String },
    BorrarBiblioteca { id: u64 },
    MoverBiblioteca { id: u64, posicion: usize },
    NuevoSlot,
    BorrarSlot { n: usize },
    VaciarSlot { n: usize },
    RenombrarSlot { n: usize, titulo: String },
    ColorSlot { n: usize, color: Option<String> },
    IntercambiarSlots { a: usize, b: usize },
    HistorialASlot { id: u64, n: usize },
    Fijar { id: u64 },
    BorrarItem { id: u64 },
    VaciarHistorial,
    Ajustar { ajustes: Ajustes },
}

impl Datos {
    fn id_nuevo(&mut self) -> u64 {
        self.siguiente_id += 1;
        self.siguiente_id
    }

    pub fn biblioteca_activa(&mut self) -> &mut Biblioteca {
        let i = self.bibliotecas.iter().position(|b| b.id == self.activa).unwrap_or(0);
        &mut self.bibliotecas[i]
    }

    pub fn contenido_slot(&self, n: usize) -> Option<Contenido> {
        self.bibliotecas.iter().find(|b| b.id == self.activa)?.slots.get(n)?.contenido.clone()
    }

    pub fn contenido_item(&self, id: u64) -> Option<Contenido> {
        self.historial.iter().find(|i| i.id == id).map(|i| i.contenido.clone())
    }

    fn primer_no_fijado(&self) -> usize {
        self.historial.iter().position(|i| !i.fijado).unwrap_or(self.historial.len())
    }

    /// Suma al historial. Si ya estaba, sube arriba (salvo que esté fijado, que no se mueve).
    pub fn sumar_al_historial(&mut self, contenido: Contenido, origen: Option<String>) {
        if let Some(i) = self.historial.iter().position(|x| x.contenido == contenido) {
            self.historial[i].creado_ms = ahora_ms();
            self.historial[i].origen = origen;
            if !self.historial[i].fijado {
                let item = self.historial.remove(i);
                let p = self.primer_no_fijado();
                self.historial.insert(p, item);
            }
        } else {
            let item = Item { id: self.id_nuevo(), contenido, creado_ms: ahora_ms(), origen, fijado: false };
            let p = self.primer_no_fijado();
            self.historial.insert(p, item);
        }
        self.recortar();
    }

    /// Los fijados no se recortan nunca.
    fn recortar(&mut self) {
        let fijados = self.historial.iter().filter(|i| i.fijado).count();
        let lugar = self.ajustes.limite_historial.saturating_sub(fijados);
        let mut quedan = 0;
        self.historial.retain(|i| {
            if i.fijado {
                return true;
            }
            quedan += 1;
            quedan <= lugar
        });
    }

    /// Guarda en un slot; lo que había pasa al historial. Devuelve `false` si el slot no existe.
    pub fn guardar_en_slot(&mut self, n: usize, contenido: Contenido) -> bool {
        let Some(slot) = self.biblioteca_activa().slots.get_mut(n) else { return false };
        let anterior = slot.contenido.replace(contenido.clone());
        if let Some(a) = anterior.filter(|a| *a != contenido) {
            self.sumar_al_historial(a, None);
        }
        true
    }

    /// Primer slot vacío de la biblioteca activa; si no hay, crea uno. Devuelve su posición.
    pub fn guardar_en_primer_vacio(&mut self, contenido: Contenido) -> usize {
        let slots = &mut self.biblioteca_activa().slots;
        let n = slots.iter().position(|s| s.contenido.is_none()).unwrap_or_else(|| {
            slots.push(Slot::default());
            slots.len() - 1
        });
        slots[n].contenido = Some(contenido);
        n
    }

    pub fn aplicar(&mut self, accion: Accion) {
        use Accion::*;
        match accion {
            ActivarBiblioteca { id } => {
                if self.bibliotecas.iter().any(|b| b.id == id) {
                    self.activa = id;
                }
            }
            CrearBiblioteca { nombre } => {
                let nombre = nombre.trim().to_string();
                if !nombre.is_empty() {
                    let id = self.id_nuevo();
                    self.bibliotecas.push(Biblioteca { id, nombre, slots: vec![Slot::default(); SLOTS_FIJOS] });
                    self.activa = id;
                }
            }
            RenombrarBiblioteca { id, nombre } => {
                let nombre = nombre.trim().to_string();
                if let Some(b) = self.bibliotecas.iter_mut().find(|b| b.id == id) {
                    if !nombre.is_empty() {
                        b.nombre = nombre;
                    }
                }
            }
            BorrarBiblioteca { id } => {
                // Siempre queda al menos una.
                if self.bibliotecas.len() > 1 {
                    self.bibliotecas.retain(|b| b.id != id);
                    if self.activa == id {
                        self.activa = self.bibliotecas[0].id;
                    }
                }
            }
            MoverBiblioteca { id, posicion } => {
                if let Some(i) = self.bibliotecas.iter().position(|b| b.id == id) {
                    let b = self.bibliotecas.remove(i);
                    let p = posicion.min(self.bibliotecas.len());
                    self.bibliotecas.insert(p, b);
                }
            }
            NuevoSlot => self.biblioteca_activa().slots.push(Slot::default()),
            BorrarSlot { n } => {
                // Los primeros 5 son fijos.
                let slots = &mut self.biblioteca_activa().slots;
                if n >= SLOTS_FIJOS && n < slots.len() {
                    slots.remove(n);
                }
            }
            VaciarSlot { n } => {
                if let Some(s) = self.biblioteca_activa().slots.get_mut(n) {
                    s.contenido = None;
                }
            }
            RenombrarSlot { n, titulo } => {
                let titulo = titulo.trim().to_string();
                if let Some(s) = self.biblioteca_activa().slots.get_mut(n) {
                    s.titulo = (!titulo.is_empty()).then_some(titulo);
                }
            }
            ColorSlot { n, color } => {
                if let Some(s) = self.biblioteca_activa().slots.get_mut(n) {
                    s.color = color;
                }
            }
            IntercambiarSlots { a, b } => {
                let slots = &mut self.biblioteca_activa().slots;
                if a < slots.len() && b < slots.len() {
                    slots.swap(a, b);
                }
            }
            HistorialASlot { id, n } => {
                if let Some(c) = self.contenido_item(id) {
                    self.guardar_en_slot(n, c);
                }
            }
            Fijar { id } => {
                if let Some(i) = self.historial.iter().position(|x| x.id == id) {
                    let mut item = self.historial.remove(i);
                    item.fijado = !item.fijado;
                    let p = self.primer_no_fijado();
                    self.historial.insert(p, item);
                    self.recortar();
                }
            }
            BorrarItem { id } => self.historial.retain(|i| i.id != id),
            VaciarHistorial => self.historial.clear(),
            Ajustar { mut ajustes } => {
                ajustes.limite_historial = ajustes.limite_historial.clamp(10, 500);
                self.ajustes = ajustes;
                self.recortar();
            }
        }
    }

    /// Imágenes que todavía usa algún slot o el historial.
    pub fn imagenes_en_uso(&self) -> HashSet<&str> {
        self.bibliotecas
            .iter()
            .flat_map(|b| b.slots.iter().filter_map(|s| s.contenido.as_ref()))
            .chain(self.historial.iter().map(|i| &i.contenido))
            .filter_map(|c| match c {
                Contenido::Imagen(n) => Some(n.as_str()),
                _ => None,
            })
            .collect()
    }

    /// Si el archivo está dañado se aparta una copia: los datos nunca se borran.
    pub fn cargar(archivo: &Path) -> Datos {
        let Ok(texto) = std::fs::read_to_string(archivo) else { return Datos::default() };
        match serde_json::from_str::<Datos>(&texto) {
            Ok(mut d) => {
                if d.bibliotecas.is_empty() {
                    d.bibliotecas = Datos::default().bibliotecas;
                    d.activa = 1;
                }
                d
            }
            Err(_) => {
                let _ = std::fs::rename(archivo, archivo.with_extension(format!("dañado-{}.json", ahora_ms())));
                Datos::default()
            }
        }
    }

    pub fn guardar(&self, archivo: &Path) -> std::io::Result<()> {
        if let Some(dir) = archivo.parent() {
            std::fs::create_dir_all(dir)?;
        }
        let temporal = archivo.with_extension("tmp");
        std::fs::write(&temporal, serde_json::to_vec(self)?)?;
        std::fs::rename(temporal, archivo)
    }
}

#[cfg(test)]
mod pruebas {
    use super::*;

    fn t(s: &str) -> Contenido {
        Contenido::Texto(s.into())
    }

    fn textos(d: &Datos) -> Vec<Contenido> {
        d.historial.iter().map(|i| i.contenido.clone()).collect()
    }

    #[test]
    fn historial_sube_repetidos_y_respeta_fijados() {
        let mut d = Datos::default();
        for x in ["a", "b", "c"] {
            d.sumar_al_historial(t(x), None);
        }
        let id_a = d.historial[2].id;
        d.aplicar(Accion::Fijar { id: id_a });
        assert_eq!(textos(&d), [t("a"), t("c"), t("b")]);
        d.sumar_al_historial(t("b"), None);
        assert_eq!(textos(&d), [t("a"), t("b"), t("c")]);
    }

    #[test]
    fn el_limite_no_borra_fijados() {
        let mut d = Datos::default();
        d.ajustes.limite_historial = 10;
        d.sumar_al_historial(t("fijo"), None);
        let id = d.historial[0].id;
        d.aplicar(Accion::Fijar { id });
        for i in 0..30 {
            d.sumar_al_historial(t(&i.to_string()), None);
        }
        assert_eq!(d.historial.len(), 10);
        assert_eq!(d.historial[0].contenido, t("fijo"));
    }

    #[test]
    fn pisar_un_slot_manda_lo_anterior_al_historial() {
        let mut d = Datos::default();
        d.guardar_en_slot(0, t("uno"));
        d.guardar_en_slot(0, t("dos"));
        assert_eq!(d.contenido_slot(0), Some(t("dos")));
        assert_eq!(textos(&d), [t("uno")]);
        assert!(!d.guardar_en_slot(99, t("x")));
    }

    #[test]
    fn guardar_portapapeles_llena_vacios_y_despues_crea() {
        let mut d = Datos::default();
        for i in 0..SLOTS_FIJOS {
            assert_eq!(d.guardar_en_primer_vacio(t("x")), i);
        }
        assert_eq!(d.guardar_en_primer_vacio(t("y")), SLOTS_FIJOS);
    }

    #[test]
    fn los_cinco_slots_fijos_no_se_borran_y_queda_una_biblioteca() {
        let mut d = Datos::default();
        d.aplicar(Accion::BorrarSlot { n: 0 });
        assert_eq!(d.biblioteca_activa().slots.len(), 5);
        d.aplicar(Accion::NuevoSlot);
        d.aplicar(Accion::BorrarSlot { n: 5 });
        assert_eq!(d.biblioteca_activa().slots.len(), 5);
        for id in [1, 2, 3] {
            d.aplicar(Accion::BorrarBiblioteca { id });
        }
        assert_eq!(d.bibliotecas.len(), 1);
    }

    #[test]
    fn guarda_carga_y_no_pierde_un_archivo_danado() {
        let dir = std::env::temp_dir().join(format!("slots-prueba-{}", ahora_ms()));
        let archivo = dir.join("slots.json");
        let mut d = Datos::default();
        d.guardar_en_slot(1, Contenido::Imagen("a.png".into()));
        d.guardar(&archivo).unwrap();
        assert!(Datos::cargar(&archivo).imagenes_en_uso().contains("a.png"));
        std::fs::write(&archivo, "{roto").unwrap();
        assert_eq!(Datos::cargar(&archivo).historial.len(), 0);
        assert_eq!(std::fs::read_dir(&dir).unwrap().count(), 1, "queda la copia apartada");
        let _ = std::fs::remove_dir_all(dir);
    }

    #[test]
    fn las_acciones_se_leen_desde_la_interfaz() {
        let a: Accion = serde_json::from_str(r#"{"tipo":"color_slot","n":2,"color":null}"#).unwrap();
        assert!(matches!(a, Accion::ColorSlot { n: 2, color: None }));
    }
}

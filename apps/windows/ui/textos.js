// Los textos fuente van en español; acá está el inglés.
const INGLES = {
  "Buscar en slots e historial": "Search slots and history", "Ajustes": "Settings", "Cerrar panel": "Close panel",
  "Historial": "History", "Arrastrá a un slot": "Drag to a slot", "Sin historial": "No history yet", "Sin resultados": "No results",
  "Copiá algo en cualquier app y aparecerá aquí": "Copy something in any app and it shows up here",
  "Probá con otro término de búsqueda": "Try another search", "Fijar arriba": "Pin to top", "Desfijar": "Unpin",
  "Copiar": "Copy", "Pegar": "Paste", "Eliminar": "Delete", "Guardar portapapeles": "Save clipboard", "Nueva biblioteca": "New library",
  "Nombre": "Name", "Cancelar": "Cancel", "Crear biblioteca": "Create library", "Guardar": "Save", "Renombrar…": "Rename…",
  "Eliminar biblioteca": "Delete library", "Se borran sus slots. El historial no se toca.": "Its slots are deleted. History stays.",
  "No volver a preguntar": "Don't ask again", "Clic para copiar · Ctrl+V para pegar · Esc para cerrar": "Click to copy · Ctrl+V to paste · Esc to close",
  "Clic para pegar · Arrastrá para guardar · Esc para cerrar": "Click to paste · Drag to save · Esc to close",
  "Vacío": "Empty", "Imagen": "Image", "Archivo": "File", "archivos": "files", "palabras": "words", "Tu primer slot": "Your first slot",
  "Arrastrá del historial o guardá con": "Drag from history or save with", "Soltá algo acá": "Drop something here",
  "Sin atajo de fábrica · asignale uno en Ajustes": "No default shortcut · assign one in Settings", "Nuevo slot": "New slot",
  "Vaciar slot": "Clear slot", "Eliminar slot": "Delete slot", "Reemplazar con el portapapeles": "Replace with clipboard",
  "Predeterminado": "Default", "Tinta": "Ink", "Naranja": "Orange", "Arena": "Sand", "Degradé naranja (marca)": "Orange gradient (brand)",
  "Copiado": "Copied", "Guardado": "Saved", "Nada en el portapapeles": "Nothing on the clipboard",
  "ahora": "now", "hace {n} min": "{n} min ago", "hace {n} h": "{n} h ago", "hace {n} d": "{n} d ago",
  "General": "General", "Idioma": "Language", "Automático": "Automatic", "Apariencia": "Appearance", "Claro": "Light", "Oscuro": "Dark",
  "Abrir al iniciar Windows": "Open when Windows starts", "Mostrar avisos al pegar y guardar": "Show notices when pasting and saving",
  "Sonidos de acciones": "Action sounds", "Al hacer clic en un slot o el historial": "Clicking a slot or history",
  "Copiar al portapapeles": "Copy to clipboard", "Pegar donde estaba el cursor": "Paste where the cursor was",
  "Confirmar antes de eliminar una biblioteca": "Confirm before deleting a library", "Límite del historial": "History limit",
  "Vaciar historial": "Clear history", "Vaciar": "Clear", "¿Vaciar el historial?": "Clear history?",
  "Se borran los ítems del historial. Los slots no se tocan.": "History items are deleted. Slots stay.",
  "Atajos": "Shortcuts", "Abrir / cerrar panel": "Open / close panel", "Pegar slot {n}": "Paste slot {n}", "Guardar en slot {n}": "Save to slot {n}",
  "Sin atajo": "No shortcut", "Apretá las teclas…": "Press the keys…", "Restaurar atajos": "Restore shortcuts",
  "En naranja: otro programa ya usa ese atajo.": "In orange: another app already uses that shortcut.",
  "Clic para grabar · Supr para quitar · Esc para cancelar": "Click to record · Del to remove · Esc to cancel",
  "Usá Ctrl o Alt junto a otra tecla.": "Use Ctrl or Alt with another key.",
  "Ctrl+Alt sin Shift choca con AltGr.": "Ctrl+Alt without Shift clashes with AltGr.", "Ese atajo ya está en uso en Slots.": "That shortcut is already used in Slots.",
  "Cuenta": "Account", "La cuenta y la suscripción todavía no están en la versión de Windows.": "Account and subscription aren't in the Windows version yet.",
  "Acerca de": "About", "Versión": "Version", "Abrir carpeta de datos": "Open data folder", "Ver la guía": "Show the guide", "Cerrar": "Close",
  "Te damos la bienvenida a Slots": "Welcome to Slots",
  "Slots son lugares fijos para lo que pegás seguido.": "Slots are fixed places for what you paste often.",
  "Guardá la selección con Ctrl+Shift+Alt+A y pegala en cualquier app con Ctrl+Shift+A.": "Save the selection with Ctrl+Shift+Alt+A and paste it anywhere with Ctrl+Shift+A.",
  "Todo lo que copiás queda en el historial. Abrí este panel con Ctrl+Shift+Espacio.": "Everything you copy stays in history. Open this panel with Ctrl+Shift+Space.",
  "Empezar": "Get started", "Pegado": "Pasted", "Slot {n} guardado": "Slot {n} saved", "Slot {n} pegado": "Slot {n} pasted",
  "El slot {n} está vacío": "Slot {n} is empty", "Contenido copiado: pegalo con Ctrl+V": "Copied: paste it with Ctrl+V",
  "No había nada seleccionado": "Nothing was selected", "El archivo ya no está en su lugar": "The file is no longer there",
  "No se pudo completar": "Couldn't complete"
};
let IDIOMA = "es";
function elegirIdioma(pref) { IDIOMA = pref || (navigator.language.startsWith("es") ? "es" : "en"); document.documentElement.lang = IDIOMA; }
function t(texto, n) {
  const s = IDIOMA === "en" ? (INGLES[texto] || texto) : texto;
  return n === undefined ? s : s.replace("{n}", n);
}

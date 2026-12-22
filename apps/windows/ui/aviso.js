const TEXTOS_AVISO = {
  guardado: "Slot {n} guardado", pegado: "Slot {n} pegado", slot_vacio: "El slot {n} está vacío",
  copiado_sin_pegar: "Contenido copiado: pegalo con Ctrl+V", sin_seleccion: "No había nada seleccionado",
  archivo_no_esta: "El archivo ya no está en su lugar", error: "No se pudo completar",
};
window.__TAURI__.event.listen("aviso", ({ payload: a }) => {
  elegirIdioma(a.idioma);
  const n = a.n === null ? undefined : a.n + 1;
  const e = document.getElementById("aviso");
  e.textContent = a.clave === "pegado" && n === undefined ? t("Pegado") : t(TEXTOS_AVISO[a.clave], n);
  e.className = a.atencion ? "atencion" : "";
});

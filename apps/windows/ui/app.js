const tauri = window.__TAURI__;
const invocar = (comando, args) => tauri.core.invoke(comando, args);
const $ = (s) => document.querySelector(s);

/** Crea un elemento. El contenido del usuario entra siempre como texto, nunca como HTML. */
function h(etiqueta, attrs = {}, ...hijos) {
  const e = document.createElement(etiqueta);
  for (const [k, v] of Object.entries(attrs)) {
    if (v === undefined || v === null || v === false) continue;
    if (k.startsWith("on")) e[k] = v;
    else if (k === "class") e.className = v;
    else e.setAttribute(k, v === true ? "" : v);
  }
  e.append(...hijos.filter((x) => x !== null && x !== undefined && x !== false));
  return e;
}

let S = null; // último estado del núcleo
let busqueda = "", resaltado = -1, editando = null, copiada = null, grabandoAtajo = null, modal = null;
const imagenes = new Map();
const COLORES = [[null, "Predeterminado", "var(--piedra)"], ["tinta", "Tinta", "#111111"], ["naranja", "Naranja", "#E2501D"],
  ["arena", "Arena", "#E7DED2"], ["degrade", "Degradé naranja (marca)", "linear-gradient(160deg,#E2501D,#111111)"]];

const activa = () => S.datos.bibliotecas.find((b) => b.id === S.datos.activa) || S.datos.bibliotecas[0];
const ajustes = () => S.datos.ajustes;
const hacer = (accion) => invocar("accion", { accion });
const ajustar = (cambios) => hacer({ tipo: "ajustar", ajustes: { ...ajustes(), ...cambios } });

function atajoVisible(a) {
  return a ? a.split("+").map((p) => ({ control: "Ctrl", shift: "Shift", alt: "Alt", super: "Win", Space: IDIOMA === "es" ? "Espacio" : "Space" }[p] || p.replace(/^(Key|Digit)/, ""))).join("+") : "";
}
function hace(ms) {
  const s = (Date.now() - ms) / 1000;
  if (s < 45) return t("ahora");
  if (s < 3600) return t("hace {n} min", Math.max(1, Math.floor(s / 60)));
  if (s < 86400) return t("hace {n} h", Math.floor(s / 3600));
  return t("hace {n} d", Math.floor(s / 86400));
}
const nombreArchivo = (ruta) => ruta.split(/[\\/]/).pop();
function textoDe(c) {
  if (!c) return "";
  if (c.tipo === "texto") return c.valor;
  if (c.tipo === "archivo") return c.valor.map(nombreArchivo).join("\n");
  return t("Imagen");
}
function tipoDe(c) {
  if (!c) return t("Vacío");
  if (c.tipo === "imagen") return t("Imagen");
  if (c.tipo === "archivo") return c.valor.length > 1 ? `${c.valor.length} ${t("archivos")}` : t("Archivo");
  const v = c.valor.trim();
  if (/^#?[0-9a-f]{6}$/i.test(v)) return "Color";
  if (/^https?:\/\//i.test(v)) { try { return new URL(v).host; } catch { /* texto común */ } }
  return `${v.split(/\s+/).length} ${t("palabras")}`;
}
const coincide = (...textos) => !busqueda || textos.join(" ").toLowerCase().includes(busqueda);

function miniatura(nombre) {
  const img = h("img", { alt: t("Imagen"), draggable: "false" });
  if (imagenes.has(nombre)) img.src = imagenes.get(nombre);
  else invocar("imagen", { nombre }).then((d) => { if (d) { imagenes.set(nombre, d); img.src = d; } });
  return img;
}

function toast(texto) {
  const e = $("#toast");
  e.textContent = texto; e.hidden = false;
  clearTimeout(toast.reloj);
  toast.reloj = setTimeout(() => (e.hidden = true), 1600);
}

async function usar(destino, clave) {
  const r = await invocar("usar", destino);
  if (r === "copiado") {
    copiada = clave; toast(t("Copiado")); pintar();
    setTimeout(() => { copiada = null; pintar(); }, 900);
  }
}
async function guardarPortapapeles(n = null) {
  const donde = await invocar("guardar_portapapeles", { n });
  toast(donde === null || donde === undefined ? t("Nada en el portapapeles") : t("Guardado"));
}

/** Campo que reemplaza un título: Enter o salir guarda, Esc cancela. */
function campoEdicion(valor, guardar) {
  let listo = false;
  const terminar = (ok) => { if (listo) return; listo = true; editando = null; if (ok) guardar(input.value); pintar(); };
  const input = h("input", { type: "text", value: valor, onclick: (e) => e.stopPropagation(),
    onkeydown: (e) => { e.stopPropagation(); if (e.key === "Enter") terminar(true); if (e.key === "Escape") terminar(false); },
    onblur: () => terminar(true) });
  setTimeout(() => { input.focus(); input.select(); });
  return input;
}

/** Arrastrar y soltar dentro del panel. */
function arrastrable(el, dato) {
  el.draggable = true;
  el.ondragstart = (e) => e.dataTransfer.setData("text/plain", dato);
}
function recibe(el, fn) {
  el.ondragover = (e) => { e.preventDefault(); el.classList.add("destino"); };
  el.ondragleave = () => el.classList.remove("destino");
  el.ondrop = (e) => {
    e.preventDefault(); el.classList.remove("destino");
    const [tipo, valor] = e.dataTransfer.getData("text/plain").split(":");
    fn(tipo, Number(valor));
  };
}

function menu(e, opciones) {
  e.preventDefault();
  const m = $("#menu");
  m.replaceChildren(...opciones.filter(Boolean).map(([texto, fn, punto]) => {
      // El color va por CSSOM: la política de seguridad bloquea atributos style.
      const muestra = punto ? h("span", { class: "punto" }) : null;
      if (muestra) muestra.style.background = punto;
      return h("button", { onclick: () => { m.hidden = true; fn(); } }, muestra, texto);
    }));
  m.hidden = false;
  m.style.left = Math.min(e.clientX, innerWidth - m.offsetWidth - 8) + "px";
  m.style.top = Math.min(e.clientY, innerHeight - m.offsetHeight - 8) + "px";
}

function card(slot, n) {
  const c = slot.contenido;
  const titulo = slot.titulo || (c ? `Slot ${n + 1}` : n === 0 ? t("Tu primer slot") : n === 4 ? t("Soltá algo acá") : `Slot ${n + 1}`);
  const clases = ["card", n === 0 && "mayor", slot.color ? `color-${slot.color}` : !c && "vacia",
    !coincide(slot.titulo || "", textoDe(c), tipoDe(c)) && "apagada", copiada === `slot${n}` && "copiada"];
  let cuerpo;
  if (c?.tipo === "imagen") cuerpo = miniatura(c.valor);
  else if (c) cuerpo = textoDe(c).slice(0, 600);
  else {
    const guardar = atajoVisible(ajustes().atajos_guardar[n]);
    cuerpo = guardar ? `${t("Arrastrá del historial o guardá con")} ${guardar}` : t("Soltá algo acá");
  }
  const atajo = atajoVisible(ajustes().atajos_pegar[n]);
  const renombrar = () => { editando = `slot${n}`; pintar(); };
  const el = h("div", { class: clases.filter(Boolean).join(" "), tabindex: "0",
      onclick: () => c && usar({ n }, `slot${n}`),
      onkeydown: (e) => { if (e.key === "Enter" && e.target === el && c) usar({ n }, `slot${n}`); },
      oncontextmenu: (e) => menu(e, [
        c && [ajustes().clic === "pegar" ? t("Pegar") : t("Copiar"), () => usar({ n }, `slot${n}`)],
        [t("Renombrar…"), renombrar],
        [t("Reemplazar con el portapapeles"), () => guardarPortapapeles(n)],
        ...COLORES.map(([color, nombre, muestra]) => [t(nombre), () => hacer({ tipo: "color_slot", n, color }), muestra]),
        c && [t("Vaciar slot"), () => hacer({ tipo: "vaciar_slot", n })],
        n >= 5 && [t("Eliminar slot"), () => hacer({ tipo: "borrar_slot", n })],
      ]) },
    h("div", { class: "cabeza" },
      c ? h("button", { class: "cruz", title: t("Vaciar slot"), onclick: (e) => { e.stopPropagation(); hacer({ tipo: "vaciar_slot", n }); } }, "✕") : null,
      h("span", { class: "meta" }, tipoDe(c)),
      atajo ? h("span", { class: "atajo" }, atajo) : null),
    h("div", { class: "cuerpo-card" }, cuerpo),
    editando === `slot${n}`
      ? h("h2", {}, campoEdicion(slot.titulo || "", (v) => hacer({ tipo: "renombrar_slot", n, titulo: v })))
      : h("h2", { ondblclick: (e) => { e.stopPropagation(); renombrar(); } }, titulo));
  if (c) arrastrable(el, `slot:${n}`);
  recibe(el, (tipo, valor) => {
    if (tipo === "item") hacer({ tipo: "historial_a_slot", id: valor, n });
    if (tipo === "slot" && valor !== n) hacer({ tipo: "intercambiar_slots", a: valor, b: n });
  });
  return el;
}

function pintarSlots() {
  const slots = activa().slots;
  const zona = $("#slots"), scroll = zona.scrollTop;
  const extras = slots.slice(5).map((s, i) => card(s, i + 5));
  const nuevo = h("button", { class: "card nueva", onclick: () => hacer({ tipo: "nuevo_slot" }) }, `+ ${t("Nuevo slot")}`);
  zona.replaceChildren(
    h("div", { class: "grilla" }, ...slots.slice(0, 5).map(card)),
    h("div", { class: "divisor" }, t("Sin atajo de fábrica · asignale uno en Ajustes")),
    h("div", { class: "grilla" }, ...extras, nuevo));
  zona.scrollTop = scroll;
}

const visibles = () => S.datos.historial.filter((i) => coincide(textoDe(i.contenido), i.origen || "", tipoDe(i.contenido)));

function fila(item, i) {
  const c = item.contenido;
  const clave = `item${item.id}`;
  const el = h("div", { class: ["fila", item.fijado && "fijada", i === resaltado && "viva"].filter(Boolean).join(" "),
      onclick: () => usar({ id: item.id }, clave),
      oncontextmenu: (e) => menu(e, [
        [ajustes().clic === "pegar" ? t("Pegar") : t("Copiar"), () => usar({ id: item.id }, clave)],
        [t(item.fijado ? "Desfijar" : "Fijar arriba"), () => hacer({ tipo: "fijar", id: item.id })],
        [t("Eliminar"), () => hacer({ tipo: "borrar_item", id: item.id })],
      ]) },
    c.tipo === "imagen" ? miniatura(c.valor) : h("div", { class: "texto" }, textoDe(c).slice(0, 300)),
    h("div", { class: "meta" }, [copiada === clave ? t("Copiado") : tipoDe(c), hace(item.creado_ms), item.origen].filter(Boolean).join(" · ")),
    h("button", { class: "pin", title: t(item.fijado ? "Desfijar" : "Fijar arriba"),
      onclick: (e) => { e.stopPropagation(); hacer({ tipo: "fijar", id: item.id }); } }, "📌"));
  arrastrable(el, `item:${item.id}`);
  return el;
}

function pintarHistorial() {
  const lista = visibles(), scroll = $("#lista")?.scrollTop || 0;
  $("#historial").replaceChildren(
    h("h3", {}, t("Historial")), h("div", { class: "sub" }, t("Arrastrá a un slot")),
    h("div", { id: "lista" }, ...(lista.length ? lista.map(fila) : [h("div", { class: "sin-nada" },
      h("strong", {}, t(busqueda ? "Sin resultados" : "Sin historial")), h("br"),
      t(busqueda ? "Probá con otro término de búsqueda" : "Copiá algo en cualquier app y aparecerá aquí"))])));
  $("#lista").scrollTop = scroll;
}

function pintarBibliotecas() {
  const libs = S.datos.bibliotecas;
  $("#bibliotecas").replaceChildren(...libs.map((b, posicion) => {
    const el = h("button", { class: b.id === S.datos.activa ? "pill activa" : "pill",
        onclick: () => hacer({ tipo: "activar_biblioteca", id: b.id }),
        oncontextmenu: (e) => menu(e, [
          [t("Renombrar…"), () => dialogoNombre(t("Renombrar…"), b.nombre, t("Guardar"), (nombre) => hacer({ tipo: "renombrar_biblioteca", id: b.id, nombre }))],
          libs.length > 1 && [t("Eliminar biblioteca"), () => borrarBiblioteca(b)],
        ]) },
      b.nombre, h("span", { class: "cuenta" }, String(b.slots.filter((s) => s.contenido).length)));
    arrastrable(el, `lib:${b.id}`);
    recibe(el, (tipo, id) => tipo === "lib" && hacer({ tipo: "mover_biblioteca", id, posicion }));
    return el;
  }), h("button", { class: "mas", title: t("Nueva biblioteca"),
    onclick: () => dialogoNombre(t("Nueva biblioteca"), "", t("Crear biblioteca"), (nombre) => hacer({ tipo: "crear_biblioteca", nombre })) }, "+"));
}

function pintarTitulo() {
  const b = activa();
  $("#titulo").replaceChildren(editando === "titulo"
    ? campoEdicion(b.nombre, (nombre) => hacer({ tipo: "renombrar_biblioteca", id: b.id, nombre }))
    : h("h1", { ondblclick: () => { editando = "titulo"; pintar(); } }, b.nombre));
}

function pintar() {
  if (!S) return;
  elegirIdioma(ajustes().idioma);
  $("#buscar").placeholder = t("Buscar en slots e historial");
  $("#abrir-ajustes").title = t("Ajustes");
  $("#cerrar").title = t("Cerrar panel");
  $("#guardar-portapapeles").textContent = `${t("Guardar portapapeles")}  ›`;
  $("#pista").textContent = t(ajustes().clic === "pegar" ? "Clic para pegar · Arrastrá para guardar · Esc para cerrar" : "Clic para copiar · Ctrl+V para pegar · Esc para cerrar");
  // Mientras se escribe un nombre no se redibuja, para no perder lo tipeado.
  if (editando && document.activeElement?.closest("h2, #titulo")) return;
  pintarTitulo(); pintarSlots(); pintarHistorial(); pintarBibliotecas();
}

// MARK: diálogos

function abrirCapa(nombre, contenido, ancho = false) {
  modal = nombre;
  const capa = $("#capa");
  capa.replaceChildren(h("div", { class: ancho ? "dialogo ancho" : "dialogo", role: "dialog" }, ...contenido));
  capa.hidden = false;
  capa.onmousedown = (e) => { if (e.target === capa) cerrarCapa(); };
}
function cerrarCapa() {
  if (grabandoAtajo) { grabandoAtajo = null; invocar("grabando", { activo: false }); }
  if (modal === "guia" && !ajustes().tutorial_visto) ajustar({ tutorial_visto: true });
  modal = null;
  $("#capa").hidden = true;
}
const boton = (texto, fn, clase = "") => h("button", { class: `boton ${clase}`, onclick: fn }, texto);

function dialogoNombre(titulo, valor, confirmar, fn) {
  const input = h("input", { type: "text", value: valor, placeholder: t("Nombre"), maxlength: "40" });
  const ok = () => { if (input.value.trim()) { fn(input.value); cerrarCapa(); } };
  input.onkeydown = (e) => { if (e.key === "Enter") ok(); };
  abrirCapa("nombre", [h("h3", {}, titulo), input, h("div", { class: "botones" }, boton(t("Cancelar"), cerrarCapa), boton(confirmar, ok, "principal"))]);
  input.focus(); input.select();
}
function confirmar(titulo, detalle, accionTexto, fn, extra = null) {
  abrirCapa("confirmar", [h("h3", {}, titulo), h("p", {}, detalle), extra,
    h("div", { class: "botones" }, boton(t("Cancelar"), cerrarCapa), boton(accionTexto, () => { fn(); cerrarCapa(); }, "principal"))]);
}
function borrarBiblioteca(b) {
  const borrar = () => hacer({ tipo: "borrar_biblioteca", id: b.id });
  if (!ajustes().confirmar_borrar_biblioteca) return borrar();
  const casilla = h("input", { type: "checkbox" });
  confirmar(`${t("Eliminar biblioteca")}: ${b.nombre}`, t("Se borran sus slots. El historial no se toca."), t("Eliminar"), async () => {
    if (casilla.checked) await ajustar({ confirmar_borrar_biblioteca: false });
    borrar();
  }, h("label", { class: "renglon" }, t("No volver a preguntar"), casilla));
}

function guia() {
  abrirCapa("guia", [h("h3", {}, t("Te damos la bienvenida a Slots")),
    h("p", {}, t("Slots son lugares fijos para lo que pegás seguido.")),
    h("p", {}, t("Guardá la selección con Ctrl+Shift+Alt+A y pegala en cualquier app con Ctrl+Shift+A.")),
    h("p", {}, t("Todo lo que copiás queda en el historial. Abrí este panel con Ctrl+Shift+Espacio.")),
    h("div", { class: "botones" }, boton(t("Empezar"), cerrarCapa, "principal"))]);
}

// MARK: ajustes

function renglon(texto, control) { return h("label", { class: "renglon" }, h("span", {}, texto), control); }
function casilla(clave) { const c = h("input", { type: "checkbox", onchange: () => ajustar({ [clave]: c.checked }) }); c.checked = ajustes()[clave]; return c; }
function selector(valor, opciones, fn) {
  const s = h("select", { onchange: () => fn(opciones[s.selectedIndex][0]) }, ...opciones.map(([, texto]) => h("option", {}, texto)));
  s.selectedIndex = Math.max(0, opciones.findIndex(([v]) => v === valor));
  return s;
}

const posiciones = () => Math.max(5, activa().slots.length);
function botonAtajo(texto, clave, n) {
  const actual = n === undefined ? ajustes()[clave] : ajustes()[clave][n] || "";
  const esta = grabandoAtajo && grabandoAtajo.clave === clave && grabandoAtajo.n === n;
  const fallo = actual && S.atajos_fallidos.includes(actual);
  return renglon(texto, h("button", { class: fallo ? "boton fallo" : "boton", title: t("Clic para grabar · Supr para quitar · Esc para cancelar"),
    onclick: (e) => { e.preventDefault(); grabandoAtajo = { clave, n }; invocar("grabando", { activo: true }); pintarAjustes(); } },
    esta ? t("Apretá las teclas…") : atajoVisible(actual) || t("Sin atajo")));
}

async function grabar(e) {
  e.preventDefault(); e.stopPropagation();
  if (/^(Control|Shift|Alt|Meta)/.test(e.key)) return;
  const { clave, n } = grabandoAtajo;
  let nuevo;
  if (e.key === "Escape") nuevo = null;
  else if (e.key === "Delete" || e.key === "Backspace") nuevo = "";
  else {
    if (!e.ctrlKey && !e.altKey && !e.metaKey) return toast(t("Usá Ctrl o Alt junto a otra tecla."));
    if (e.ctrlKey && e.altKey && !e.shiftKey) return toast(t("Ctrl+Alt sin Shift choca con AltGr."));
    nuevo = [e.ctrlKey && "control", e.shiftKey && "shift", e.altKey && "alt", e.metaKey && "super", e.code].filter(Boolean).join("+");
    const a = ajustes();
    if ([a.atajo_panel, ...a.atajos_pegar, ...a.atajos_guardar].includes(nuevo)) return toast(t("Ese atajo ya está en uso en Slots."));
  }
  grabandoAtajo = null;
  if (nuevo !== null) {
    let valor = nuevo;
    if (n !== undefined) {
      valor = [...ajustes()[clave]];
      while (valor.length <= n) valor.push("");
      valor[n] = nuevo;
    }
    await ajustar({ [clave]: valor });
  }
  await invocar("grabando", { activo: false });
  pintarAjustes();
}

function pintarAjustes() {
  if (modal !== "ajustes") return;
  const a = ajustes(), scroll = $("#capa .dialogo")?.scrollTop || 0;
  const filas = [...Array(posiciones()).keys()];
  abrirCapa("ajustes", [
    h("h3", {}, t("Ajustes")),
    h("h4", {}, t("General")),
    renglon(t("Idioma"), selector(a.idioma, [[null, t("Automático")], ["es", "Español"], ["en", "English"]], (idioma) => ajustar({ idioma }))),
    renglon(t("Apariencia"), selector(a.apariencia, [[null, t("Automático")], ["claro", t("Claro")], ["oscuro", t("Oscuro")]], (apariencia) => ajustar({ apariencia }))),
    renglon(t("Abrir al iniciar Windows"), casilla("iniciar_con_windows")),
    renglon(t("Mostrar avisos al pegar y guardar"), casilla("avisos")),
    renglon(t("Sonidos de acciones"), casilla("sonidos")),
    renglon(t("Al hacer clic en un slot o el historial"), selector(a.clic, [["copiar", t("Copiar al portapapeles")], ["pegar", t("Pegar donde estaba el cursor")]], (clic) => ajustar({ clic }))),
    renglon(t("Confirmar antes de eliminar una biblioteca"), casilla("confirmar_borrar_biblioteca")),
    h("h4", {}, t("Historial")),
    renglon(t("Límite del historial"), selector(a.limite_historial, [25, 50, 100, 200, 500].map((v) => [v, String(v)]), (limite_historial) => ajustar({ limite_historial }))),
    renglon(t("Vaciar historial"), boton(t("Vaciar"), () => confirmar(t("¿Vaciar el historial?"), t("Se borran los ítems del historial. Los slots no se tocan."), t("Vaciar historial"), () => hacer({ tipo: "vaciar_historial" })))),
    h("h4", {}, t("Atajos")),
    botonAtajo(t("Abrir / cerrar panel"), "atajo_panel"),
    ...filas.map((n) => botonAtajo(t("Pegar slot {n}", n + 1), "atajos_pegar", n)),
    ...filas.map((n) => botonAtajo(t("Guardar en slot {n}", n + 1), "atajos_guardar", n)),
    S.atajos_fallidos.length ? h("p", {}, t("En naranja: otro programa ya usa ese atajo.")) : null,
    renglon("", boton(t("Restaurar atajos"), () => invocar("atajos_de_fabrica"))),
    h("h4", {}, t("Cuenta")),
    h("p", {}, t("La cuenta y la suscripción todavía no están en la versión de Windows.")),
    h("h4", {}, t("Acerca de")),
    renglon(t("Versión"), h("span", {}, S.version)),
    renglon("", boton(t("Abrir carpeta de datos"), () => invocar("abrir_carpeta"))),
    renglon("", boton(t("Ver la guía"), guia)),
    h("div", { class: "botones" }, boton(t("Cerrar"), cerrarCapa, "principal")),
  ], true);
  $("#capa .dialogo").scrollTop = scroll;
}

// MARK: eventos

$("#buscar").oninput = (e) => { busqueda = e.target.value.trim().toLowerCase(); resaltado = -1; pintarSlots(); pintarHistorial(); };
$("#abrir-ajustes").onclick = () => { modal = "ajustes"; pintarAjustes(); };
$("#cerrar").onclick = () => invocar("ocultar");
$("#guardar-portapapeles").onclick = () => guardarPortapapeles();
addEventListener("mousedown", (e) => { if (!e.target.closest("#menu")) $("#menu").hidden = true; });
addEventListener("contextmenu", (e) => { if (!e.target.closest("input")) e.preventDefault(); });

addEventListener("keydown", (e) => {
  if (grabandoAtajo) return grabar(e);
  if (e.key === "Escape") {
    if (!$("#menu").hidden) $("#menu").hidden = true;
    else if (modal) cerrarCapa();
    else if (busqueda) { busqueda = ""; $("#buscar").value = ""; resaltado = -1; pintar(); }
    else invocar("ocultar");
    return;
  }
  if (modal || editando) return;
  if (e.ctrlKey && e.key.toLowerCase() === "f") { e.preventDefault(); $("#buscar").focus(); }
  else if (e.ctrlKey && e.key.toLowerCase() === "n") { e.preventDefault(); hacer({ tipo: "nuevo_slot" }); }
  else if (e.ctrlKey && e.key.toLowerCase() === "v" && e.target !== $("#buscar")) guardarPortapapeles();
  else if (e.key === "ArrowDown" || e.key === "ArrowUp") {
    e.preventDefault();
    resaltado = Math.max(0, Math.min(visibles().length - 1, resaltado + (e.key === "ArrowDown" ? 1 : -1)));
    pintarHistorial();
    $(".fila.viva")?.scrollIntoView({ block: "nearest" });
  } else if (e.key === "Enter" && (e.target === $("#buscar") || e.target === document.body)) {
    const item = visibles()[Math.max(0, resaltado)];
    if (item) usar({ id: item.id }, `item${item.id}`);
  }
}, true);

function recibir(estado) {
  S = estado;
  pintar();
  if (modal === "ajustes" && !grabandoAtajo) pintarAjustes();
}
tauri.event.listen("estado", (e) => recibir(e.payload));
tauri.event.listen("abierto", (e) => {
  busqueda = ""; resaltado = -1; editando = null; $("#buscar").value = "";
  if (modal !== "guia") cerrarCapa();
  recibir(e.payload);
  $("#slots").scrollTop = 0;
  $("#buscar").focus();
  if (!ajustes().tutorial_visto) guia();
});
invocar("estado").then((e) => { recibir(e); if (!ajustes().tutorial_visto) guia(); });

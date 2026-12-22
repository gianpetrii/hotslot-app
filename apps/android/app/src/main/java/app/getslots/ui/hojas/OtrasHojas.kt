package app.getslots.ui.hojas

import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.Switch
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.ColumnScope
import app.getslots.ui.Preferencias
import app.getslots.ui.EstadoBienvenida
import app.getslots.Features
import app.getslots.BuildConfig
import android.app.Activity
import androidx.compose.ui.draw.alpha
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.glance.appwidget.updateAll
import app.getslots.widget.SlotsWidget
import androidx.compose.foundation.selection.selectable
import app.getslots.ui.theme.PreferenciaApariencia
import app.getslots.ui.theme.Apariencia
import android.app.StatusBarManager
import android.content.ComponentName
import android.graphics.drawable.Icon as IconoSistema
import android.os.Build
import android.text.format.DateUtils
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.getslots.R
import app.getslots.captura.CapturarTileService
import app.getslots.data.Portapapeles
import app.getslots.licencia.SeccionCuenta
import app.getslots.ui.componentes.BotonPrimario
import app.getslots.ui.componentes.CabeceraHoja
import app.getslots.ui.componentes.CampoSlots
import app.getslots.ui.componentes.EtiquetaCampo
import app.getslots.ui.componentes.HojaSlots
import app.getslots.ui.slots.SlotsViewModel
import app.getslots.ui.theme.SlotsColor
import app.getslots.ui.theme.SlotsRadio
import app.getslots.ui.theme.slotsText
import kotlinx.coroutines.delay

/** Nueva biblioteca o renombrar una. */
@Composable
fun HojaBiblioteca(biblioteca: app.getslots.data.Biblioteca?, vm: SlotsViewModel, alCrear: (String) -> Unit = {}, onCerrar: () -> Unit) {
    var nombre by remember { mutableStateOf(biblioteca?.nombre.orEmpty()) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    HojaSlots(onCerrar) {
        CabeceraHoja(stringResource(if (biblioteca == null) R.string.library_new else R.string.library_rename), onCerrar)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            EtiquetaCampo(stringResource(R.string.field_name))
            CampoSlots(nombre, { nombre = it }, "")
        }
        val repetido = vm.nombreRepetido(nombre, biblioteca?.id)
        if (repetido) Text(stringResource(R.string.library_name_taken), style = slotsText(13f, medium = false), color = SlotsColor.RosadoTexto)
        BotonPrimario(
            stringResource(if (biblioteca == null) R.string.library_create else R.string.save),
            {
                if (biblioteca == null) vm.crearBiblioteca(nombre) else vm.renombrar(biblioteca, nombre)
                onCerrar()
            },
            habilitado = nombre.isNotBlank() && !repetido,
        )
    }
}

/** Confirmación destructiva: título, mensaje, botón rosado y «Cancelar». */
@Composable
fun HojaConfirmar(titulo: String, mensaje: String, confirmar: String, alConfirmar: () -> Unit, onCerrar: () -> Unit) {
    HojaSlots(onCerrar) {
        Column(Modifier.padding(horizontal = 8.dp).padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(titulo, style = slotsText(24f, tracking = -0.02f, lineHeight = 1.1f))
            Text(mensaje, style = slotsText(15f, medium = false), color = SlotsColor.TextoTerciario)
        }
        Box(Modifier.fillMaxWidth().height(56.dp).background(SlotsColor.Rosado, CircleShape).clickable { alConfirmar(); onCerrar() }, contentAlignment = Alignment.Center) {
            Text(confirmar, style = slotsText(16f), color = SlotsColor.RosadoTexto)
        }
        Box(Modifier.fillMaxWidth().height(56.dp).background(SlotsColor.Tarjeta, CircleShape).clickable(onClick = onCerrar), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.cancel), style = slotsText(16f))
        }
    }
}

/** Historial de lo que guardaste en este teléfono. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HojaHistorial(vm: SlotsViewModel, onCerrar: () -> Unit) {
    val contexto = LocalContext.current
    val items by vm.historial.collectAsState()
    var copiadoId by remember { mutableStateOf<String?>(null) }
    var aviso by remember { mutableStateOf<String?>(null) }
    var confirmarVaciar by remember { mutableStateOf(false) }
    var guardarComo by remember { mutableStateOf<String?>(null) }
    val guardado = stringResource(R.string.history_saved)
    val duplicado = stringResource(R.string.history_duplicate)
    val vacio = stringResource(R.string.history_nothing_copied)

    LaunchedEffect(copiadoId) { if (copiadoId != null) { delay(1500); copiadoId = null } }

    HojaSlots(onCerrar) {
        CabeceraHoja(stringResource(R.string.tab_history), onCerrar)
        if (items.isEmpty()) {
            Column(Modifier.weight(1f, fill = false).fillMaxWidth().padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(stringResource(R.string.history_empty_title), style = slotsText(28f, tracking = -0.03f, lineHeight = 1.05f))
                Text(stringResource(R.string.history_empty_body), style = slotsText(15f, medium = false, lineHeight = 1.4f), color = SlotsColor.TextoTerciario)
                if (Build.VERSION.SDK_INT >= 33) {
                    Box(Modifier.height(44.dp).background(SlotsColor.AccionFondo, CircleShape).clickable { pedirMosaico(contexto) }.padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.add_tile), style = slotsText(15f), color = SlotsColor.AccionTexto)
                    }
                }
            }
        } else {
            LazyColumn(Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(items, key = { it.id }) { item ->
                    var menu by remember { mutableStateOf(false) }
                    Box {
                        Row(
                            Modifier.fillMaxWidth().background(SlotsColor.Tarjeta, RoundedCornerShape(SlotsRadio.Card.dp))
                                .combinedClickable(
                                    onClick = { Portapapeles.copiarTexto(contexto, item.texto); copiadoId = item.id },
                                    onLongClick = { menu = true },
                                ).padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(item.texto, style = slotsText(16f, medium = false, lineHeight = 1.3f), maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            if (copiadoId == item.id) {
                                Box(Modifier.size(24.dp).background(SlotsColor.Naranja, CircleShape), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.Check, null, Modifier.size(14.dp), tint = Color.White)
                                }
                            } else {
                                Text(
                                    DateUtils.getRelativeTimeSpanString(item.creado, System.currentTimeMillis(), DateUtils.SECOND_IN_MILLIS).toString(),
                                    style = slotsText(12f, medium = false), color = SlotsColor.TextoSecundario,
                                )
                            }
                        }
                        DropdownMenu(menu, { menu = false }, containerColor = SlotsColor.Tarjeta) {
                            DropdownMenuItem(text = { Text(stringResource(R.string.save_as_slot), style = slotsText(15f)) }, onClick = { menu = false; guardarComo = item.texto })
                            DropdownMenuItem(text = { Text(stringResource(R.string.delete), style = slotsText(15f), color = SlotsColor.RosadoTexto) }, onClick = { menu = false; vm.borrarDelHistorial(item) })
                        }
                    }
                }
            }
        }
        aviso?.let { Text(it, style = slotsText(13f, medium = false), color = SlotsColor.TextoSecundario, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BotonPrimario(stringResource(R.string.history_save_now), {
                val t = Portapapeles.leerTexto(contexto)
                if (t == null) aviso = vacio else vm.agregarAlHistorial(t) { nuevo -> aviso = if (nuevo) guardado else duplicado }
            })
            if (items.isNotEmpty()) {
                Box(Modifier.fillMaxWidth().height(44.dp).clickable { confirmarVaciar = true }, contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.history_clear), style = slotsText(15f), color = SlotsColor.RosadoTexto)
                }
            }
        }
    }
    if (confirmarVaciar) {
        HojaConfirmar(
            stringResource(R.string.history_clear_title), stringResource(R.string.history_clear_message), stringResource(R.string.history_clear),
            alConfirmar = { vm.vaciarHistorial() }, onCerrar = { confirmarVaciar = false },
        )
    }
    guardarComo?.let { texto -> HojaSlot(vm, slot = null, prefill = texto, usarPortapapeles = false, bibliotecaInicial = vm.ui.value.activa?.id) { guardarComo = null } }
}

private fun pedirMosaico(contexto: android.content.Context) {
    if (Build.VERSION.SDK_INT < 33) return
    val sbm = contexto.getSystemService(StatusBarManager::class.java) ?: return
    sbm.requestAddTileService(
        ComponentName(contexto, CapturarTileService::class.java), contexto.getString(R.string.tile_label),
        IconoSistema.createWithResource(contexto, R.drawable.ic_tile), contexto.mainExecutor,
    ) { }
}

private enum class Pestana(val titulo: Int) { GENERAL(R.string.tab_general), CUENTA(R.string.account), WIDGETS(R.string.tab_widgets) }

/** Ajustes con las mismas pestañas que iPhone. Android no necesita la de Permisos. */
@Composable
fun HojaAjustes(vm: SlotsViewModel, onCerrar: () -> Unit) {
    val contexto = LocalContext.current
    var pestana by rememberSaveable { mutableStateOf(Pestana.GENERAL) }
    HojaSlots(onCerrar) {
        CabeceraHoja(stringResource(R.string.tab_settings), onCerrar)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pestana.entries.forEach { p ->
                Opcion(stringResource(p.titulo), p == pestana, SlotsColor.PillInactiva) { pestana = p }
            }
        }
        Column(Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            when (pestana) {
                Pestana.GENERAL -> General(vm, onCerrar)
                Pestana.CUENTA -> Tarjeta { SeccionCuenta() }
                Pestana.WIDGETS -> {
                    Guia(R.string.widget_guide_title, listOf(R.string.widget_guide_1, R.string.widget_guide_2))
                    Guia(R.string.tile_label, listOf(R.string.quick_tile_help))
                    if (Build.VERSION.SDK_INT >= 33) Opcion(stringResource(R.string.add_tile), true, SlotsColor.BotonSecundario) { pedirMosaico(contexto) }
                }
            }
        }
    }
}

@Composable
private fun General(vm: SlotsViewModel, onCerrar: () -> Unit) {
    val contexto = LocalContext.current
    val enlaces = LocalUriHandler.current
    val limite by vm.limiteHistorial.collectAsState()
    var confirmar by remember { mutableStateOf(Preferencias.confirmarBorrado(contexto)) }

    Titulo(R.string.appearance)
    SeccionApariencia()
    Titulo(R.string.language)
    Tarjeta {
        Text(stringResource(R.string.language_help), style = slotsText(13f, medium = false), color = SlotsColor.TextoSecundario)
        val elegido = Preferencias.idioma(contexto)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(null to stringResource(R.string.appearance_auto), "es" to "Español", "en" to "English").forEach { (codigo, nombre) ->
                Opcion(nombre, codigo == elegido, SlotsColor.BotonSecundario) {
                    if (codigo != elegido) {
                        Preferencias.elegirIdioma(contexto, codigo)
                        actividadDe(contexto)?.recreate()
                    }
                }
            }
        }
    }
    Titulo(R.string.libraries)
    Tarjeta {
        Fila(stringResource(R.string.confirm_library_delete)) {
            Switch(confirmar, { confirmar = it; Preferencias.elegirConfirmarBorrado(contexto, it) })
        }
    }
    if (Features.HISTORIAL) {
        Titulo(R.string.tab_history)
        Tarjeta {
            Fila(stringResource(R.string.history_limit, limite)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Paso("−", limite > 10) { vm.cambiarLimite(limite - 10) }
                    Paso("+", limite < 200) { vm.cambiarLimite(limite + 10) }
                }
            }
        }
    }
    Titulo(R.string.settings_help)
    Tarjeta {
        Fila(stringResource(R.string.see_welcome)) {
            Opcion(stringResource(R.string.see), false, SlotsColor.BotonSecundario) { onCerrar(); EstadoBienvenida.repetir(contexto) }
        }
        Fila(stringResource(R.string.privacy)) {
            Opcion(stringResource(R.string.open), false, SlotsColor.BotonSecundario) { enlaces.openUri("https://getslots.app/privacy.html") }
        }
        Fila(stringResource(R.string.website)) {
            Opcion(stringResource(R.string.open), false, SlotsColor.BotonSecundario) { enlaces.openUri("https://getslots.app") }
        }
    }
    Titulo(R.string.about)
    Tarjeta {
        Fila(stringResource(R.string.version)) {
            Text("${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})", style = slotsText(15f, medium = false), color = SlotsColor.TextoSecundario)
        }
    }
}

/** Dentro de una hoja el contexto viene envuelto: hay que buscar la Activity. */
private tailrec fun actividadDe(c: android.content.Context): Activity? =
    c as? Activity ?: (c as? android.content.ContextWrapper)?.baseContext?.let { actividadDe(it) }

@Composable
private fun Titulo(texto: Int) {
    Text(stringResource(texto).uppercase(), style = slotsText(13f), color = SlotsColor.TextoSecundario)
}

@Composable
private fun Tarjeta(contenido: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().background(SlotsColor.Tarjeta, RoundedCornerShape(SlotsRadio.Card.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = contenido)
}

@Composable
private fun Fila(titulo: String, control: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(titulo, style = slotsText(15f), modifier = Modifier.weight(1f))
        control()
    }
}

@Composable
private fun Opcion(texto: String, activa: Boolean, fondo: androidx.compose.ui.graphics.Color, alTocar: () -> Unit) {
    Box(
        Modifier.height(40.dp).background(if (activa) SlotsColor.PillActivaFondo else fondo, CircleShape)
            .selectable(selected = activa, onClick = alTocar).padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) { Text(texto, style = slotsText(14f), color = if (activa) SlotsColor.PillActivaTexto else SlotsColor.TextoPrincipal, maxLines = 1) }
}

@Composable
private fun Guia(titulo: Int, pasos: List<Int>) {
    Tarjeta {
        Text(stringResource(titulo), style = slotsText(17f))
        pasos.forEachIndexed { i, paso ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(22.dp).background(SlotsColor.BotonSecundario, CircleShape), contentAlignment = Alignment.Center) {
                    Text("${i + 1}", style = slotsText(12f))
                }
                Text(stringResource(paso), style = slotsText(15f, medium = false, lineHeight = 1.35f), color = SlotsColor.TextoTerciario, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SeccionApariencia() {
    val contexto = LocalContext.current
    val elegida = PreferenciaApariencia.leer(contexto)
    val alcance = rememberCoroutineScope()
    Tarjeta {
        Text(stringResource(R.string.appearance_help), style = slotsText(13f, medium = false), color = SlotsColor.TextoSecundario)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(Apariencia.AUTOMATICO to R.string.appearance_auto, Apariencia.CLARO to R.string.appearance_light, Apariencia.OSCURO to R.string.appearance_dark).forEach { (modo, etiqueta) ->
                Opcion(stringResource(etiqueta), modo == elegida, SlotsColor.BotonSecundario) {
                    PreferenciaApariencia.elegir(contexto, modo)
                    alcance.launch { SlotsWidget().updateAll(contexto) }
                }
            }
        }
    }
}

@Composable
private fun Paso(texto: String, habilitado: Boolean, alTocar: () -> Unit) {
    Box(
        Modifier.size(40.dp).alpha(if (habilitado) 1f else 0.5f).background(SlotsColor.BotonSecundario, CircleShape).clickable(enabled = habilitado, onClick = alTocar),
        contentAlignment = Alignment.Center,
    ) { Text(texto, style = slotsText(18f), color = if (habilitado) SlotsColor.TextoPrincipal else SlotsColor.BordePunteado) }
}

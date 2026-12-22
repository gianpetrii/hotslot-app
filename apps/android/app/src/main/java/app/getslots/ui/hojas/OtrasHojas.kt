package app.getslots.ui.hojas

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

/** Ajustes: historial, cuenta y ayuda. */
@Composable
fun HojaAjustes(vm: SlotsViewModel, onCerrar: () -> Unit) {
    val contexto = LocalContext.current
    val limite by vm.limiteHistorial.collectAsState()
    HojaSlots(onCerrar) {
        CabeceraHoja(stringResource(R.string.tab_settings), onCerrar)
        Column(Modifier.fillMaxWidth().background(SlotsColor.Tarjeta, RoundedCornerShape(SlotsRadio.Card.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.tab_history), style = slotsText(13f), color = SlotsColor.TextoSecundario)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.history_limit, limite), style = slotsText(16f))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Paso("−", limite > 10) { vm.cambiarLimite(limite - 10) }
                    Paso("+", limite < 200) { vm.cambiarLimite(limite + 10) }
                }
            }
        }
        Column(Modifier.fillMaxWidth().background(SlotsColor.Tarjeta, RoundedCornerShape(SlotsRadio.Card.dp)).padding(16.dp)) { SeccionCuenta() }
        SeccionApariencia()
        Column(Modifier.fillMaxWidth().background(SlotsColor.Tarjeta, RoundedCornerShape(SlotsRadio.Card.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.settings_help), style = slotsText(13f), color = SlotsColor.TextoSecundario)
            Text(stringResource(R.string.quick_tile_help), style = slotsText(15f, medium = false, lineHeight = 1.4f), color = SlotsColor.TextoTerciario)
            if (Build.VERSION.SDK_INT >= 33) {
                Box(Modifier.height(44.dp).background(SlotsColor.AccionFondo, CircleShape).clickable { pedirMosaico(contexto) }.padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.add_tile), style = slotsText(15f), color = SlotsColor.AccionTexto)
                }
            }
        }
    }
}

@Composable
private fun SeccionApariencia() {
    val contexto = LocalContext.current
    val elegida = PreferenciaApariencia.leer(contexto)
    val alcance = rememberCoroutineScope()
    Column(Modifier.fillMaxWidth().background(SlotsColor.Tarjeta, RoundedCornerShape(SlotsRadio.Card.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.appearance), style = slotsText(13f), color = SlotsColor.TextoSecundario)
        Text(stringResource(R.string.appearance_help), style = slotsText(15f, medium = false, lineHeight = 1.4f), color = SlotsColor.TextoTerciario)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(Apariencia.AUTOMATICO to R.string.appearance_auto, Apariencia.CLARO to R.string.appearance_light, Apariencia.OSCURO to R.string.appearance_dark).forEach { (modo, etiqueta) ->
                val activa = modo == elegida
                Box(
                    Modifier.height(44.dp).background(if (activa) SlotsColor.PillActivaFondo else SlotsColor.BotonSecundario, CircleShape)
                        .selectable(selected = activa, onClick = {
                            PreferenciaApariencia.elegir(contexto, modo)
                            alcance.launch { SlotsWidget().updateAll(contexto) }
                        }).padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(stringResource(etiqueta), style = slotsText(15f), color = if (activa) SlotsColor.PillActivaTexto else SlotsColor.TextoPrincipal) }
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

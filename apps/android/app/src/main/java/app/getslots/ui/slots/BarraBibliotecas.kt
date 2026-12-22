package app.getslots.ui.slots

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.getslots.R
import app.getslots.data.Biblioteca
import app.getslots.ui.componentes.bordePunteado
import app.getslots.ui.theme.SlotsColor
import app.getslots.ui.theme.slotsText

/** Barra inferior de bibliotecas: pastillas con scroll horizontal y «+» para crear una. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BarraBibliotecas(
    bibliotecas: List<Biblioteca>, activaId: String?, cantidad: (String) -> Int,
    alElegir: (Biblioteca) -> Unit, alAgregar: () -> Unit, alRenombrar: (Biblioteca) -> Unit, alBorrar: (Biblioteca) -> Unit,
    alMover: (Biblioteca, Int) -> Unit = { _, _ -> }, resaltada: String? = null, limites: MutableMap<String, Rect> = mutableMapOf(),
) {
    Column {
        // Fundido corto de 10 dp arriba y fondo papel sólido.
        Box(Modifier.height(10.dp).background(Brush.verticalGradient(listOf(SlotsColor.Papel.copy(alpha = 0f), SlotsColor.Papel))).fillMaxWidth())
        LazyRow(
            Modifier.background(SlotsColor.Papel).padding(top = 10.dp, bottom = 6.dp).navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(bibliotecas, key = { it.id }) { b ->
                val activa = b.id == activaId
                var menu by remember { mutableStateOf(false) }
                Box {
                    Row(
                        Modifier.height(48.dp).background(if (activa) SlotsColor.PillActivaFondo else SlotsColor.PillInactiva, CircleShape)
                            .onGloballyPositioned { limites[b.id] = it.boundsInRoot() }
                            .then(if (resaltada == b.id) Modifier.bordePunteado(24.dp, color = SlotsColor.Naranja, grosor = 2.dp, trazo = 6f, hueco = 4f) else Modifier)
                            .combinedClickable(onClick = { alElegir(b) }, onLongClick = { menu = true })
                            .padding(start = 20.dp, end = if (activa) 8.dp else 20.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(b.nombre, style = slotsText(15f), color = if (activa) SlotsColor.PillActivaTexto else SlotsColor.TextoPrincipal, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 180.dp))
                        if (activa) {
                            Box(Modifier.size(24.dp).background(SlotsColor.Naranja, CircleShape), contentAlignment = Alignment.Center) {
                                Text("${cantidad(b.id)}", style = slotsText(12f), color = Color.White)
                            }
                        }
                    }
                    DropdownMenu(menu, { menu = false }, containerColor = SlotsColor.Tarjeta) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.rename), style = slotsText(15f)) }, onClick = { menu = false; alRenombrar(b) })
                        val i = bibliotecas.indexOfFirst { it.id == b.id }
                        if (i > 0) DropdownMenuItem(text = { Text(stringResource(R.string.move_left), style = slotsText(15f)) }, onClick = { menu = false; alMover(b, i - 1) })
                        if (i < bibliotecas.lastIndex) DropdownMenuItem(text = { Text(stringResource(R.string.move_right), style = slotsText(15f)) }, onClick = { menu = false; alMover(b, i + 1) })
                        if (bibliotecas.size > 1) DropdownMenuItem(text = { Text(stringResource(R.string.library_delete), style = slotsText(15f), color = SlotsColor.RosadoTexto) }, onClick = { menu = false; alBorrar(b) })
                    }
                }
            }
            item {
                Box(Modifier.size(48.dp).bordePunteado(24.dp, circulo = true).combinedClickable(onClick = alAgregar), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Add, stringResource(R.string.library_new), Modifier.size(20.dp), tint = SlotsColor.TextoPrincipal)
                }
            }
        }
    }
}

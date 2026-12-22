package app.getslots.ui.componentes

import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.getslots.R
import app.getslots.data.Biblioteca
import app.getslots.ui.theme.SlotsColor
import app.getslots.ui.theme.SlotsRadio
import app.getslots.ui.theme.slotsText

/** Borde punteado de los slots vacíos y del «+» de bibliotecas. */
fun Modifier.bordePunteado(
    radio: Dp, color: Color = SlotsColor.BordePunteado, grosor: Dp = 1.5.dp, trazo: Float = 5f, hueco: Float = 4f, circulo: Boolean = false,
): Modifier = drawBehind {
    val g = grosor.toPx()
    val r = if (circulo) size.minDimension / 2 else radio.toPx()
    drawRoundRect(
        color = color,
        topLeft = androidx.compose.ui.geometry.Offset(g / 2, g / 2),
        size = androidx.compose.ui.geometry.Size(size.width - g, size.height - g),
        cornerRadius = CornerRadius(r),
        style = Stroke(width = g, pathEffect = PathEffect.dashPathEffect(floatArrayOf(trazo * density, hueco * density))),
    )
}

/** Botón circular de 48 dp de la cabecera. */
@Composable
fun BotonRedondo(
    icono: ImageVector, descripcion: String, onClick: () -> Unit,
    fondo: Color = SlotsColor.BotonSecundario, tinte: Color = SlotsColor.TextoPrincipal, tamano: Dp = 48.dp, modifier: Modifier = Modifier,
) {
    Box(
        modifier.size(tamano).background(fondo, CircleShape).clickable(onClickLabel = descripcion, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icono, descripcion, Modifier.size(22.dp), tint = tinte) }
}

/** Pastilla de texto de 48 dp («Listo»). */
@Composable
fun BotonPildora(texto: String, onClick: () -> Unit, fondo: Color = SlotsColor.AccionFondo, tinte: Color = SlotsColor.AccionTexto, modifier: Modifier = Modifier) {
    Box(
        modifier.height(48.dp).background(fondo, CircleShape).clickable(onClick = onClick).padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) { Text(texto, style = slotsText(15f), color = tinte) }
}

/** Botón principal de las hojas: negro, con la flecha en un círculo blanco. */
@Composable
fun BotonPrimario(titulo: String, onClick: () -> Unit, habilitado: Boolean = true, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().height(64.dp).alpha(if (habilitado) 1f else 0.35f)
            .background(SlotsColor.AccionFondo, CircleShape)
            .clickable(enabled = habilitado, onClick = onClick)
            .padding(start = 24.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(titulo, style = slotsText(18f), color = SlotsColor.AccionTexto)
        Box(Modifier.size(48.dp).background(SlotsColor.AccionTexto, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.ChevronRight, null, Modifier.size(22.dp), tint = SlotsColor.AccionFondo)
        }
    }
}

@Composable
fun EtiquetaCampo(texto: String) {
    Text(texto, style = slotsText(13f), color = SlotsColor.TextoSecundario, modifier = Modifier.fillMaxWidth())
}

/** Campo de texto blanco redondeado. Con foco marca el borde en negro. */
@Composable
fun CampoSlots(
    valor: String, alCambiar: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier,
    alto: Dp = 56.dp, unaLinea: Boolean = true, teclado: KeyboardOptions = KeyboardOptions.Default,
) {
    var foco by remember { mutableStateOf(false) }
    val forma = RoundedCornerShape(SlotsRadio.Card.dp)
    BasicTextField(
        value = valor, onValueChange = alCambiar, singleLine = unaLinea, keyboardOptions = teclado,
        textStyle = slotsText(18f).copy(color = SlotsColor.TextoPrincipal),
        cursorBrush = SolidColor(SlotsColor.TextoPrincipal),
        modifier = modifier.fillMaxWidth().height(alto).background(SlotsColor.Tarjeta, forma)
            .border(BorderStroke(2.dp, if (foco) SlotsColor.TextoPrincipal else Color.Transparent), forma)
            .onFocusChanged { foco = it.isFocused },
        decorationBox = { campo ->
            Box(Modifier.padding(horizontal = 18.dp, vertical = if (unaLinea) 0.dp else 16.dp), contentAlignment = if (unaLinea) Alignment.CenterStart else Alignment.TopStart) {
                if (valor.isEmpty()) Text(placeholder, style = slotsText(18f), color = SlotsColor.BordePunteado)
                campo()
            }
        },
    )
}

/** Título grande de hoja con el botón de cerrar (×). */
@Composable
fun CabeceraHoja(titulo: String, onCerrar: () -> Unit, tamano: Float = 44f) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(titulo, style = slotsText(tamano, tracking = -0.04f, lineHeight = 1f), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        BotonRedondo(Icons.Outlined.Close, stringResource(R.string.close), onCerrar)
    }
}

/** Hoja desde abajo: fondo papel, esquinas de 34 y manija (como en iPhone). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HojaSlots(onCerrar: () -> Unit, contenido: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onCerrar,
        modifier = Modifier.statusBarsPadding(),
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SlotsColor.Papel,
        shape = RoundedCornerShape(topStart = SlotsRadio.Hoja.dp, topEnd = SlotsRadio.Hoja.dp),
    ) {
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp), content = contenido)
    }
}

/** Pastillas para elegir biblioteca dentro de una hoja, con «+» para crear una. */
@Composable
fun SelectorBiblioteca(bibliotecas: List<Biblioteca>, elegida: String?, alElegir: (String) -> Unit, alAgregar: () -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(0.dp)) {
        items(bibliotecas, key = { it.id }) { b ->
            val activa = b.id == elegida
            Box(
                Modifier.height(40.dp).background(if (activa) SlotsColor.PillActivaFondo else SlotsColor.PillInactiva, CircleShape)
                    .clickable { alElegir(b.id) }.padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) { Text(b.nombre, style = slotsText(14f), color = if (activa) SlotsColor.PillActivaTexto else SlotsColor.TextoPrincipal, maxLines = 1) }
        }
        item {
            Box(Modifier.size(40.dp).bordePunteado(20.dp, circulo = true).clickable(onClick = alAgregar), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Add, stringResource(R.string.library_new), Modifier.size(18.dp), tint = SlotsColor.TextoTerciario)
            }
        }
    }
}

/** Interacción sin efecto de onda (las cards tienen su propio efecto de apoyo). */
@Composable
fun rememberSinOnda() = remember { MutableInteractionSource() }

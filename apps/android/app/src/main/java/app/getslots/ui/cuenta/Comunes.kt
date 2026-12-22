package app.getslots.ui.cuenta

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import app.getslots.R
import app.getslots.ui.theme.SlotsColor
import app.getslots.ui.theme.SlotsRadio
import app.getslots.ui.theme.slotsText

/** El contexto puede venir envuelto (hojas, idioma): busca la Activity. */
internal tailrec fun actividadDe(c: Context): Activity? =
    c as? Activity ?: (c as? ContextWrapper)?.baseContext?.let { actividadDe(it) }

@Composable
internal fun BotonAncho(texto: String, fondo: Color, color: Color, modifier: Modifier = Modifier, alTocar: () -> Unit) {
    Box(
        modifier.fillMaxWidth().height(56.dp).background(fondo, CircleShape).clickable(onClick = alTocar).padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) { Text(texto, style = slotsText(16f), color = color, maxLines = 1) }
}

@Composable
internal fun CampoCuenta(valor: String, alCambiar: (String) -> Unit, placeholder: String, fondo: Color = SlotsColor.Tarjeta, clave: Boolean = false) {
    var ver by remember { mutableStateOf(false) }
    var foco by remember { mutableStateOf(false) }
    BasicTextField(
        valor, alCambiar, singleLine = true, modifier = Modifier.fillMaxWidth().onFocusChanged { foco = it.isFocused },
        textStyle = slotsText(16f, medium = false).copy(color = SlotsColor.TextoPrincipal), cursorBrush = SolidColor(SlotsColor.Naranja),
        keyboardOptions = KeyboardOptions(keyboardType = if (clave) KeyboardType.Password else KeyboardType.Email, autoCorrectEnabled = false),
        visualTransformation = if (clave && !ver) PasswordVisualTransformation() else VisualTransformation.None,
        decorationBox = { campo ->
            val forma = RoundedCornerShape(SlotsRadio.Card.dp)
            androidx.compose.foundation.layout.Row(
                Modifier.fillMaxWidth().height(56.dp).background(fondo, forma)
                    .border(if (foco) 2.dp else 1.dp, if (foco) SlotsColor.Naranja else SlotsColor.BordePunteado, forma)
                    .padding(start = 16.dp, end = if (clave) 4.dp else 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) {
                    if (valor.isEmpty()) Text(placeholder, style = slotsText(16f, medium = false), color = SlotsColor.TextoSecundario)
                    campo()
                }
                if (clave) IconButton(onClick = { ver = !ver }) {
                    Icon(if (ver) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, stringResource(R.string.auth_show_password), tint = SlotsColor.TextoSecundario)
                }
            }
        },
    )
}


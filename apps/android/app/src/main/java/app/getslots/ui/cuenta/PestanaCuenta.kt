package app.getslots.ui.cuenta

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.getslots.R
import app.getslots.SlotsApplication
import app.getslots.licencia.CuentaFirebase
import app.getslots.licencia.FallaDeCuenta
import app.getslots.licencia.Perfil
import app.getslots.licencia.SeccionCuenta
import app.getslots.ui.theme.SlotsColor
import app.getslots.ui.theme.SlotsRadio
import app.getslots.ui.theme.slotsText
import kotlinx.coroutines.launch

/** Ajustes › Cuenta: perfil, licencia y dispositivos, cerrar sesión y eliminar la cuenta. */
@Composable
fun PestanaCuenta() {
    val app = LocalContext.current.applicationContext as SlotsApplication
    val cuenta = app.cuenta
    val perfil = cuenta?.perfil?.collectAsState()?.value
    if (cuenta != null && perfil != null) Perfil(cuenta, perfil)
    Bloque { SeccionCuenta() }
    if (cuenta != null && perfil != null) Acciones(cuenta)
}

@Composable
private fun Bloque(contenido: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().background(SlotsColor.Tarjeta, RoundedCornerShape(SlotsRadio.Card.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = contenido)
}

@Composable
private fun Perfil(cuenta: CuentaFirebase, perfil: Perfil) {
    val app = LocalContext.current.applicationContext as SlotsApplication
    val alcance = rememberCoroutineScope()
    var nombre by remember(perfil.uid) { mutableStateOf(perfil.nombre.orEmpty()) }
    var aviso by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(perfil.uid) { if (!perfil.emailVerificado) cuenta.recargar() }
    fun correr(trabajo: suspend () -> Unit) {
        aviso = null
        alcance.launch { try { trabajo() } catch (f: FallaDeCuenta) { aviso = f.texto } }
    }
    Bloque {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(52.dp).background(SlotsColor.AccionFondo, CircleShape), contentAlignment = Alignment.Center) {
                Text(perfil.inicial, style = slotsText(22f), color = SlotsColor.AccionTexto)
            }
            Column {
                Text(perfil.email.orEmpty(), style = slotsText(16f), maxLines = 1)
                Text(
                    stringResource(R.string.account_signed_with, if (perfil.conGoogle) "Google" else stringResource(R.string.auth_email_field).lowercase()),
                    style = slotsText(13f, medium = false), color = SlotsColor.TextoSecundario,
                )
            }
        }
        CampoCuenta(nombre, { nombre = it }, stringResource(R.string.account_name), fondo = SlotsColor.Papel)
        if (nombre.trim() != perfil.nombre.orEmpty()) {
            BotonAncho(stringResource(R.string.save), SlotsColor.AccionFondo, SlotsColor.AccionTexto) { correr { cuenta.cambiarNombre(nombre) } }
        }
        if (!perfil.emailVerificado) {
            Text(stringResource(R.string.lock_verify), style = slotsText(14f, medium = false), color = SlotsColor.RosadoTexto)
            BotonAncho(stringResource(R.string.account_resend), SlotsColor.BotonSecundario, SlotsColor.TextoPrincipal) {
                correr { cuenta.reenviarVerificacion(); aviso = R.string.account_resent }
            }
            BotonAncho(stringResource(R.string.account_verified), SlotsColor.BotonSecundario, SlotsColor.TextoPrincipal) {
                correr { cuenta.recargar(); app.licencia.revisarSiHaceFalta(forzar = true) }
            }
        }
        aviso?.let { Text(stringResource(it), style = slotsText(14f, medium = false), color = SlotsColor.TextoSecundario) }
    }
}

@Composable
private fun Acciones(cuenta: CuentaFirebase) {
    val contexto = LocalContext.current
    val app = contexto.applicationContext as SlotsApplication
    val alcance = rememberCoroutineScope()
    var eliminando by remember { mutableStateOf(false) }
    var clave by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<Int?>(null) }
    BotonAncho(stringResource(R.string.account_sign_out), SlotsColor.BotonSecundario, SlotsColor.TextoPrincipal) {
        alcance.launch { cuenta.salir(); app.licencia.cerrarSesion() }
    }
    if (!eliminando) {
        BotonAncho(stringResource(R.string.account_delete), SlotsColor.Rosado, SlotsColor.RosadoTexto) { eliminando = true }
        return
    }
    val conGoogle = cuenta.perfil.collectAsState().value?.conGoogle == true
    Bloque {
        Text(stringResource(R.string.account_delete_title), style = slotsText(18f))
        Text(stringResource(R.string.account_delete_message), style = slotsText(14f, medium = false), color = SlotsColor.TextoTerciario)
        if (!conGoogle) CampoCuenta(clave, { clave = it }, stringResource(R.string.auth_password_field), fondo = SlotsColor.Papel, clave = true)
        error?.let { Text(stringResource(it), style = slotsText(14f, medium = false), color = SlotsColor.RosadoTexto) }
        BotonAncho(stringResource(R.string.account_delete), SlotsColor.Rosado, SlotsColor.RosadoTexto) {
            val actividad = actividadDe(contexto) ?: return@BotonAncho
            error = null
            alcance.launch {
                try { cuenta.eliminar(actividad, clave); app.licencia.cerrarSesion() } catch (f: FallaDeCuenta) { error = f.texto }
            }
        }
        BotonAncho(stringResource(R.string.cancel), SlotsColor.BotonSecundario, SlotsColor.TextoPrincipal) { eliminando = false }
    }
}

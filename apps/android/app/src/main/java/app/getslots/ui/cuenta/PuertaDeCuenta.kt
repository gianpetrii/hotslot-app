package app.getslots.ui.cuenta

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.getslots.R
import app.getslots.SlotsApplication
import app.getslots.licencia.CuentaFirebase
import app.getslots.licencia.FallaDeCuenta
import app.getslots.ui.theme.SlotsColor
import app.getslots.ui.theme.slotsText
import kotlinx.coroutines.launch

private enum class Paso { OPCIONES, EMAIL, RESTABLECER, ENVIADO }

/** Inicio de sesión obligatorio, como en iPhone. Sin google-services.json (o con [saltar] en debug) pasa directo. */
@Composable
fun PuertaDeCuenta(saltar: Boolean, contenido: @Composable () -> Unit) {
    val app = LocalContext.current.applicationContext as SlotsApplication
    val cuenta = app.cuenta
    if (cuenta == null || saltar) { contenido(); return }
    val perfil by cuenta.perfil.collectAsState()
    if (perfil == null) Acceso(cuenta) else {
        androidx.compose.runtime.LaunchedEffect(perfil?.uid) { app.licencia.revisarSiHaceFalta() }
        contenido()
    }
}

@Composable
private fun Acceso(cuenta: CuentaFirebase) {
    var paso by rememberSaveable { mutableStateOf(Paso.OPCIONES) }
    var registro by rememberSaveable { mutableStateOf(true) }
    var email by rememberSaveable { mutableStateOf("") }
    var clave by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<Int?>(null) }
    var ocupado by remember { mutableStateOf(false) }
    val alcance = rememberCoroutineScope()
    val contexto = LocalContext.current
    val enlaces = LocalUriHandler.current

    fun ir(p: Paso) { error = null; paso = p }
    fun volver() = ir(if (paso == Paso.EMAIL) Paso.OPCIONES else Paso.EMAIL)
    fun correr(trabajo: suspend () -> Unit) {
        if (ocupado) return
        ocupado = true
        error = null
        alcance.launch {
            try { trabajo() } catch (f: FallaDeCuenta) { error = f.texto } finally { ocupado = false }
        }
    }
    fun emailValido() = email.trim().let { "@" in it && "." in it }
    fun enviar() {
        when {
            !emailValido() -> error = R.string.auth_check_email
            clave.isEmpty() -> error = if (registro) R.string.auth_choose_password else R.string.auth_need_password
            else -> correr { if (registro) cuenta.crear(email.trim(), clave) else cuenta.entrar(email.trim(), clave) }
        }
    }

    BackHandler(paso != Paso.OPCIONES) { volver() }
    Column(Modifier.fillMaxSize().background(SlotsColor.Papel).statusBarsPadding().navigationBarsPadding().imePadding().padding(horizontal = 16.dp)) {
        Box(Modifier.height(72.dp), contentAlignment = Alignment.CenterStart) {
            if (paso != Paso.OPCIONES) Box(
                Modifier.size(44.dp).background(SlotsColor.BotonSecundario, CircleShape).clickable(onClick = ::volver),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.onb_back), Modifier.size(20.dp)) }
        }
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (paso) {
                Paso.OPCIONES -> {
                    Encabezado(R.string.auth_trial, stringResource(R.string.auth_title), stringResource(R.string.auth_body))
                    Row(
                        Modifier.fillMaxWidth().padding(top = 8.dp).height(56.dp).background(SlotsColor.Tarjeta, CircleShape)
                            .border(1.dp, SlotsColor.BordePunteado, CircleShape)
                            .clickable { actividadDe(contexto)?.let { a -> correr { cuenta.entrarConGoogle(a) } } },
                        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(painterResource(R.drawable.google_g), null, Modifier.size(18.dp))
                        Text(stringResource(R.string.auth_google), style = slotsText(16f), modifier = Modifier.padding(start = 10.dp))
                    }
                    BotonAncho(stringResource(R.string.auth_email), SlotsColor.BotonSecundario, SlotsColor.TextoPrincipal) { ir(Paso.EMAIL) }
                    Error(error)
                    Text(stringResource(R.string.auth_legal), style = slotsText(12f, medium = false), color = SlotsColor.TextoSecundario, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        Enlace(R.string.auth_terms) { enlaces.openUri("https://getslots.app/terms.html") }
                        Enlace(R.string.privacy) { enlaces.openUri("https://getslots.app/privacy.html") }
                    }
                }
                Paso.EMAIL -> {
                    Encabezado(
                        R.string.auth_email, stringResource(if (registro) R.string.auth_create_title else R.string.auth_enter_title),
                        stringResource(if (registro) R.string.auth_create_body else R.string.auth_enter_body),
                    )
                    CampoCuenta(email, { email = it }, stringResource(R.string.auth_email_field))
                    CampoCuenta(clave, { clave = it }, stringResource(R.string.auth_password_field), clave = true)
                    Error(error)
                    BotonAncho(stringResource(if (registro) R.string.auth_create else R.string.auth_enter), SlotsColor.AccionFondo, SlotsColor.AccionTexto, alTocar = ::enviar)
                    Enlace(if (registro) R.string.auth_have_account else R.string.auth_no_account) { registro = !registro; error = null }
                    if (!registro) Enlace(R.string.auth_forgot) { ir(Paso.RESTABLECER) }
                }
                Paso.RESTABLECER -> {
                    Encabezado(R.string.auth_reset, stringResource(R.string.auth_reset_title), stringResource(R.string.auth_reset_body))
                    CampoCuenta(email, { email = it }, stringResource(R.string.auth_email_field))
                    Error(error)
                    BotonAncho(stringResource(R.string.auth_send), SlotsColor.AccionFondo, SlotsColor.AccionTexto) {
                        if (!emailValido()) error = R.string.auth_check_email
                        else correr { cuenta.restablecer(email.trim()); ir(Paso.ENVIADO) }
                    }
                }
                Paso.ENVIADO -> {
                    Encabezado(null, stringResource(R.string.auth_sent_title), stringResource(R.string.auth_sent_body, email.trim()))
                    BotonAncho(stringResource(R.string.auth_back_to_enter), SlotsColor.AccionFondo, SlotsColor.AccionTexto) { registro = false; ir(Paso.EMAIL) }
                }
            }
            if (ocupado) Text(stringResource(R.string.auth_wait), style = slotsText(14f, medium = false), color = SlotsColor.TextoSecundario)
        }
    }
}

@Composable
private fun Encabezado(arriba: Int?, titulo: String, cuerpo: String) {
    if (arriba != null) Text(stringResource(arriba), style = slotsText(13f), color = SlotsColor.TextoSecundario)
    Text(titulo, style = slotsText(32f, tracking = -0.035f, lineHeight = 1.05f))
    Text(cuerpo, style = slotsText(16f, medium = false, lineHeight = 1.35f), color = SlotsColor.TextoTerciario)
}

@Composable
private fun Error(texto: Int?) {
    if (texto != null) Text(stringResource(texto), style = slotsText(14f, medium = false), color = SlotsColor.RosadoTexto)
}

@Composable
private fun Enlace(texto: Int, alTocar: () -> Unit) {
    Text(stringResource(texto), style = slotsText(14f), color = SlotsColor.TextoSecundario, modifier = Modifier.clickable(onClick = alTocar).padding(8.dp))
}

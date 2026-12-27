package app.getslots.licencia

import app.getslots.ui.theme.slotsText
import app.getslots.ui.cuenta.BotonAncho
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import app.getslots.BuildConfig
import app.getslots.R
import app.getslots.SlotsApplication
import app.getslots.ui.theme.SlotsColor
import kotlinx.coroutines.launch

@Composable
private fun repositorio(): RepositorioLicencia = (LocalContext.current.applicationContext as SlotsApplication).licencia

/** Si el acceso está bloqueado muestra la pantalla de bloqueo; si no, la app. Nunca se borran slots ni historial. */
@Composable
fun PuertaDeLicencia(contenido: @Composable () -> Unit) {
    val repo = repositorio()
    val licencia by repo.licencia.collectAsState()
    val revisando by repo.revisando.collectAsState()
    @Suppress("UNUSED_VARIABLE") val observar = licencia to revisando // recomponer cuando cambian
    if (repo.estaBloqueada()) PantallaBloqueo(repo) else contenido()
}

@Composable
private fun PantallaBloqueo(repo: RepositorioLicencia) {
    val app = LocalContext.current.applicationContext as SlotsApplication
    val licencia by repo.licencia.collectAsState()
    val error by repo.error.collectAsState()
    val scope = rememberCoroutineScope()
    var aviso by remember { mutableStateOf<Int?>(null) }
    fun actualizar() = scope.launch { aviso = null; repo.revisarSiHaceFalta(forzar = true) }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp).padding(top = 80.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        @Composable fun encabezado(titulo: Int, cuerpo: Int) {
            Text(stringResource(titulo), style = slotsText(32f, tracking = -0.035f, lineHeight = 1.05f))
            Text(stringResource(cuerpo), style = slotsText(16f, medium = false, lineHeight = 1.35f), color = SlotsColor.TextoTerciario)
        }
        when (licencia?.estado) {
            EstadoLicencia.VENCIDA -> {
                encabezado(R.string.lock_expired_title, R.string.lock_expired_body)
                BotonAncho(stringResource(R.string.lock_paid), SlotsColor.AccionFondo, SlotsColor.AccionTexto) { actualizar() }
            }
            EstadoLicencia.LIMITE_DISPOSITIVOS -> {
                encabezado(R.string.lock_devices_title, R.string.lock_devices_body)
                licencia?.dispositivos.orEmpty().forEach { d ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(d.nombre, style = slotsText(16f), modifier = Modifier.weight(1f))
                        Text(
                            stringResource(R.string.remove), style = slotsText(14f), color = SlotsColor.RosadoTexto,
                            modifier = Modifier.clickable { scope.launch { repo.quitarDispositivo(d.id); repo.revisarSiHaceFalta(forzar = true) } }.padding(10.dp),
                        )
                    }
                }
            }
            EstadoLicencia.FALTA_VERIFICAR -> {
                encabezado(R.string.lock_verify_title, R.string.lock_verify_body)
                BotonAncho(stringResource(R.string.account_verified), SlotsColor.AccionFondo, SlotsColor.AccionTexto) {
                    scope.launch { app.cuenta?.recargar(); repo.revisarSiHaceFalta(forzar = true) }
                }
                BotonAncho(stringResource(R.string.account_resend), SlotsColor.BotonSecundario, SlotsColor.TextoPrincipal) {
                    scope.launch {
                        aviso = try { app.cuenta?.reenviarVerificacion(); R.string.account_resent } catch (f: FallaDeCuenta) { f.texto }
                    }
                }
            }
            else -> {
                encabezado(R.string.lock_unknown_title, R.string.lock_offline)
                BotonAncho(stringResource(R.string.lock_retry), SlotsColor.AccionFondo, SlotsColor.AccionTexto) { actualizar() }
            }
        }
        aviso?.let { Text(stringResource(it), style = slotsText(14f, medium = false), color = SlotsColor.TextoSecundario) }
        if (error != ErrorLicencia.NINGUNO) Text(stringResource(R.string.lock_error), style = slotsText(14f, medium = false), color = SlotsColor.RosadoTexto)
        Text(
            stringResource(R.string.account_sign_out), style = slotsText(14f), color = SlotsColor.TextoSecundario,
            modifier = Modifier.clickable { scope.launch { app.cuenta?.salir(); repo.cerrarSesion() } }.padding(vertical = 12.dp),
        )
    }
}

/** Sección «Cuenta» de Ajustes: estado de la prueba o suscripción y dispositivos. */
@Composable
fun SeccionCuenta() {
    val repo = repositorio()
    val licencia by repo.licencia.collectAsState()
    val scope = rememberCoroutineScope()
    var activa by remember { mutableStateOf(repo.activa) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.account_license), style = MaterialTheme.typography.titleMedium)
        val l = licencia
        if (!repo.cuenta.sesionIniciada || l == null) {
            Text(stringResource(if (repo.cuenta.sesionIniciada) R.string.account_checking else R.string.account_pending), color = SlotsColor.TextoSecundario)
        } else {
            val dias = diasRestantes(l.hasta, System.currentTimeMillis())
            Text(
                when (l.estado) {
                    EstadoLicencia.PRUEBA -> stringResource(R.string.status_trial, dias ?: 0)
                    EstadoLicencia.ACTIVA -> stringResource(R.string.status_active)
                    EstadoLicencia.GRACIA -> stringResource(R.string.status_grace)
                    EstadoLicencia.GRATIS -> stringResource(R.string.status_free)
                    else -> stringResource(R.string.lock_expired)
                },
            )
            Text(stringResource(R.string.devices), style = MaterialTheme.typography.titleSmall)
            l.dispositivos.forEach { d ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(if (d.actual) stringResource(R.string.device_this, d.nombre) else d.nombre)
                    if (!d.actual) TextButton(onClick = { scope.launch { repo.quitarDispositivo(d.id) } }) { Text(stringResource(R.string.remove)) }
                }
            }
        }
        if (BuildConfig.DEBUG) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Debug: aplicar bloqueo de licencia")
                Switch(checked = activa, onCheckedChange = { activa = it; repo.activa = it })
            }
        }
    }
}

package app.getslots.licencia

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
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
    val licencia by repo.licencia.collectAsState()
    val error by repo.error.collectAsState()
    val scope = rememberCoroutineScope()
    val mensaje = when {
        licencia == null || licencia?.estado?.conAcceso == true -> R.string.lock_offline // verificación demasiado vieja
        licencia?.estado == EstadoLicencia.LIMITE_DISPOSITIVOS -> R.string.lock_devices
        licencia?.estado == EstadoLicencia.FALTA_VERIFICAR -> R.string.lock_verify
        else -> R.string.lock_expired
    }
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(R.string.lock_title), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(mensaje), Modifier.padding(vertical = 16.dp), color = SlotsColor.TextoSecundario)
        Text(stringResource(R.string.lock_data_safe), color = SlotsColor.TextoSecundario, style = MaterialTheme.typography.bodySmall)
        if (error != ErrorLicencia.NINGUNO) Text(stringResource(R.string.lock_error), Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.error)
        Button(onClick = { scope.launch { repo.revisarSiHaceFalta(forzar = true) } }, Modifier.padding(top = 16.dp)) {
            Text(stringResource(R.string.lock_retry))
        }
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

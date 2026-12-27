package app.getslots.licencia

import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

sealed interface ResultadoRed {
    data class Ok(val json: String) : ResultadoRed
    data class Rechazo(val codigo: Int) : ResultadoRed
    data object SinConexion : ResultadoRed
}

/** Cliente del endpoint `license` (shared/api/license.md). */
class ClienteLicencia(private val endpoint: String = ConfigLicencia.ENDPOINT) {
    suspend fun llamar(
        token: String, accion: String, idInstalacion: String, huella: String, nonce: String, quitarId: String? = null,
    ): ResultadoRed = withContext(Dispatchers.IO) {
        runCatching {
            val body = JSONObject()
                .put("action", accion).put("deviceId", idInstalacion)
                .put("deviceName", "${Build.MANUFACTURER} ${Build.MODEL}".trim())
                .put("hardwareId", huella)
                .put("nonce", nonce)
            if (quitarId != null) body.put("removeId", quitarId)
            val c = URL(endpoint).openConnection() as HttpURLConnection
            try {
                c.requestMethod = "POST"
                c.connectTimeout = 15_000; c.readTimeout = 15_000
                c.doOutput = true
                c.setRequestProperty("Authorization", "Bearer $token")
                c.setRequestProperty("Content-Type", "application/json")
                c.outputStream.use { it.write(body.toString().toByteArray()) }
                if (c.responseCode == 200) ResultadoRed.Ok(c.inputStream.bufferedReader().readText())
                else ResultadoRed.Rechazo(c.responseCode)
            } finally { c.disconnect() }
        }.getOrDefault(ResultadoRed.SinConexion)
    }
}

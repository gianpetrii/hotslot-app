package app.getslots.licencia

import org.json.JSONArray
import org.json.JSONObject

/** Contrato: shared/api/license.md. Estados nuevos del servidor se tratan como «sin acceso» hasta que la app los conozca. */
enum class EstadoLicencia(val clave: String, val conAcceso: Boolean) {
    PRUEBA("trial", true),
    ACTIVA("active", true),
    GRACIA("grace", true),
    GRATIS("free", true),
    VENCIDA("expired", false),
    LIMITE_DISPOSITIVOS("deviceLimit", false),
    FALTA_VERIFICAR("needsVerification", false);

    companion object {
        fun desde(clave: String?): EstadoLicencia = entries.firstOrNull { it.clave == clave } ?: VENCIDA
    }
}

data class Dispositivo(val id: String, val nombre: String, val ultimaVez: Long, val actual: Boolean)

/** Última respuesta del servidor. Los tiempos son milisegundos (hora del servidor en `hasta`). */
data class Licencia(
    val uid: String,
    val estado: EstadoLicencia,
    val hasta: Long?,
    val dispositivos: List<Dispositivo>,
    val verificadaEn: Long,
) {
    fun aJson(): String = JSONObject()
        .put("uid", uid).put("estado", estado.clave).put("hasta", hasta ?: JSONObject.NULL)
        .put("verificadaEn", verificadaEn)
        .put("dispositivos", JSONArray(dispositivos.map {
            JSONObject().put("id", it.id).put("nombre", it.nombre).put("ultimaVez", it.ultimaVez).put("actual", it.actual)
        })).toString()

    companion object {
        fun desdeCache(json: String): Licencia? = runCatching {
            val o = JSONObject(json)
            Licencia(
                o.getString("uid"), EstadoLicencia.desde(o.getString("estado")),
                if (o.isNull("hasta")) null else o.getLong("hasta"),
                o.getJSONArray("dispositivos").let { a -> (0 until a.length()).map { dispositivo(a.getJSONObject(it), "nombre", "ultimaVez", "actual") } },
                o.getLong("verificadaEn"),
            )
        }.getOrNull()

        /** Respuesta del servidor: `{ status, until?, devices: [{id, name, lastSeen, current}], now }`. */
        fun desdeServidor(uid: String, json: String, ahora: Long): Licencia {
            val o = JSONObject(json)
            return Licencia(
                uid, EstadoLicencia.desde(o.optString("status")),
                if (o.isNull("until") || !o.has("until")) null else o.getLong("until"),
                o.optJSONArray("devices")?.let { a -> (0 until a.length()).map { dispositivo(a.getJSONObject(it), "name", "lastSeen", "current") } }.orEmpty(),
                ahora,
            )
        }

        private fun dispositivo(o: JSONObject, nombre: String, visto: String, actual: String) =
            Dispositivo(o.getString("id"), o.optString(nombre), o.optLong(visto), o.optBoolean(actual))
    }
}

object ConfigLicencia {
    const val ENDPOINT = "https://us-central1-slots-app-65932.cloudfunctions.net/license"
    const val REVALIDAR_CADA_MS = 7L * 86_400_000
    const val TOLERANCIA_OFFLINE_MS = 14L * 86_400_000
}

/** ¿Puede usar la app? Misma regla que Mac e iPhone. Sin el sistema activo, siempre sí. */
fun tieneAcceso(
    activa: Boolean,
    sesionIniciada: Boolean,
    licencia: Licencia?,
    ahora: Long,
    suscripcionLocal: Boolean = false,
): Boolean {
    if (!activa) return true
    if (!sesionIniciada || licencia == null) return false
    if (ahora - licencia.verificadaEn > ConfigLicencia.TOLERANCIA_OFFLINE_MS) return false
    return when (licencia.estado) {
        EstadoLicencia.VENCIDA -> suscripcionLocal
        else -> licencia.estado.conAcceso
    }
}

/** Días que le quedan a la prueba (o a la suscripción), redondeando para arriba. */
fun diasRestantes(hasta: Long?, ahora: Long): Int? =
    hasta?.let { (((it - ahora) + 86_399_999L) / 86_400_000L).toInt().coerceAtLeast(0) }

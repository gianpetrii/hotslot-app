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

/** Última respuesta firmada del servidor. El estado y los tiempos salen siempre del comprobante. */
data class Licencia(val comprobante: Comprobante, val dispositivos: List<Dispositivo>) {
    val uid: String get() = comprobante.uid
    val estado: EstadoLicencia get() = EstadoLicencia.desde(comprobante.status)
    val hasta: Long? get() = comprobante.until.takeIf { it > 0 }
    val verificadaEn: Long get() = comprobante.now

    fun aJson(): String = JSONObject()
        .put("uid", comprobante.uid).put("deviceId", comprobante.deviceId).put("status", comprobante.status)
        .put("until", comprobante.until).put("now", comprobante.now).put("nonce", comprobante.nonce).put("sig", comprobante.sig)
        .put("devices", JSONArray(dispositivos.map {
            JSONObject().put("id", it.id).put("name", it.nombre).put("lastSeen", it.ultimaVez).put("current", it.actual)
        })).toString()

    companion object {
        /** Un caché editado (o de antes de la firma) no pasa: hay que volver a preguntarle al servidor. */
        fun desdeCache(json: String, verificador: Verificador): Licencia? = runCatching {
            val o = JSONObject(json)
            val c = Comprobante(
                o.getString("uid"), o.getString("deviceId"), o.getString("status"),
                o.getLong("until"), o.getLong("now"), o.getString("nonce"), o.getString("sig"),
            )
            Licencia(c, dispositivos(o)).takeIf { verificador.firmaValida(c) }
        }.getOrNull()

        /** null si la respuesta no es de esta cuenta, de este teléfono y de esta consulta, o no está bien firmada. */
        fun desdeServidor(json: String, uid: String, deviceId: String, nonce: String, verificador: Verificador): Licencia? = runCatching {
            val o = JSONObject(json)
            val c = Comprobante(
                o.getString("uid"), deviceId, o.getString("status"),
                o.optLong("until", 0), o.getLong("now"), o.getString("nonce"), o.getString("sig"),
            )
            Licencia(c, dispositivos(o)).takeIf { c.uid == uid && c.nonce == nonce && verificador.firmaValida(c) }
        }.getOrNull()

        private fun dispositivos(o: JSONObject): List<Dispositivo> = o.optJSONArray("devices")?.let { a ->
            (0 until a.length()).map {
                val d = a.getJSONObject(it)
                Dispositivo(d.getString("id"), d.optString("name"), d.optLong("lastSeen"), d.optBoolean("current"))
            }
        }.orEmpty()
    }
}

object ConfigLicencia {
    const val ENDPOINT = "https://us-central1-slots-app-65932.cloudfunctions.net/license"
    const val REVALIDAR_CADA_MS = 7L * 86_400_000
    const val TOLERANCIA_OFFLINE_MS = 14L * 86_400_000
    /** Margen para relojes que se desvían un poco. */
    const val DESVIO_RELOJ_MS = 5L * 60_000
}

/**
 * ¿Puede usar la app? Misma regla que Mac e iPhone. Sin el sistema activo, siempre sí.
 * La firma ya se comprobó al crear [licencia]; acá se mira que sea de este teléfono y que siga vigente.
 */
fun tieneAcceso(
    activa: Boolean,
    uid: String?,
    deviceId: String,
    licencia: Licencia?,
    ahora: Long,
    suscripcionLocal: Boolean = false,
): Boolean {
    if (!activa) return true
    if (uid == null || licencia == null || licencia.uid != uid || licencia.comprobante.deviceId != deviceId) return false
    // Reloj atrasado respecto de la última hora firmada, o demasiado tiempo sin conexión.
    if (ahora < licencia.verificadaEn - ConfigLicencia.DESVIO_RELOJ_MS) return false
    if (ahora - licencia.verificadaEn > ConfigLicencia.TOLERANCIA_OFFLINE_MS) return false
    return when (licencia.estado) {
        // La prueba y el acceso gratis terminan en su fecha aunque no haya conexión.
        EstadoLicencia.PRUEBA, EstadoLicencia.GRATIS -> licencia.hasta.let { it == null || ahora < it }
        EstadoLicencia.VENCIDA -> suscripcionLocal
        else -> licencia.estado.conAcceso
    }
}

/** Días que le quedan a la prueba (o a la suscripción), redondeando para arriba. */
fun diasRestantes(hasta: Long?, ahora: Long): Int? =
    hasta?.let { (((it - ahora) + 86_399_999L) / 86_400_000L).toInt().coerceAtLeast(0) }

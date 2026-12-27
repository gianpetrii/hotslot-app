package app.getslots.licencia

import com.google.crypto.tink.subtle.Ed25519Verify
import java.util.Base64

/** Comprobante firmado por el servidor (ver «Respuesta firmada» en shared/api/license.md). */
data class Comprobante(
    val uid: String,
    val deviceId: String,
    val status: String,
    /** Vencimiento en milisegundos, 0 si no tiene. */
    val until: Long,
    /** Hora del servidor al responder. */
    val now: Long,
    val nonce: String,
    val sig: String,
) {
    val textoFirmado: String get() = "slots-license-v1|$uid|$deviceId|$status|$until|$now|$nonce"
}

/** Comprueba la firma Ed25519. La clave privada vive solo en el servidor. */
class Verificador(clavePublica: ByteArray) {
    private val ed25519 = Ed25519Verify(clavePublica)

    fun firmaValida(c: Comprobante): Boolean = runCatching {
        ed25519.verify(Base64.getDecoder().decode(c.sig), c.textoFirmado.toByteArray())
    }.isSuccess

    companion object {
        private const val SPKI = "MCowBQYDK2VwAyEA2RW2zjzS9CT6ZgTo0zmHvB5uocJWr/oe5qkIoL67Xhg="
        /** SPKI de Ed25519: 12 bytes de cabecera y 32 de clave. */
        val PRODUCCION by lazy { Verificador(Base64.getDecoder().decode(SPKI).takeLast(32).toByteArray()) }
    }
}

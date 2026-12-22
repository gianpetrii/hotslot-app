package app.getslots.licencia

import android.content.Context
import android.provider.Settings
import java.security.MessageDigest
import java.util.UUID

/**
 * Sesión de la cuenta. La implementación real (Firebase Auth) llega cuando esté el google-services.json del proyecto;
 * hasta entonces la app corre con [SinCuenta].
 */
interface Cuenta {
    val uid: String?
    val sesionIniciada: Boolean get() = uid != null
    /** Token de Firebase para el servidor; null si no hay sesión. */
    suspend fun tokenDeId(): String?
}

object SinCuenta : Cuenta {
    override val uid: String? = null
    override suspend fun tokenDeId(): String? = null
}

object Identidad {
    /** Identificador de esta instalación (cuenta dispositivos). */
    fun idDeInstalacion(context: Context): String {
        val prefs = context.getSharedPreferences("slots", Context.MODE_PRIVATE)
        return prefs.getString("deviceId", null) ?: UUID.randomUUID().toString().also { prefs.edit().putString("deviceId", it).apply() }
    }

    /** Huella estable: sobrevive a reinstalar, no a un reseteo de fábrica. SHA-256 en hex de `slots-hw-v1:` + ANDROID_ID. */
    fun huellaDeEquipo(context: Context): String {
        val androidId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID).orEmpty()
        return huella(androidId)
    }

    fun huella(androidId: String): String =
        MessageDigest.getInstance("SHA-256").digest("slots-hw-v1:$androidId".toByteArray())
            .joinToString("") { "%02x".format(it) }
}

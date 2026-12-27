package app.getslots.licencia

import android.content.Context
import app.getslots.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ErrorLicencia { NINGUNO, SIN_SESION, SIN_CONEXION, RECHAZADA }

class RepositorioLicencia(
    private val context: Context,
    var cuenta: Cuenta = SinCuenta,
    private val cliente: ClienteLicencia = ClienteLicencia(),
    private val reloj: () -> Long = System::currentTimeMillis,
    private val verificador: Verificador = Verificador.PRODUCCION,
) {
    private val prefs = context.getSharedPreferences("slots", Context.MODE_PRIVATE)

    private val _licencia = MutableStateFlow(cargarCache())
    val licencia: StateFlow<Licencia?> = _licencia.asStateFlow()
    private val _error = MutableStateFlow(ErrorLicencia.NINGUNO)
    val error: StateFlow<ErrorLicencia> = _error.asStateFlow()
    private val _revisando = MutableStateFlow(false)
    val revisando: StateFlow<Boolean> = _revisando.asStateFlow()

    /** Suscripción de Google Play vigente en este teléfono (se completa con el hito de cobro). */
    var suscripcionLocal = false

    /** El bloqueo está apagado hasta publicar; en debug se prende desde Ajustes. */
    var activa: Boolean
        get() = BuildConfig.LICENCIA_ACTIVA || (BuildConfig.DEBUG && prefs.getBoolean("licenciaActivaDebug", false))
        set(v) { prefs.edit().putBoolean("licenciaActivaDebug", v).apply() }

    fun tieneAcceso(): Boolean =
        tieneAcceso(activa, cuenta.uid, Identidad.idDeInstalacion(context), licencia.value, reloj(), suscripcionLocal)

    // Recién se bloquea cuando ya hay una respuesta (guardada o del servidor): no parpadea al arrancar.
    fun estaBloqueada(): Boolean = activa && cuenta.sesionIniciada && !tieneAcceso() && !revisando.value &&
        (licencia.value != null || error.value != ErrorLicencia.NINGUNO)

    /** Revalida si pasaron más de 7 días (o si se fuerza). */
    suspend fun revisarSiHaceFalta(forzar: Boolean = false) {
        val actual = licencia.value
        if (!cuenta.sesionIniciada) { _licencia.value = null; return }
        if (!forzar && actual != null && actual.uid == cuenta.uid && tieneAcceso() &&
            reloj() - actual.verificadaEn in 0 until ConfigLicencia.REVALIDAR_CADA_MS
        ) return
        consultar("check", null)
    }

    suspend fun quitarDispositivo(id: String) = consultar("removeDevice", id)

    private suspend fun consultar(accion: String, quitarId: String?) {
        val uid = cuenta.uid
        val token = cuenta.tokenDeId()
        if (uid == null || token == null) { _error.value = ErrorLicencia.SIN_SESION; return }
        _revisando.value = true
        _error.value = ErrorLicencia.NINGUNO
        try {
            val id = Identidad.idDeInstalacion(context)
            val nonce = java.util.UUID.randomUUID().toString()
            when (val r = cliente.llamar(token, accion, id, Identidad.huellaDeEquipo(context), nonce, quitarId)) {
                is ResultadoRed.Ok -> Licencia.desdeServidor(r.json, uid, id, nonce, verificador)
                    ?.let { _licencia.value = it; prefs.edit().putString("licencia", it.aJson()).apply() }
                    ?: run { _error.value = ErrorLicencia.RECHAZADA }
                is ResultadoRed.Rechazo -> _error.value = ErrorLicencia.RECHAZADA
                ResultadoRed.SinConexion -> _error.value = ErrorLicencia.SIN_CONEXION
            }
        } finally { _revisando.value = false }
    }

    fun cerrarSesion() {
        _licencia.value = null
        prefs.edit().remove("licencia").apply()
    }

    private fun cargarCache(): Licencia? = prefs.getString("licencia", null)?.let { Licencia.desdeCache(it, verificador) }
}

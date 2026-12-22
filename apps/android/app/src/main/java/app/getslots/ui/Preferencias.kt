package app.getslots.ui

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/** Preferencias de Ajustes que se guardan solo en el dispositivo. */
object Preferencias {
    private fun prefs(c: Context) = c.getSharedPreferences("slots_ajustes", Context.MODE_PRIVATE)

    /** «es», «en» o null = seguir el idioma del teléfono. */
    fun idioma(c: Context): String? = prefs(c).getString("idioma", null)
    fun elegirIdioma(c: Context, idioma: String?) = prefs(c).edit().putString("idioma", idioma).apply()

    fun confirmarBorrado(c: Context) = prefs(c).getBoolean("confirmarBorrarBiblioteca", true)
    fun elegirConfirmarBorrado(c: Context, v: Boolean) = prefs(c).edit().putBoolean("confirmarBorrarBiblioteca", v).apply()

    /** El mismo contexto, con los textos en el idioma elegido. */
    fun conIdioma(base: Context): Context {
        val idioma = idioma(base) ?: return base
        val config = Configuration(base.resources.configuration).apply { setLocale(Locale(idioma)) }
        return base.createConfigurationContext(config)
    }
}

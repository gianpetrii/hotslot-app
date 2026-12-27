package app.getslots.licencia

import com.google.crypto.tink.subtle.Ed25519Sign
import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LicenciaTest {
    private val ahora = 1_800_000_000_000L
    private val dia = 86_400_000L
    private val par = Ed25519Sign.KeyPair.newKeyPair()
    private val verificador = Verificador(par.publicKey)

    private fun firmado(status: String, now: Long = ahora, until: Long = 0, nonce: String = "n"): Comprobante {
        val c = Comprobante("u", "tel", status, until, now, nonce, "")
        return c.copy(sig = Base64.getEncoder().encodeToString(Ed25519Sign(par.privateKey).sign(c.textoFirmado.toByteArray())))
    }
    private fun lic(status: String, now: Long = ahora, until: Long = 0) = Licencia(firmado(status, now, until), emptyList())
    private fun acceso(l: Licencia?, momento: Long = ahora, local: Boolean = false) = tieneAcceso(true, "u", "tel", l, momento, local)
    private fun respuesta(c: Comprobante) =
        """{"status":"${c.status}","until":${c.until},"now":${c.now},"uid":"${c.uid}","nonce":"${c.nonce}","sig":"${c.sig}",""" +
            """"devices":[{"id":"tel","name":"Pixel","lastSeen":5,"current":true}]}"""

    @Test fun sinSistemaActivoSiempreHayAcceso() = assertTrue(tieneAcceso(false, null, "tel", null, ahora))
    @Test fun sinSesionNoHayAcceso() = assertFalse(tieneAcceso(true, null, "tel", lic("active"), ahora))
    @Test fun otraCuentaOtroTelefonoNo() {
        assertFalse(tieneAcceso(true, "otro", "tel", lic("active"), ahora))
        assertFalse(tieneAcceso(true, "u", "otro", lic("active"), ahora))
    }
    @Test fun estados() {
        listOf("trial", "active", "grace", "free").forEach { assertTrue(it, acceso(lic(it))) }
        listOf("expired", "deviceLimit", "needsVerification", "algoNuevo").forEach { assertFalse(it, acceso(lic(it))) }
        assertTrue(acceso(lic("expired"), local = true))
    }
    @Test fun pruebaYGratisTerminanEnSuFecha() {
        assertTrue(acceso(lic("trial", until = ahora + dia)))
        assertFalse(acceso(lic("trial", until = ahora + dia), momento = ahora + 2 * dia))
        assertFalse(acceso(lic("free", until = ahora + dia), momento = ahora + 2 * dia))
    }
    @Test fun toleranciaSinConexion() {
        assertTrue(acceso(lic("active"), momento = ahora + 13 * dia))
        assertFalse(acceso(lic("active"), momento = ahora + 15 * dia))
    }
    @Test fun relojAtrasadoNoDaAcceso() {
        assertTrue(acceso(lic("active"), momento = ahora - 60_000))
        assertFalse(acceso(lic("active"), momento = ahora - dia))
    }
    @Test fun estadoDesconocidoNoDaAcceso() = assertEquals(EstadoLicencia.VENCIDA, EstadoLicencia.desde("algoNuevo"))

    @Test fun respuestaBienFirmada() {
        val l = Licencia.desdeServidor(respuesta(firmado("trial", until = ahora + dia)), "u", "tel", "n", verificador)!!
        assertEquals(EstadoLicencia.PRUEBA, l.estado)
        assertEquals(ahora + dia, l.hasta)
        assertEquals("Pixel", l.dispositivos.single().nombre)
    }
    @Test fun respuestaTocadaORepetidaNoVale() {
        val json = respuesta(firmado("expired"))
        assertNull(Licencia.desdeServidor(json.replace("\"expired\"", "\"active\""), "u", "tel", "n", verificador))
        assertNull(Licencia.desdeServidor(json, "u", "tel", "otro-nonce", verificador))
        assertNull(Licencia.desdeServidor(json, "otro", "tel", "n", verificador))
        assertNull(Licencia.desdeServidor(json, "u", "otro", "n", verificador))
        assertNull(Licencia.desdeServidor(json, "u", "tel", "n", Verificador.PRODUCCION))
    }
    @Test fun cacheIdaYVueltaYEditado() {
        val l = Licencia(firmado("active"), listOf(Dispositivo("tel", "Pixel", 5, true)))
        assertEquals(l, Licencia.desdeCache(l.aJson(), verificador))
        assertNull(Licencia.desdeCache(l.aJson().replace("$ahora", "${ahora + dia}"), verificador))
        assertNull(Licencia.desdeCache("basura", verificador))
    }

    @Test fun diasRestantesRedondeaParaArriba() {
        assertEquals(1, diasRestantes(ahora + 1, ahora))
        assertEquals(30, diasRestantes(ahora + 30 * 86_400_000L, ahora))
        assertEquals(0, diasRestantes(ahora - 5, ahora))
        assertNull(diasRestantes(null, ahora))
    }

    @Test fun huellaEsSha256EnHex() {
        val h = Identidad.huella("abc")
        assertEquals(64, h.length)
        assertTrue(h.matches(Regex("[0-9a-f]{64}")))
        assertEquals(h, Identidad.huella("abc"))
    }
}

package app.getslots.licencia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LicenciaTest {
    private val ahora = 1_800_000_000_000L
    private fun lic(e: EstadoLicencia, verificada: Long = ahora) = Licencia("u", e, null, emptyList(), verificada)

    @Test fun sinSistemaActivoSiempreHayAcceso() = assertTrue(tieneAcceso(false, false, null, ahora))
    @Test fun sinSesionNoHayAcceso() = assertFalse(tieneAcceso(true, false, null, ahora))
    @Test fun pruebaTieneAcceso() = assertTrue(tieneAcceso(true, true, lic(EstadoLicencia.PRUEBA), ahora))
    @Test fun graciaYGratisTienenAcceso() {
        assertTrue(tieneAcceso(true, true, lic(EstadoLicencia.GRACIA), ahora))
        assertTrue(tieneAcceso(true, true, lic(EstadoLicencia.GRATIS), ahora))
    }
    @Test fun vencidaBloquea() = assertFalse(tieneAcceso(true, true, lic(EstadoLicencia.VENCIDA), ahora))
    @Test fun vencidaConSuscripcionLocalPasa() = assertTrue(tieneAcceso(true, true, lic(EstadoLicencia.VENCIDA), ahora, suscripcionLocal = true))
    @Test fun limiteDeDispositivosBloquea() = assertFalse(tieneAcceso(true, true, lic(EstadoLicencia.LIMITE_DISPOSITIVOS), ahora))
    @Test fun toleranciaOffline() {
        val hace13 = ahora - 13 * 86_400_000L
        val hace15 = ahora - 15 * 86_400_000L
        assertTrue(tieneAcceso(true, true, lic(EstadoLicencia.ACTIVA, hace13), ahora))
        assertFalse(tieneAcceso(true, true, lic(EstadoLicencia.ACTIVA, hace15), ahora))
    }
    @Test fun estadoDesconocidoNoDaAcceso() = assertEquals(EstadoLicencia.VENCIDA, EstadoLicencia.desde("algoNuevo"))

    @Test fun respuestaDelServidor() {
        val json = """{"status":"trial","until":1800864000000,"devices":[{"id":"a","name":"Pixel","lastSeen":5,"current":true}],"now":1}"""
        val l = Licencia.desdeServidor("u", json, ahora)
        assertEquals(EstadoLicencia.PRUEBA, l.estado)
        assertEquals(1800864000000L, l.hasta)
        assertEquals("Pixel", l.dispositivos.single().nombre)
        assertTrue(l.dispositivos.single().actual)
    }

    @Test fun cacheIdaYVuelta() {
        val l = Licencia("u", EstadoLicencia.ACTIVA, null, listOf(Dispositivo("a", "Pixel", 5, true)), ahora)
        assertEquals(l, Licencia.desdeCache(l.aJson()))
        assertNull(Licencia.desdeCache("basura"))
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

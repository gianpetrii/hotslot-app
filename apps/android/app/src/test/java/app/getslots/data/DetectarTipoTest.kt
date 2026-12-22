package app.getslots.data

import org.junit.Assert.assertEquals
import org.junit.Test

class DetectarTipoTest {
    @Test fun vacio() = assertEquals(TipoSlot.VACIO, detectarTipo("  "))
    @Test fun link() = assertEquals(TipoSlot.LINK, detectarTipo(" https://getslots.app "))
    @Test fun color() = assertEquals(TipoSlot.COLOR, detectarTipo("#E2501D"))
    @Test fun texto() = assertEquals(TipoSlot.TEXTO, detectarTipo("hola https://x.com"))
}

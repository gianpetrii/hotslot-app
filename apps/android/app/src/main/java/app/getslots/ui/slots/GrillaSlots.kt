package app.getslots.ui.slots

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.ParentDataModifier
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private class Filas(val n: Int) : ParentDataModifier {
    override fun Density.modifyParentData(parentData: Any?): Any = this@Filas
}

/** Cuántas filas ocupa una card en la grilla (1 o 2). */
fun Modifier.filas(n: Int): Modifier = this.then(Filas(n))

/** Grilla de dos columnas con cards de alto variable. Cada card va a la columna más corta (igual que SlotGridLayout en iOS). */
@Composable
fun GrillaSlots(modifier: Modifier = Modifier, espacio: Dp = 8.dp, altoFila: Dp = 166.dp, contenido: @Composable () -> Unit) {
    Layout(contenido, modifier) { medidos, restricciones ->
        val ancho = restricciones.maxWidth
        val sp = espacio.roundToPx()
        val col = (ancho - sp) / 2
        val fila = altoFila.roundToPx()
        val alturas = intArrayOf(0, 0)
        val colocados = medidos.map { m ->
            val filas = ((m.parentData as? Filas)?.n ?: 1)
            val alto = filas * fila + (filas - 1) * sp
            val c = if (alturas[1] < alturas[0]) 1 else 0
            val y = if (alturas[c] == 0) 0 else alturas[c] + sp
            alturas[c] = y + alto
            Triple(m.measure(androidx.compose.ui.unit.Constraints.fixed(col, alto)), c * (col + sp), y)
        }
        layout(ancho, maxOf(alturas[0], alturas[1])) { colocados.forEach { (p, x, y) -> p.place(x, y) } }
    }
}

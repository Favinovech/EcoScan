package pe.ecoscan.app.domain.fingerprint

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PerceptualHashTest {

    private fun ramp(ascending: Boolean): IntArray = IntArray(72) { index ->
        if (ascending) (index * 3) % 256 else 255 - (index * 3) % 256
    }

    @Test
    fun `dos imagenes identicas tienen distancia cero`() {
        val pixels = ramp(ascending = true)

        val hashA = PerceptualHash.hash(pixels)
        val hashB = PerceptualHash.hash(pixels.copyOf())

        assertEquals(0, PerceptualHash.hammingDistance(hashA, hashB))
    }

    @Test
    fun `un cambio pequeno da una distancia pequena`() {
        val original = ramp(ascending = true)
        // Solo invierte la comparación de la primera fila (columnas 0-1): un bit distinto.
        val modified = original.copyOf().also { it[1] = it[0] - 1 }

        val hashOriginal = PerceptualHash.hash(original)
        val hashModified = PerceptualHash.hash(modified)

        assertEquals(1, PerceptualHash.hammingDistance(hashOriginal, hashModified))
    }

    @Test
    fun `imagenes muy distintas dan una distancia grande`() {
        val ascending = ramp(ascending = true)
        val descending = ramp(ascending = false)

        val distance = PerceptualHash.hammingDistance(
            PerceptualHash.hash(ascending),
            PerceptualHash.hash(descending)
        )

        assertTrue(distance > DuplicateScanPolicy.DUPLICATE_HAMMING_THRESHOLD)
    }
}

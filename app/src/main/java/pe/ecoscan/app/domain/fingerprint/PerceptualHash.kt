package pe.ecoscan.app.domain.fingerprint

// dHash de 64 bits: compara cada píxel con el de su derecha en una cuadrícula de 9x8 en
// escala de grises. Es estable ante cambios pequeños de luz o encuadre, así que dos fotos
// del mismo residuo dan hashes con distancia de Hamming baja.
object PerceptualHash {
    const val GRID_WIDTH = 9
    const val GRID_HEIGHT = 8

    fun hash(pixels: IntArray): Long {
        require(pixels.size == GRID_WIDTH * GRID_HEIGHT) {
            "Se esperaban ${GRID_WIDTH * GRID_HEIGHT} píxeles, llegaron ${pixels.size}"
        }
        var result = 0L
        var bit = 0
        for (row in 0 until GRID_HEIGHT) {
            for (col in 0 until GRID_WIDTH - 1) {
                val left = pixels[row * GRID_WIDTH + col]
                val right = pixels[row * GRID_WIDTH + col + 1]
                if (left > right) result = result or (1L shl bit)
                bit++
            }
        }
        return result
    }

    fun hammingDistance(a: Long, b: Long): Int = java.lang.Long.bitCount(a xor b)
}

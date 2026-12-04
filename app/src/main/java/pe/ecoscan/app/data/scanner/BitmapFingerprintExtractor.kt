package pe.ecoscan.app.data.scanner

import android.graphics.Bitmap
import kotlinx.coroutines.withContext
import pe.ecoscan.app.core.common.DispatcherProvider
import pe.ecoscan.app.domain.fingerprint.PerceptualHash
import pe.ecoscan.app.domain.repository.ScanImageHasher
import javax.inject.Inject

// Convierte la foto capturada a la cuadrícula de 9x8 píxeles en escala de grises que espera
// PerceptualHash (dominio). Reducir la foto completa a 9x8 en un solo paso con
// createScaledBitmap no sirve: con una reducción de cientos de veces, el filtro bilineal solo
// lee unos pocos píxeles de cada celda, así que la huella queda a merced del ruido y de
// desplazamientos mínimos entre dos fotos del mismo residuo. Por eso:
// 1) se recorta el 70% central de la foto, donde el usuario apunta al residuo, para que el
//    fondo pese menos;
// 2) se reduce por etapas, a la mitad cada vez y con filtro, hasta quedar cerca de 72x64
//    (9x8 celdas de 8x8 píxeles), que es la forma segura de reducir sin perder información;
// 3) cada una de las 9x8 celdas finales se calcula como el promedio de gris de todo su
//    bloque, no de un único píxel muestreado.
// La conversión de Bitmap vive aquí porque el dominio no puede depender de Android;
// ScanImageHasher es el contrato que lo expone al dominio.
class BitmapFingerprintExtractor @Inject constructor(
    private val dispatcherProvider: DispatcherProvider
) : ScanImageHasher {

    override suspend fun extractPixels(bitmap: Bitmap): IntArray = withContext(dispatcherProvider.default) {
        val cropped = centerCrop(bitmap)
        val downscaled = downscaleInStages(cropped)
        val pixels = averageCells(downscaled)
        if (downscaled !== cropped) downscaled.recycle()
        if (cropped !== bitmap) cropped.recycle()
        pixels
    }

    // Recorta el CROP_FRACTION central de la foto: el residuo suele estar al centro del
    // encuadre, y descartar el borde reduce el peso del fondo en la huella.
    private fun centerCrop(bitmap: Bitmap): Bitmap {
        val cropWidth = (bitmap.width * CROP_FRACTION).toInt().coerceAtLeast(1)
        val cropHeight = (bitmap.height * CROP_FRACTION).toInt().coerceAtLeast(1)
        val x = (bitmap.width - cropWidth) / 2
        val y = (bitmap.height - cropHeight) / 2
        return Bitmap.createBitmap(bitmap, x, y, cropWidth, cropHeight)
    }

    // Reduce a la mitad, con filtro, mientras la siguiente mitad siga siendo igual o más
    // grande que el tamaño objetivo. Cada reducción a la mitad promedia información real de
    // la imagen anterior, al contrario de una única reducción drástica.
    private fun downscaleInStages(source: Bitmap): Bitmap {
        var current = source
        while (current.width / 2 >= TARGET_WIDTH && current.height / 2 >= TARGET_HEIGHT) {
            val next = Bitmap.createScaledBitmap(current, current.width / 2, current.height / 2, true)
            if (current !== source) current.recycle()
            current = next
        }
        return current
    }

    // Cada una de las 9x8 celdas de PerceptualHash es el promedio de gris de su bloque
    // dentro de la imagen ya reducida, no un único píxel muestreado.
    private fun averageCells(bitmap: Bitmap): IntArray {
        val cellWidth = bitmap.width.toDouble() / PerceptualHash.GRID_WIDTH
        val cellHeight = bitmap.height.toDouble() / PerceptualHash.GRID_HEIGHT
        return IntArray(PerceptualHash.GRID_WIDTH * PerceptualHash.GRID_HEIGHT) { index ->
            val col = index % PerceptualHash.GRID_WIDTH
            val row = index / PerceptualHash.GRID_WIDTH
            val startX = (col * cellWidth).toInt()
            val endX = (((col + 1) * cellWidth).toInt()).coerceAtMost(bitmap.width).coerceAtLeast(startX + 1)
            val startY = (row * cellHeight).toInt()
            val endY = (((row + 1) * cellHeight).toInt()).coerceAtMost(bitmap.height).coerceAtLeast(startY + 1)
            averageGray(bitmap, startX, startY, endX, endY)
        }
    }

    private fun averageGray(bitmap: Bitmap, startX: Int, startY: Int, endX: Int, endY: Int): Int {
        var sum = 0L
        var count = 0
        for (y in startY until endY) {
            for (x in startX until endX) {
                val pixel = bitmap.getPixel(x, y)
                val r = (pixel shr 16) and 0xFF
                val g = (pixel shr 8) and 0xFF
                val b = pixel and 0xFF
                sum += (r + g + b) / 3
                count++
            }
        }
        return (sum / count).toInt()
    }

    private companion object {
        const val CROP_FRACTION = 0.7f
        const val TARGET_WIDTH = PerceptualHash.GRID_WIDTH * 8
        const val TARGET_HEIGHT = PerceptualHash.GRID_HEIGHT * 8
    }
}

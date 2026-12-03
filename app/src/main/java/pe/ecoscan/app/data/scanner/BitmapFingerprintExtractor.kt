package pe.ecoscan.app.data.scanner

import android.graphics.Bitmap
import kotlinx.coroutines.withContext
import pe.ecoscan.app.core.common.DispatcherProvider
import pe.ecoscan.app.domain.fingerprint.PerceptualHash
import pe.ecoscan.app.domain.repository.ScanImageHasher
import javax.inject.Inject

// Convierte la foto capturada a la cuadrícula de 9x8 píxeles en escala de grises que
// espera PerceptualHash (dominio). La conversión de Bitmap vive aquí porque el dominio no
// puede depender de Android; ScanImageHasher es el contrato que lo expone al dominio.
class BitmapFingerprintExtractor @Inject constructor(
    private val dispatcherProvider: DispatcherProvider
) : ScanImageHasher {
    override suspend fun extractPixels(bitmap: Bitmap): IntArray = withContext(dispatcherProvider.default) {
        val scaled = Bitmap.createScaledBitmap(
            bitmap, PerceptualHash.GRID_WIDTH, PerceptualHash.GRID_HEIGHT, true
        )
        val pixels = IntArray(PerceptualHash.GRID_WIDTH * PerceptualHash.GRID_HEIGHT) { index ->
            val x = index % PerceptualHash.GRID_WIDTH
            val y = index / PerceptualHash.GRID_WIDTH
            val pixel = scaled.getPixel(x, y)
            val r = (pixel shr 16) and 0xFF
            val g = (pixel shr 8) and 0xFF
            val b = pixel and 0xFF
            (r + g + b) / 3
        }
        if (scaled !== bitmap) scaled.recycle()
        pixels
    }
}

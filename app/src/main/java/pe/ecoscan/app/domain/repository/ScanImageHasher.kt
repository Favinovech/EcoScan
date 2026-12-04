package pe.ecoscan.app.domain.repository

import android.graphics.Bitmap

// Convierte la foto capturada en los píxeles de escala de grises que espera PerceptualHash
// (dominio). Misma excepción que WasteClassifier: el dominio no procesa Bitmap directamente,
// pero puede recibirlo como entrada de esta interfaz.
interface ScanImageHasher {
    suspend fun extractPixels(bitmap: Bitmap): IntArray
}

package pe.ecoscan.app.domain.fingerprint

import pe.ecoscan.app.domain.model.ScanFingerprint

// Regla anti-fraude (HU10 parte 1): un escaneo es duplicado si el mismo usuario registró,
// dentro de las últimas 24 horas, una foto con distancia de Hamming <= 8 frente a la nueva,
// y ese registro todavía está en su historial (uno eliminado deja de contar).
object DuplicateScanPolicy {
    const val DUPLICATE_WINDOW_MS = 24 * 60 * 60 * 1000L
    const val DUPLICATE_HAMMING_THRESHOLD = 8

    fun isDuplicate(
        uid: String,
        candidateHash: Long,
        nowMillis: Long,
        previousScans: List<ScanFingerprint>
    ): Boolean = previousScans.any { previous ->
        previous.uid == uid &&
            !previous.isRecordDeleted &&
            nowMillis - previous.recordedAt in 0..DUPLICATE_WINDOW_MS &&
            PerceptualHash.hammingDistance(candidateHash, previous.hash) <= DUPLICATE_HAMMING_THRESHOLD
    }
}

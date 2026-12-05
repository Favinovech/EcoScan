package pe.ecoscan.app.domain.usecase

import kotlinx.coroutines.flow.first
import pe.ecoscan.app.domain.fingerprint.DuplicateScanPolicy
import pe.ecoscan.app.domain.fingerprint.PerceptualHash
import pe.ecoscan.app.domain.repository.AuthRepository
import pe.ecoscan.app.domain.repository.ScanFingerprintRepository
import javax.inject.Inject

// Resultado de evaluar una foto: si es duplicada y el hash calculado (para no recalcularlo
// si hay que guardar una huella nueva).
data class DuplicateCheckResult(val isDuplicate: Boolean, val hash: Long)

// Calcula la huella de la foto y la compara contra las huellas recientes del usuario
// (HU10 parte 1). No guarda nada: quien orquesta el registro decide si la huella se
// guarda, y solo después de que el registro se haya guardado.
class CheckDuplicateScanUseCase @Inject constructor(
    private val fingerprintRepository: ScanFingerprintRepository,
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(
        pixels: IntArray,
        nowMillis: Long = System.currentTimeMillis()
    ): DuplicateCheckResult {
        val hash = PerceptualHash.hash(pixels)
        val uid = authRepository.currentUser.first()?.uid
            ?: return DuplicateCheckResult(isDuplicate = false, hash = hash)

        val recentScans = fingerprintRepository.getRecentFingerprints(
            uid = uid,
            sinceMillis = nowMillis - DuplicateScanPolicy.DUPLICATE_WINDOW_MS
        )
        val isDuplicate = DuplicateScanPolicy.isDuplicate(uid, hash, nowMillis, recentScans)
        return DuplicateCheckResult(isDuplicate, hash)
    }
}

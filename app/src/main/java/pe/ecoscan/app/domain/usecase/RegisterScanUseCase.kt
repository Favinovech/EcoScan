package pe.ecoscan.app.domain.usecase

import android.graphics.Bitmap
import kotlinx.coroutines.flow.first
import pe.ecoscan.app.domain.model.ScanFingerprint
import pe.ecoscan.app.domain.model.WasteCategory
import pe.ecoscan.app.domain.model.WasteRecord
import pe.ecoscan.app.domain.repository.AuthRepository
import pe.ecoscan.app.domain.repository.ScanFingerprintRepository
import pe.ecoscan.app.domain.repository.ScanImageHasher
import pe.ecoscan.app.domain.repository.WasteRecordRepository
import javax.inject.Inject

// Resultado de intentar registrar un escaneo.
sealed interface RegisterScanResult {
    data class Saved(val record: WasteRecord) : RegisterScanResult
    data object Duplicate : RegisterScanResult
    data object NoSession : RegisterScanResult
    data object Error : RegisterScanResult
}

// Orquesta el guardado de un escaneo válido (HU10 parte 1): calcula la huella de la foto,
// revisa si es duplicada y, solo si no lo es, guarda el registro y recién entonces su huella
// (enlazada por syncId). Un escaneo duplicado no se guarda y no suma puntos.
class RegisterScanUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val wasteRecordRepository: WasteRecordRepository,
    private val scanFingerprintRepository: ScanFingerprintRepository,
    private val scanImageHasher: ScanImageHasher,
    private val checkDuplicateScan: CheckDuplicateScanUseCase,
    private val calculateScanPoints: CalculateScanPointsUseCase
) {
    suspend operator fun invoke(
        bitmap: Bitmap,
        category: WasteCategory,
        weightKg: Double,
        nowMillis: Long = System.currentTimeMillis()
    ): RegisterScanResult {
        val uid = authRepository.currentUser.first()?.uid ?: return RegisterScanResult.NoSession

        val pixels = scanImageHasher.extractPixels(bitmap)
        val duplicateCheck = checkDuplicateScan(pixels, nowMillis)
        if (duplicateCheck.isDuplicate) return RegisterScanResult.Duplicate

        val record = WasteRecord(
            id = "0",
            category = category,
            weightKg = weightKg,
            points = calculateScanPoints(category, weightKg),
            recordedAt = nowMillis
        )
        val syncId = wasteRecordRepository.insertWasteRecord(record).getOrElse {
            return RegisterScanResult.Error
        }

        scanFingerprintRepository.saveFingerprint(
            ScanFingerprint(
                uid = uid,
                hash = duplicateCheck.hash,
                recordedAt = nowMillis,
                recordSyncId = syncId
            )
        )
        return RegisterScanResult.Saved(record)
    }
}

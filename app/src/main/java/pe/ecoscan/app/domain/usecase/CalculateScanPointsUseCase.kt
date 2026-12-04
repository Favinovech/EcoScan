package pe.ecoscan.app.domain.usecase

import pe.ecoscan.app.domain.model.WasteCategory
import pe.ecoscan.app.domain.model.WasteDisposalInfo
import javax.inject.Inject

// Puntos por un escaneo válido: puntos/kg de la categoría x peso, mínimo 1. La misma
// fórmula que usaba ScanViewModel, ahora compartida con UpdateWasteRecordUseCase.
class CalculateScanPointsUseCase @Inject constructor() {
    operator fun invoke(category: WasteCategory, weightKg: Double): Int =
        (WasteDisposalInfo.getDefaultPoints(category) * weightKg).toInt().coerceAtLeast(1)
}

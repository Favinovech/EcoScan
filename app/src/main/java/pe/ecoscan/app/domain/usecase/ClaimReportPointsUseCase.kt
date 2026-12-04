package pe.ecoscan.app.domain.usecase

import kotlinx.coroutines.flow.first
import pe.ecoscan.app.core.network.ConnectivityObserver
import pe.ecoscan.app.domain.model.PointTransaction
import pe.ecoscan.app.domain.model.PointTransactionType
import pe.ecoscan.app.domain.repository.AuthRepository
import pe.ecoscan.app.domain.repository.CommunityReportRepository
import pe.ecoscan.app.domain.repository.EcoPointsRepository
import javax.inject.Inject

// Cobro idempotente de los reportes comunitarios confirmados (HU10 parte 4), ejecutado al
// abrir "Mis EcoPuntos" y "Recompensas": por cada reporte propio con isApproved = true que
// todavía no tenga su movimiento REPORT_APPROVED, crea uno con id = id del reporte, así
// firestore.rules impide que el mismo reporte pague dos veces. Sin sesión o sin conexión no
// crea nada (lo intenta la próxima vez); si un movimiento falla al escribirse, sigue con
// los demás.
class ClaimReportPointsUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val communityReportRepository: CommunityReportRepository,
    private val ecoPointsRepository: EcoPointsRepository,
    private val connectivityObserver: ConnectivityObserver
) {
    // Devuelve cuántos EcoPuntos nuevos se cobraron (0 si no había nada pendiente de cobro,
    // sin sesión o sin conexión).
    suspend operator fun invoke(): Int {
        val uid = authRepository.currentUser.first()?.uid ?: return 0
        if (!connectivityObserver.isOnline.first()) return 0

        val approvedReportIds = communityReportRepository.getUserReports(uid).first()
            .filter { it.isApproved }
            .map { it.id }
        if (approvedReportIds.isEmpty()) return 0

        val alreadyClaimedReportIds = ecoPointsRepository.observeTransactions(uid).first()
            .filter { it.type == PointTransactionType.REPORT_APPROVED }
            .map { it.sourceId }
            .toSet()

        val pendingReportIds = approvedReportIds.filterNot { it in alreadyClaimedReportIds }
        if (pendingReportIds.isEmpty()) return 0

        var claimedPoints = 0
        for (reportId in pendingReportIds) {
            ecoPointsRepository
                .recordReportApproved(uid, reportId, PointTransaction.REPORT_APPROVED_POINTS)
                .onSuccess { claimedPoints += PointTransaction.REPORT_APPROVED_POINTS }
        }
        return claimedPoints
    }
}

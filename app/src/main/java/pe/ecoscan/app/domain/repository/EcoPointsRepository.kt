package pe.ecoscan.app.domain.repository

import kotlinx.coroutines.flow.Flow
import pe.ecoscan.app.domain.model.EcoPointsSummary
import pe.ecoscan.app.domain.model.PointTransaction
import pe.ecoscan.app.domain.model.RedemptionOutcome
import pe.ecoscan.app.domain.model.Reward

// Contrato que implementa la capa data, combinando el historial de escaneos (Room) con el
// libro de transacciones (Firestore).
interface EcoPointsRepository {
    fun observeSummary(uid: String): Flow<EcoPointsSummary>

    // Movimientos del libro del usuario (reportes confirmados y canjes).
    fun observeTransactions(uid: String): Flow<List<PointTransaction>>

    // Canjea una recompensa dentro de una transacción de Firestore: falla de inmediato si
    // no hay conexión y nunca deja un canje a medias.
    suspend fun redeem(uid: String, reward: Reward, redemptionCode: String): Result<RedemptionOutcome>

    // Registra el cobro de un reporte comunitario confirmado (HU10 parte 4): el id del
    // movimiento es el id del reporte, así que un mismo reporte nunca paga dos veces (ver
    // ClaimReportPointsUseCase y la regla de creación de REPORT_APPROVED en firestore.rules).
    suspend fun recordReportApproved(uid: String, reportId: String, points: Int): Result<Unit>
}

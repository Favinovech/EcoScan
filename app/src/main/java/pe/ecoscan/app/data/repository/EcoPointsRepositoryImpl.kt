package pe.ecoscan.app.data.repository

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import pe.ecoscan.app.core.common.DispatcherProvider
import pe.ecoscan.app.data.local.dao.WasteRecordDao
import pe.ecoscan.app.data.remote.dto.PointTransactionDto
import pe.ecoscan.app.domain.model.EcoPointsSummary
import pe.ecoscan.app.domain.model.PointTransaction
import pe.ecoscan.app.domain.model.PointTransactionType
import pe.ecoscan.app.domain.model.RedemptionOutcome
import pe.ecoscan.app.domain.model.Reward
import pe.ecoscan.app.domain.repository.EcoPointsRepository
import javax.inject.Inject

// Combina los escaneos del usuario (Room, siempre disponibles sin conexión) con su libro
// de transacciones en Firestore (reportes confirmados y canjes; las partes 3 y 4 escriben
// ahí). Si las reglas de Firestore no permiten leer el libro, se trata como vacío: no
// rompe el saldo, solo queda registrado en Logcat.
class EcoPointsRepositoryImpl @Inject constructor(
    private val wasteRecordDao: WasteRecordDao,
    private val firestore: FirebaseFirestore,
    private val dispatchers: DispatcherProvider
) : EcoPointsRepository {

    override fun observeSummary(uid: String): Flow<EcoPointsSummary> {
        val scanPoints = wasteRecordDao.observeByUser(uid).map { records -> records.sumOf { it.points } }
        return combine(scanPoints, observeTransactions(uid)) { scan, txs -> EcoPointsSummary.from(scan, txs) }
    }

    override fun observeTransactions(uid: String): Flow<List<PointTransaction>> =
        transactionsCollection(uid)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { it.toObject(PointTransactionDto::class.java)?.toDomain() }
            }
            .catch { error ->
                Log.w(TAG, "No se pudo leer el libro de EcoPuntos de $uid, se asume vacío", error)
                emit(emptyList())
            }

    // Transacción de Firestore: vuelve a leer la recompensa para comprobar que siga activa
    // y con el mismo costo que vio el usuario, y solo entonces crea el movimiento REDEMPTION.
    // Si no hay conexión, runTransaction falla de inmediato (no encola el escrito), así que
    // nunca queda un canje a medias.
    override suspend fun redeem(uid: String, reward: Reward, redemptionCode: String): Result<RedemptionOutcome> =
        withContext(dispatchers.io) {
            runCatching {
                val rewardRef = firestore.collection(REWARDS_COLLECTION).document(reward.id)
                val transactionRef = transactionsCollection(uid).document()

                firestore.runTransaction { transaction ->
                    val rewardSnapshot = transaction.get(rewardRef)
                    val isActive = rewardSnapshot.getBoolean("active") ?: false
                    val cost = rewardSnapshot.getLong("cost")?.toInt()

                    if (!isActive || cost == null || cost != reward.cost) {
                        return@runTransaction RedemptionOutcome.RewardUnavailable
                    }

                    val dto = PointTransactionDto.forRedemption(
                        rewardId = reward.id,
                        points = -cost,
                        redemptionCode = redemptionCode
                    )
                    transaction.set(transactionRef, dto)

                    RedemptionOutcome.Success(
                        PointTransaction(
                            id = transactionRef.id,
                            type = PointTransactionType.REDEMPTION,
                            points = -cost,
                            sourceId = reward.id,
                            recordedAt = System.currentTimeMillis(),
                            redemptionCode = redemptionCode
                        )
                    )
                }.await()
            }
        }

    // El id del documento es el id del reporte (lo elige ClaimReportPointsUseCase), así que
    // si ya existe, firestore.rules rechaza este set() como "update" (allow update: if false):
    // un reporte nunca puede pagar dos veces.
    override suspend fun recordReportApproved(uid: String, reportId: String, points: Int): Result<Unit> =
        withContext(dispatchers.io) {
            runCatching {
                val dto = PointTransactionDto.forReportApproved(reportId = reportId, points = points)
                transactionsCollection(uid).document(reportId).set(dto).await()
                Unit
            }
        }

    private fun transactionsCollection(uid: String) =
        firestore.collection(USERS_COLLECTION).document(uid).collection(TRANSACTIONS_COLLECTION)

    companion object {
        private const val TAG = "EcoPointsRepository"
        private const val USERS_COLLECTION = "users"
        private const val TRANSACTIONS_COLLECTION = "point_transactions"
        private const val REWARDS_COLLECTION = "rewards"
    }
}

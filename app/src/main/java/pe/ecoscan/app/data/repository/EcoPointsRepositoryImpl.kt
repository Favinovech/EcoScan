package pe.ecoscan.app.data.repository

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import pe.ecoscan.app.data.local.dao.WasteRecordDao
import pe.ecoscan.app.data.remote.dto.PointTransactionDto
import pe.ecoscan.app.domain.model.EcoPointsSummary
import pe.ecoscan.app.domain.model.PointTransaction
import pe.ecoscan.app.domain.repository.EcoPointsRepository
import javax.inject.Inject

// Combina los escaneos del usuario (Room, siempre disponibles sin conexión) con su libro
// de transacciones en Firestore (reportes confirmados y canjes; las partes 3 y 4 escriben
// ahí). Si las reglas de Firestore no permiten leer el libro, se trata como vacío: no
// rompe el saldo, solo queda registrado en Logcat.
class EcoPointsRepositoryImpl @Inject constructor(
    private val wasteRecordDao: WasteRecordDao,
    private val firestore: FirebaseFirestore
) : EcoPointsRepository {

    override fun observeSummary(uid: String): Flow<EcoPointsSummary> {
        val scanPoints = wasteRecordDao.observeByUser(uid).map { records -> records.sumOf { it.points } }
        val transactions = observeTransactions(uid)
        return combine(scanPoints, transactions) { scan, txs -> EcoPointsSummary.from(scan, txs) }
    }

    private fun observeTransactions(uid: String): Flow<List<PointTransaction>> =
        firestore.collection(USERS_COLLECTION).document(uid).collection(TRANSACTIONS_COLLECTION)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { it.toObject(PointTransactionDto::class.java)?.toDomain() }
            }
            .catch { error ->
                Log.w(TAG, "No se pudo leer el libro de EcoPuntos de $uid, se asume vacío", error)
                emit(emptyList())
            }

    companion object {
        private const val TAG = "EcoPointsRepository"
        private const val USERS_COLLECTION = "users"
        private const val TRANSACTIONS_COLLECTION = "point_transactions"
    }
}

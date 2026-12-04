package pe.ecoscan.app.domain.repository

import kotlinx.coroutines.flow.Flow
import pe.ecoscan.app.domain.model.EcoPointsSummary

// Contrato que implementa la capa data, combinando el historial de escaneos (Room) con el
// libro de transacciones (Firestore).
interface EcoPointsRepository {
    fun observeSummary(uid: String): Flow<EcoPointsSummary>
}

package pe.ecoscan.app.data.repository

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import pe.ecoscan.app.data.remote.dto.RewardDto
import pe.ecoscan.app.domain.model.Reward
import pe.ecoscan.app.domain.repository.RewardRepository
import javax.inject.Inject

// Catálogo de recompensas (rewards/{rewardId}), de solo lectura, ordenado por costo
// ascendente. Firestore cachea esta colección en disco por defecto, así que el catálogo
// sigue disponible sin conexión. Si la lectura falla, se trata como catálogo vacío, igual
// que el libro de EcoPuntos.
class RewardRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : RewardRepository {

    override fun observeCatalog(): Flow<List<Reward>> =
        firestore.collection(REWARDS_COLLECTION)
            .orderBy("cost", Query.Direction.ASCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { it.toObject(RewardDto::class.java)?.toDomain() }
            }
            .catch { error ->
                Log.w(TAG, "No se pudo leer el catálogo de recompensas, se asume vacío", error)
                emit(emptyList())
            }

    companion object {
        private const val TAG = "RewardRepository"
        private const val REWARDS_COLLECTION = "rewards"
    }
}

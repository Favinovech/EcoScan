package pe.ecoscan.app.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import pe.ecoscan.app.core.common.DispatcherProvider
import pe.ecoscan.app.data.local.dao.WasteRecordDao
import pe.ecoscan.app.data.local.entity.WasteRecordEntity
import pe.ecoscan.app.data.mapper.toDomain
import pe.ecoscan.app.data.mapper.toEntity
import pe.ecoscan.app.data.sync.SyncScheduler
import pe.ecoscan.app.domain.model.WasteRecord
import pe.ecoscan.app.domain.repository.AuthRepository
import pe.ecoscan.app.domain.repository.WasteRecordRepository
import java.util.UUID
import javax.inject.Inject

// Offline-first (HU06): la pantalla siempre lee y escribe en Room. La subida a Firestore la
// hace WasteRecordSyncCoordinator mientras la app está abierta; syncScheduler.enqueuePendingSync()
// (HU09) encola además un SyncWorker para el caso en que se cierre antes de lograrlo.
class WasteRecordRepositoryImpl @Inject constructor(
    private val dao: WasteRecordDao,
    private val authRepository: AuthRepository,
    private val dispatcherProvider: DispatcherProvider,
    private val syncScheduler: SyncScheduler
) : WasteRecordRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun getWasteRecords(): Flow<List<WasteRecord>> =
        authRepository.currentUser
            .map { user -> user?.uid }
            .distinctUntilChanged()
            .flatMapLatest { uid ->
                if (uid == null) {
                    flowOf(emptyList<WasteRecordEntity>())
                } else {
                    flow {
                        // Los registros anteriores a HU06 no tienen dueño: los adopta este usuario.
                        dao.claimLegacyRecords(uid)
                        emitAll(dao.observeByUser(uid))
                    }
                }
            }
            .map { entities -> entities.map { it.toDomain() } }

    // Lo usa RegisterScanUseCase (HU10). Sin sesión iniciada falla y no se guarda nada.
    override suspend fun insertWasteRecord(record: WasteRecord): Result<String> =
        withContext(dispatcherProvider.io) {
            val uid = authRepository.currentUser.first()?.uid
                ?: return@withContext Result.failure(IllegalStateException("Sin sesión iniciada"))
            val syncId = UUID.randomUUID().toString()
            val entity = record.toEntity().copy(
                userId = uid,
                syncId = syncId,
                isSynced = false,
                updatedAt = System.currentTimeMillis()
            )
            dao.insert(entity)
            syncScheduler.enqueuePendingSync()
            Result.success(syncId)
        }

    override suspend fun updateWasteRecord(record: WasteRecord): Result<Unit> =
        withContext(dispatcherProvider.io) {
            val id = record.id.toLongOrNull()
                ?: return@withContext Result.failure(IllegalArgumentException("Registro inválido"))
            try {
                val rows = dao.updateEditable(
                    id = id,
                    category = record.category,
                    weightKg = record.weightKg,
                    points = record.points,
                    updatedAt = System.currentTimeMillis()
                )
                if (rows > 0) {
                    syncScheduler.enqueuePendingSync()
                    Result.success(Unit)
                } else {
                    Result.failure(IllegalStateException("El registro ya no existe"))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    override suspend fun deleteWasteRecord(id: String): Result<Unit> =
        withContext(dispatcherProvider.io) {
            val localId = id.toLongOrNull()
                ?: return@withContext Result.failure(IllegalArgumentException("Registro inválido"))
            try {
                // No se borra la fila: se marca para propagar la eliminación a Firestore.
                dao.markDeleted(localId, System.currentTimeMillis())
                syncScheduler.enqueuePendingSync()
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun deleteById(id: String) = withContext(dispatcherProvider.io) {
        id.toLongOrNull()?.let { dao.deleteById(it) }
    }

    suspend fun deleteAll() = withContext(dispatcherProvider.io) {
        dao.deleteAll()
    }
}
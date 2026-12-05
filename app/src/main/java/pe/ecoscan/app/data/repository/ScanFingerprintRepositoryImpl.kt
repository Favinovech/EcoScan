package pe.ecoscan.app.data.repository

import kotlinx.coroutines.withContext
import pe.ecoscan.app.core.common.DispatcherProvider
import pe.ecoscan.app.data.local.dao.ScanFingerprintDao
import pe.ecoscan.app.data.mapper.toDomain
import pe.ecoscan.app.data.mapper.toEntity
import pe.ecoscan.app.domain.model.ScanFingerprint
import pe.ecoscan.app.domain.repository.ScanFingerprintRepository
import javax.inject.Inject

class ScanFingerprintRepositoryImpl @Inject constructor(
    private val dao: ScanFingerprintDao,
    private val dispatcherProvider: DispatcherProvider
) : ScanFingerprintRepository {

    override suspend fun getRecentFingerprints(uid: String, sinceMillis: Long): List<ScanFingerprint> =
        withContext(dispatcherProvider.io) {
            dao.getRecentByUser(uid, sinceMillis).map { it.toDomain() }
        }

    override suspend fun saveFingerprint(fingerprint: ScanFingerprint) {
        withContext(dispatcherProvider.io) {
            dao.insert(fingerprint.toEntity())
        }
    }
}

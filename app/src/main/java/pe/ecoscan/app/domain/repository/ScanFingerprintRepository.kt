package pe.ecoscan.app.domain.repository

import pe.ecoscan.app.domain.model.ScanFingerprint

// Contrato que implementa la capa data. El dominio no sabe que las huellas viven en Room.
interface ScanFingerprintRepository {
    suspend fun getRecentFingerprints(uid: String, sinceMillis: Long): List<ScanFingerprint>
    suspend fun saveFingerprint(fingerprint: ScanFingerprint)
}

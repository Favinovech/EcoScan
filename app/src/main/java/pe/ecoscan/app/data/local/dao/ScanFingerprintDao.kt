package pe.ecoscan.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import pe.ecoscan.app.data.local.entity.ScanFingerprintEntity

@Dao
interface ScanFingerprintDao {

    @Insert
    suspend fun insert(fingerprint: ScanFingerprintEntity): Long

    // Huellas recientes del usuario, con el estado del registro que cada una generó: si
    // waste_records ya no tiene esa fila (se eliminó y la eliminación ya se sincronizó) o
    // la tiene marcada isDeleted, isRecordDeleted llega en 1.
    @Query(
        "SELECT f.uid AS uid, f.hash AS hash, f.recordedAt AS recordedAt, f.syncId AS syncId, " +
            "CASE WHEN w.syncId IS NULL OR w.isDeleted = 1 THEN 1 ELSE 0 END AS isRecordDeleted " +
            "FROM scan_fingerprints f LEFT JOIN waste_records w ON w.syncId = f.syncId " +
            "WHERE f.uid = :uid AND f.recordedAt >= :sinceMillis"
    )
    suspend fun getRecentByUser(uid: String, sinceMillis: Long): List<ScanFingerprintWithRecordStatus>
}

// Proyección de getRecentByUser: no es un @Entity, solo el resultado de la consulta con join.
data class ScanFingerprintWithRecordStatus(
    val uid: String,
    val hash: Long,
    val recordedAt: Long,
    val syncId: String,
    val isRecordDeleted: Boolean
)

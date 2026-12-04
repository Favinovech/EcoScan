package pe.ecoscan.app.data.mapper

import pe.ecoscan.app.data.local.dao.ScanFingerprintWithRecordStatus
import pe.ecoscan.app.data.local.entity.ScanFingerprintEntity
import pe.ecoscan.app.domain.model.ScanFingerprint

fun ScanFingerprintWithRecordStatus.toDomain(): ScanFingerprint = ScanFingerprint(
    uid = uid,
    hash = hash,
    recordedAt = recordedAt,
    recordSyncId = syncId,
    isRecordDeleted = isRecordDeleted
)

fun ScanFingerprint.toEntity(): ScanFingerprintEntity = ScanFingerprintEntity(
    uid = uid,
    hash = hash,
    recordedAt = recordedAt,
    syncId = recordSyncId
)

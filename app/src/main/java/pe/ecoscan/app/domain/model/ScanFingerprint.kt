package pe.ecoscan.app.domain.model

// Huella perceptual (dHash) de una foto de escaneo, usada para detectar duplicados.
// recordSyncId enlaza la huella con el registro que generó: si ese registro se elimina
// del historial, isRecordDeleted permite que la regla de duplicado deje de bloquear la foto.
data class ScanFingerprint(
    val uid: String,
    val hash: Long,
    val recordedAt: Long,
    val recordSyncId: String,
    val isRecordDeleted: Boolean = false
)

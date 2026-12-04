package pe.ecoscan.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

// Huella perceptual (dHash) de cada foto guardada en el historial, para detectar
// escaneos duplicados (HU10 parte 1). syncId enlaza la huella con el registro de
// waste_records que generó: si ese registro se elimina, la huella deja de bloquear la foto.
@Entity(
    tableName = "scan_fingerprints",
    indices = [Index(value = ["uid"]), Index(value = ["syncId"])]
)
data class ScanFingerprintEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val uid: String,
    val hash: Long,
    val recordedAt: Long,
    val syncId: String
)

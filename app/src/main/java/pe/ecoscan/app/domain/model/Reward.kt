package pe.ecoscan.app.domain.model

// Documento de rewards/{rewardId} en Firestore. Solo lectura: los documentos los crea el
// administrador desde la consola de Firebase (ver RewardRepository).
data class Reward(
    val id: String,
    val title: String,
    val description: String,
    val cost: Int,
    val active: Boolean
)

package pe.ecoscan.app.domain.model

// Resultado de la transacción de Firestore al canjear: éxito con la transacción creada, o
// que la recompensa dejó de estar disponible (ya no está activa o cambió de costo) justo
// cuando se iba a canjear, detectado al leerla de nuevo dentro de la transacción.
sealed interface RedemptionOutcome {
    data class Success(val transaction: PointTransaction) : RedemptionOutcome
    data object RewardUnavailable : RedemptionOutcome
}

package pe.ecoscan.app.data.remote.dto

import com.google.firebase.firestore.DocumentId
import pe.ecoscan.app.domain.model.Reward

// Documento de rewards/{rewardId}. Solo lectura: lo crea el administrador desde la consola
// de Firebase (ver RewardRepositoryImpl); active por defecto en true para no excluir
// documentos antiguos que todavía no tuvieran ese campo.
data class RewardDto(
    @DocumentId
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val cost: Int = 0,
    val active: Boolean = true
) {
    fun toDomain(): Reward = Reward(
        id = id,
        title = title,
        description = description,
        cost = cost,
        active = active
    )
}

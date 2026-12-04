package pe.ecoscan.app.data.remote.dto

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp
import pe.ecoscan.app.domain.model.PointTransaction
import pe.ecoscan.app.domain.model.PointTransactionType
import java.util.Date

// Documento en users/{uid}/point_transactions. Las partes 3 y 4 son las que escriben aquí
// (canjes y reportes confirmados); esta parte solo lee el libro, que empieza vacío.
data class PointTransactionDto(
    @DocumentId
    val id: String = "",
    val type: String = PointTransactionType.REPORT_APPROVED.name,
    val points: Int = 0,
    val sourceId: String = "",
    val redemptionCode: String? = null,
    @ServerTimestamp
    val recordedAt: Date? = null
) {
    fun toDomain(): PointTransaction? {
        val parsedType = runCatching { PointTransactionType.valueOf(type) }.getOrNull() ?: return null
        return PointTransaction(
            id = id,
            type = parsedType,
            points = points,
            sourceId = sourceId,
            recordedAt = recordedAt?.time ?: 0L,
            redemptionCode = redemptionCode
        )
    }

    companion object {
        // Documento a escribir en un canje: sin id (lo asigna Firestore) y sin recordedAt
        // (queda null para que @ServerTimestamp lo reemplace por la fecha del servidor).
        fun forRedemption(rewardId: String, points: Int, redemptionCode: String): PointTransactionDto =
            PointTransactionDto(
                type = PointTransactionType.REDEMPTION.name,
                points = points,
                sourceId = rewardId,
                redemptionCode = redemptionCode
            )
    }
}

package pe.ecoscan.app.domain.model

// Movimiento del libro de EcoPuntos que no viene del historial de escaneos: reportes
// comunitarios confirmados (puntos positivos) y canjes de recompensas (puntos negativos).
// Se lee desde users/{uid}/point_transactions en Firestore; las partes 3 y 4 escriben ahí.
enum class PointTransactionType {
    REPORT_APPROVED,
    REDEMPTION
}

data class PointTransaction(
    val id: String,
    val type: PointTransactionType,
    val points: Int,
    val sourceId: String,
    val recordedAt: Long,
    val redemptionCode: String? = null
) {
    companion object {
        // Único lugar del dominio donde vive este número: cuánto paga un reporte comunitario
        // confirmado (HU10 parte 4). firestore.rules valida el mismo valor por separado.
        const val REPORT_APPROVED_POINTS = 50
    }
}

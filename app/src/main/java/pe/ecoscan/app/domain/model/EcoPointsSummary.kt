package pe.ecoscan.app.domain.model

// Saldo de EcoPuntos de un usuario: escaneos más reportes confirmados, menos lo canjeado.
// El nivel (parte 2) se calculará con scanPoints + reportPoints, sin restar
// redeemedPoints, para que canjear nunca haga bajar de nivel.
data class EcoPointsSummary(
    val scanPoints: Int,
    val reportPoints: Int,
    val redeemedPoints: Int
) {
    val balance: Int get() = scanPoints + reportPoints - redeemedPoints

    companion object {
        // Función pura: arma el resumen a partir de los puntos de escaneo (Room) y el
        // libro de transacciones (Firestore, parte 1 siempre vacío). Las partes 3 y 4
        // escriben REDEMPTION y REPORT_APPROVED con puntos negativos y positivos.
        fun from(scanPoints: Int, transactions: List<PointTransaction>): EcoPointsSummary = EcoPointsSummary(
            scanPoints = scanPoints,
            reportPoints = transactions
                .filter { it.type == PointTransactionType.REPORT_APPROVED }
                .sumOf { it.points },
            redeemedPoints = transactions
                .filter { it.type == PointTransactionType.REDEMPTION }
                .sumOf { -it.points }
        )
    }
}

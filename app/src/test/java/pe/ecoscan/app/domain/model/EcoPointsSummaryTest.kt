package pe.ecoscan.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class EcoPointsSummaryTest {

    @Test
    fun `el saldo es escaneos mas reportes menos canjes`() {
        val transactions = listOf(
            PointTransaction("t1", PointTransactionType.REPORT_APPROVED, points = 40, sourceId = "r1", recordedAt = 1L),
            PointTransaction("t2", PointTransactionType.REDEMPTION, points = -15, sourceId = "rw1", recordedAt = 2L)
        )

        val summary = EcoPointsSummary.from(scanPoints = 100, transactions = transactions)

        assertEquals(100, summary.scanPoints)
        assertEquals(40, summary.reportPoints)
        assertEquals(15, summary.redeemedPoints)
        assertEquals(125, summary.balance)
    }

    @Test
    fun `sin transacciones el saldo es solo lo escaneado`() {
        val summary = EcoPointsSummary.from(scanPoints = 50, transactions = emptyList())

        assertEquals(0, summary.reportPoints)
        assertEquals(0, summary.redeemedPoints)
        assertEquals(50, summary.balance)
    }
}

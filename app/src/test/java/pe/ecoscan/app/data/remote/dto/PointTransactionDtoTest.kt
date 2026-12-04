package pe.ecoscan.app.data.remote.dto

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pe.ecoscan.app.domain.model.PointTransactionType
import java.util.Date

class PointTransactionDtoTest {

    @Test
    fun `toDomain convierte todos los campos`() {
        val recordedAt = Date(1_700_000_000_000L)
        val dto = PointTransactionDto(
            id = "t1",
            type = PointTransactionType.REDEMPTION.name,
            points = -150,
            sourceId = "r1",
            redemptionCode = "ECO-AB3C-7HKT",
            recordedAt = recordedAt
        )

        val transaction = dto.toDomain()

        assertEquals("t1", transaction?.id)
        assertEquals(PointTransactionType.REDEMPTION, transaction?.type)
        assertEquals(-150, transaction?.points)
        assertEquals("r1", transaction?.sourceId)
        assertEquals("ECO-AB3C-7HKT", transaction?.redemptionCode)
        assertEquals(recordedAt.time, transaction?.recordedAt)
    }

    @Test
    fun `toDomain con type invalido devuelve null`() {
        val dto = PointTransactionDto(type = "ALGO_INVALIDO")

        assertNull(dto.toDomain())
    }

    @Test
    fun `forRedemption arma el documento sin id ni fecha, lista para que el servidor la ponga`() {
        val dto = PointTransactionDto.forRedemption(rewardId = "r1", points = -150, redemptionCode = "ECO-AB3C-7HKT")

        assertEquals("", dto.id)
        assertEquals(PointTransactionType.REDEMPTION.name, dto.type)
        assertEquals(-150, dto.points)
        assertEquals("r1", dto.sourceId)
        assertEquals("ECO-AB3C-7HKT", dto.redemptionCode)
        assertNull(dto.recordedAt)
    }

    @Test
    fun `forReportApproved arma el documento sin id, fecha ni codigo de canje`() {
        val dto = PointTransactionDto.forReportApproved(reportId = "r1", points = 50)

        assertEquals("", dto.id)
        assertEquals(PointTransactionType.REPORT_APPROVED.name, dto.type)
        assertEquals(50, dto.points)
        assertEquals("r1", dto.sourceId)
        assertNull(dto.redemptionCode)
        assertNull(dto.recordedAt)
    }
}

package pe.ecoscan.app.data.remote.dto

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.ecoscan.app.domain.model.CommunityReport
import pe.ecoscan.app.domain.model.ReportType
import java.util.Date

class CommunityReportDtoTest {

    @Test
    fun `toDomain convierte todos los campos`() {
        val createdAt = Date(1_700_000_000_000L)
        val dto = CommunityReportDto(
            id = "r1",
            userId = "u1",
            title = "Punto nuevo",
            description = "Descripcion",
            category = "Plástico",
            latitude = -12.1,
            longitude = -77.0,
            imageUrl = "https://ejemplo.com/foto.jpg",
            reportType = ReportType.INACTIVE_POINT.name,
            confirmVotes = 2,
            rejectVotes = 1,
            isApproved = false,
            votedUserIds = listOf("u2", "u3"),
            createdAt = createdAt
        )

        val domain = dto.toDomain()

        assertEquals("r1", domain.id)
        assertEquals("u1", domain.userId)
        assertEquals("Punto nuevo", domain.title)
        assertEquals("Descripcion", domain.description)
        assertEquals("Plástico", domain.category)
        assertEquals(-12.1, domain.latitude, 0.0)
        assertEquals(-77.0, domain.longitude, 0.0)
        assertEquals("https://ejemplo.com/foto.jpg", domain.imageUrl)
        assertEquals(ReportType.INACTIVE_POINT, domain.reportType)
        assertEquals(2, domain.confirmVotes)
        assertEquals(1, domain.rejectVotes)
        assertEquals(false, domain.isApproved)
        assertEquals(createdAt.time, domain.timestamp)
    }

    @Test
    fun `toDomain usa NEW_POINT si el reportType no es valido`() {
        val dto = CommunityReportDto(reportType = "ALGO_INVALIDO")

        assertEquals(ReportType.NEW_POINT, dto.toDomain().reportType)
    }

    @Test
    fun `toDomain con createdAt nulo usa la hora actual como timestamp`() {
        val before = System.currentTimeMillis()

        val domain = CommunityReportDto(createdAt = null).toDomain()

        val after = System.currentTimeMillis()
        assertTrue(domain.timestamp in before..after)
    }

    @Test
    fun `fromDomain convierte todos los campos e incluye los votantes`() {
        val report = CommunityReport(
            id = "r1",
            userId = "u1",
            title = "Punto nuevo",
            description = "Descripcion",
            category = "Vidrio",
            latitude = -12.1,
            longitude = -77.0,
            imageUrl = "https://ejemplo.com/foto.jpg",
            reportType = ReportType.NEW_POINT,
            confirmVotes = 3,
            rejectVotes = 0,
            isApproved = true
        )

        val dto = CommunityReportDto.fromDomain(report, votedUsers = listOf("u2"))

        assertEquals("r1", dto.id)
        assertEquals("u1", dto.userId)
        assertEquals("Punto nuevo", dto.title)
        assertEquals("Descripcion", dto.description)
        assertEquals("Vidrio", dto.category)
        assertEquals(-12.1, dto.latitude, 0.0)
        assertEquals(-77.0, dto.longitude, 0.0)
        assertEquals("https://ejemplo.com/foto.jpg", dto.imageUrl)
        assertEquals(ReportType.NEW_POINT.name, dto.reportType)
        assertEquals(3, dto.confirmVotes)
        assertEquals(0, dto.rejectVotes)
        assertEquals(true, dto.isApproved)
        assertEquals(listOf("u2"), dto.votedUserIds)
    }

    @Test
    fun `fromDomain sin votantes deja la lista vacia`() {
        val dto = CommunityReportDto.fromDomain(CommunityReport())

        assertTrue(dto.votedUserIds.isEmpty())
    }

    @Test
    fun `ida y vuelta dominio-dto-dominio conserva los datos (sin createdAt)`() {
        val original = CommunityReport(
            id = "r1",
            userId = "u1",
            title = "Punto nuevo",
            description = "Descripcion",
            category = "Metal",
            latitude = -12.1,
            longitude = -77.0,
            reportType = ReportType.INACTIVE_POINT,
            confirmVotes = 1,
            rejectVotes = 2,
            isApproved = false
        )

        val roundTripped = CommunityReportDto.fromDomain(original).toDomain()

        assertEquals(original.copy(timestamp = roundTripped.timestamp), roundTripped)
    }
}

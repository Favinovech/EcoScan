package pe.ecoscan.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

// 2026-01-07 es miércoles, 10:00.
private val AT = ZonedDateTime.of(2026, 1, 7, 10, 0, 0, 0, ZoneId.of("America/Lima"))

private fun point(
    id: String,
    distanceMeters: Int,
    openingHours: String?,
    vararg materials: WasteCategory
) = CollectionPoint(
    id = id,
    name = id,
    location = GeoPoint(0.0, 0.0),
    address = null,
    openingHours = openingHours,
    acceptedMaterials = materials.toSet(),
    distanceMeters = distanceMeters
)

class CollectionPointRankingTest {

    @Test
    fun `sin puntos no hay ranking`() {
        assertNull(rankCollectionPoints(emptyList(), predictedMaterial = null, at = AT))
    }

    @Test
    fun `un punto abierto lejos gana a uno cerrado cerca`() {
        val openFar = point("far", distanceMeters = 5_000, openingHours = "24/7")
        val closedNear = point("near", distanceMeters = 100, openingHours = "Mo-Fr 08:00-09:00")

        val ranking = rankCollectionPoints(listOf(closedNear, openFar), predictedMaterial = null, at = AT)

        assertEquals("far", ranking?.best?.collectionPoint?.id)
    }

    @Test
    fun `con el mismo horario gana el que recibe el material previsto`() {
        val unspecifiedNear = point("unspecified", distanceMeters = 100, openingHours = "24/7")
        val acceptsFar = point("accepts", distanceMeters = 200, openingHours = "24/7", WasteCategory.PLASTIC)

        val ranking = rankCollectionPoints(
            listOf(unspecifiedNear, acceptsFar),
            predictedMaterial = WasteCategory.PLASTIC,
            at = AT
        )

        assertEquals("accepts", ranking?.best?.collectionPoint?.id)
    }

    @Test
    fun `con el mismo horario el que no especifica material gana al que no lo recibe`() {
        val unspecified = point("unspecified", distanceMeters = 200, openingHours = "24/7")
        val doesNotAccept = point("rejects", distanceMeters = 100, openingHours = "24/7", WasteCategory.GLASS)

        val ranking = rankCollectionPoints(
            listOf(doesNotAccept, unspecified),
            predictedMaterial = WasteCategory.PLASTIC,
            at = AT
        )

        assertEquals("unspecified", ranking?.best?.collectionPoint?.id)
    }

    @Test
    fun `con todo igual gana el mas cercano`() {
        val near = point("near", distanceMeters = 100, openingHours = "24/7", WasteCategory.PLASTIC)
        val far = point("far", distanceMeters = 300, openingHours = "24/7", WasteCategory.PLASTIC)

        val ranking = rankCollectionPoints(listOf(far, near), predictedMaterial = WasteCategory.PLASTIC, at = AT)

        assertEquals("near", ranking?.best?.collectionPoint?.id)
    }

    @Test
    fun `el horario desconocido queda entre abre mas tarde hoy y cerrado por hoy`() {
        val opensLater = point("opens_later", distanceMeters = 100, openingHours = "Mo-Fr 11:00-12:00")
        val unknown = point("unknown", distanceMeters = 100, openingHours = "sunrise-sunset")
        val closed = point("closed", distanceMeters = 100, openingHours = "Mo-Fr 08:00-09:00")

        val ranking = rankCollectionPoints(listOf(closed, unknown, opensLater), predictedMaterial = null, at = AT)

        assertEquals("opens_later", ranking?.best?.collectionPoint?.id)
        assertEquals(listOf("unknown", "closed"), ranking?.alternatives?.map { it.collectionPoint.id })
    }

    @Test
    fun `devuelve como maximo 2 alternativas`() {
        val points = listOf(
            point("a", 100, "24/7"),
            point("b", 200, "24/7"),
            point("c", 300, "24/7"),
            point("d", 400, "24/7")
        )

        val ranking = rankCollectionPoints(points, predictedMaterial = null, at = AT)

        assertEquals("a", ranking?.best?.collectionPoint?.id)
        assertEquals(listOf("b", "c"), ranking?.alternatives?.map { it.collectionPoint.id })
        assertTrue(ranking!!.alternatives.size <= 2)
    }
}

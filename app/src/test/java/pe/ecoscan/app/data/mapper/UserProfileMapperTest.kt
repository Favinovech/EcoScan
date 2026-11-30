package pe.ecoscan.app.data.mapper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.ecoscan.app.data.local.entity.UserProfileEntity
import pe.ecoscan.app.domain.model.UserProfile

class UserProfileMapperTest {

    @Test
    fun `toDomain convierte todos los campos de la entidad`() {
        val entity = UserProfileEntity(
            uid = "u1",
            email = "ana@ecoscan.pe",
            displayName = "Ana",
            district = "Miraflores",
            photoUrl = "https://ejemplo.com/foto.jpg",
            notificationsEnabled = false,
            weeklyGoalKg = 8,
            isSynced = true
        )

        val domain = entity.toDomain()

        assertEquals("u1", domain.uid)
        assertEquals("ana@ecoscan.pe", domain.email)
        assertEquals("Ana", domain.displayName)
        assertEquals("Miraflores", domain.district)
        assertEquals("https://ejemplo.com/foto.jpg", domain.photoUrl)
        assertEquals(false, domain.notificationsEnabled)
        assertEquals(8, domain.weeklyGoalKg)
        assertEquals(true, domain.isSynced)
    }

    @Test
    fun `toDomain conserva photoUrl nulo`() {
        val entity = UserProfileEntity(
            uid = "u1",
            email = "ana@ecoscan.pe",
            displayName = "Ana",
            district = "Miraflores",
            photoUrl = null,
            notificationsEnabled = true,
            weeklyGoalKg = 5
        )

        assertNull(entity.toDomain().photoUrl)
    }

    @Test
    fun `toEntity convierte todos los campos del modelo de dominio`() {
        val profile = UserProfile(
            uid = "u1",
            email = "ana@ecoscan.pe",
            displayName = "Ana",
            district = "Miraflores",
            photoUrl = "https://ejemplo.com/foto.jpg",
            notificationsEnabled = false,
            weeklyGoalKg = 8,
            isSynced = true
        )

        val entity = profile.toEntity()

        assertEquals("u1", entity.uid)
        assertEquals("ana@ecoscan.pe", entity.email)
        assertEquals("Ana", entity.displayName)
        assertEquals("Miraflores", entity.district)
        assertEquals("https://ejemplo.com/foto.jpg", entity.photoUrl)
        assertEquals(false, entity.notificationsEnabled)
        assertEquals(8, entity.weeklyGoalKg)
        assertEquals(true, entity.isSynced)
    }

    @Test
    fun `toEntity conserva photoUrl nulo`() {
        val profile = UserProfile(uid = "u1", email = "ana@ecoscan.pe", photoUrl = null)

        assertNull(profile.toEntity().photoUrl)
    }

    @Test
    fun `ida y vuelta entidad-dominio-entidad no pierde datos`() {
        val original = UserProfileEntity(
            uid = "u1",
            email = "ana@ecoscan.pe",
            displayName = "Ana",
            district = "Miraflores",
            photoUrl = null,
            notificationsEnabled = true,
            weeklyGoalKg = 12,
            isSynced = false
        )

        val roundTripped = original.toDomain().toEntity()

        assertEquals(original, roundTripped)
    }

    @Test
    fun `toFirestoreMap incluye los campos editables y conserva photoUrl nulo`() {
        val profile = UserProfile(
            uid = "u1",
            email = "ana@ecoscan.pe",
            displayName = "Ana",
            district = "Miraflores",
            photoUrl = null,
            notificationsEnabled = true,
            weeklyGoalKg = 8
        )

        val map = profile.toFirestoreMap()

        assertEquals("ana@ecoscan.pe", map["email"])
        assertEquals("Ana", map["displayName"])
        assertEquals("Miraflores", map["district"])
        assertNull(map["photoUrl"])
        assertEquals(true, map["notificationsEnabled"])
        assertEquals(8, map["weeklyGoalKg"])
        assertTrue(map.containsKey("updatedAt"))
    }
}

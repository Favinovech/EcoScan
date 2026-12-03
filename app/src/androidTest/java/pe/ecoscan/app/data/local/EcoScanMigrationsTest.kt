package pe.ecoscan.app.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EcoScanMigrationsTest {

    private val testDbName = "migration-test"

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        EcoScanDatabase::class.java
    )

    @Test
    fun migrate1To2ConservaLosRegistrosExistentes() {
        var db = helper.createDatabase(testDbName, 1)
        db.execSQL(
            "INSERT INTO waste_records (id, category, weightKg, points, recordedAt) " +
                "VALUES (1, 'PLASTIC', 2.5, 25, 1000)"
        )
        db.close()

        db = helper.runMigrationsAndValidate(testDbName, 2, true, MIGRATION_1_2)

        val cursor = db.query("SELECT * FROM waste_records WHERE id = 1")
        assertTrue(cursor.moveToFirst())
        assertEquals("PLASTIC", cursor.getString(cursor.getColumnIndexOrThrow("category")))
        assertEquals(2.5, cursor.getDouble(cursor.getColumnIndexOrThrow("weightKg")), 0.0)
        assertEquals(25, cursor.getInt(cursor.getColumnIndexOrThrow("points")))
        cursor.close()

        val usersCursor = db.query("SELECT COUNT(*) FROM user_profiles")
        assertTrue(usersCursor.moveToFirst())
        assertEquals(0, usersCursor.getInt(0))
        usersCursor.close()
    }

    @Test
    fun migrate2To3ConservaLosDatosExistentes() {
        var db = helper.createDatabase(testDbName, 2)
        db.execSQL(
            "INSERT INTO waste_records (id, category, weightKg, points, recordedAt) " +
                "VALUES (1, 'GLASS', 1.0, 20, 2000)"
        )
        db.execSQL(
            "INSERT INTO user_profiles (uid, email, displayName, district, notificationsEnabled, weeklyGoalKg) " +
                "VALUES ('u1', 'ana@ecoscan.pe', 'Ana', 'Miraflores', 1, 5)"
        )
        db.close()

        db = helper.runMigrationsAndValidate(testDbName, 3, true, MIGRATION_2_3)

        val recordsCursor = db.query("SELECT category FROM waste_records WHERE id = 1")
        assertTrue(recordsCursor.moveToFirst())
        assertEquals("GLASS", recordsCursor.getString(0))
        recordsCursor.close()

        val profileCursor = db.query("SELECT displayName FROM user_profiles WHERE uid = 'u1'")
        assertTrue(profileCursor.moveToFirst())
        assertEquals("Ana", profileCursor.getString(0))
        profileCursor.close()

        val productsCursor = db.query("SELECT COUNT(*) FROM cached_products")
        assertTrue(productsCursor.moveToFirst())
        assertEquals(0, productsCursor.getInt(0))
        productsCursor.close()
    }

    @Test
    fun migrate3To4AgregaColumnasNuevasConValoresPorDefecto() {
        var db = helper.createDatabase(testDbName, 3)
        db.execSQL(
            "INSERT INTO waste_records (id, category, weightKg, points, recordedAt) " +
                "VALUES (1, 'METAL', 3.0, 25, 3000)"
        )
        db.close()

        db = helper.runMigrationsAndValidate(testDbName, 4, true, MIGRATION_3_4)

        val cursor = db.query(
            "SELECT category, userId, syncId, isDeleted, updatedAt FROM waste_records WHERE id = 1"
        )
        assertTrue(cursor.moveToFirst())
        assertEquals("METAL", cursor.getString(0))
        assertEquals("", cursor.getString(1))
        assertTrue(cursor.getString(2).isNotBlank())
        assertEquals(0, cursor.getInt(3))
        assertEquals(3000L, cursor.getLong(4))
        cursor.close()
    }

    @Test
    fun migrate4To5ConservaLosDatosExistentes() {
        var db = helper.createDatabase(testDbName, 4)
        db.execSQL(
            "INSERT INTO waste_records " +
                "(id, category, weightKg, points, recordedAt, userId, syncId, isDeleted, updatedAt) " +
                "VALUES (1, 'PAPER', 1.5, 10, 4000, 'u1', 'sync-1', 0, 4000)"
        )
        db.close()

        db = helper.runMigrationsAndValidate(testDbName, 5, true, MIGRATION_4_5)

        val cursor = db.query("SELECT category, userId FROM waste_records WHERE id = 1")
        assertTrue(cursor.moveToFirst())
        assertEquals("PAPER", cursor.getString(0))
        assertEquals("u1", cursor.getString(1))
        cursor.close()

        val pointsCursor = db.query("SELECT COUNT(*) FROM cached_collection_points")
        assertTrue(pointsCursor.moveToFirst())
        assertEquals(0, pointsCursor.getInt(0))
        pointsCursor.close()
    }

    @Test
    fun migrate6To7ConservaLosDatosYCreaScanFingerprintsVacia() {
        var db = helper.createDatabase(testDbName, 6)
        db.execSQL(
            "INSERT INTO waste_records " +
                "(id, category, weightKg, points, recordedAt, userId, syncId, isDeleted, updatedAt) " +
                "VALUES (1, 'ORGANIC', 1.0, 5, 6000, 'u1', 'sync-1', 0, 6000)"
        )
        db.close()

        db = helper.runMigrationsAndValidate(testDbName, 7, true, MIGRATION_6_7)

        val recordsCursor = db.query("SELECT category FROM waste_records WHERE id = 1")
        assertTrue(recordsCursor.moveToFirst())
        assertEquals("ORGANIC", recordsCursor.getString(0))
        recordsCursor.close()

        val fingerprintsCursor = db.query("SELECT COUNT(*) FROM scan_fingerprints")
        assertTrue(fingerprintsCursor.moveToFirst())
        assertEquals(0, fingerprintsCursor.getInt(0))
        fingerprintsCursor.close()
    }
}

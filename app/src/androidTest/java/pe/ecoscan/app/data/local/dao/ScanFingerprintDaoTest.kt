package pe.ecoscan.app.data.local.dao

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import pe.ecoscan.app.data.local.EcoScanDatabase
import pe.ecoscan.app.data.local.entity.ScanFingerprintEntity
import pe.ecoscan.app.data.local.entity.WasteRecordEntity
import pe.ecoscan.app.domain.model.WasteCategory

@RunWith(AndroidJUnit4::class)
class ScanFingerprintDaoTest {

    private lateinit var database: EcoScanDatabase
    private lateinit var dao: ScanFingerprintDao
    private lateinit var wasteRecordDao: WasteRecordDao

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, EcoScanDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.scanFingerprintDao()
        wasteRecordDao = database.wasteRecordDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun getRecentByUserSoloDevuelveLasHuellasDelUsuarioDentroDelRango() = runBlocking {
        dao.insert(ScanFingerprintEntity(uid = "uid-1", hash = 1L, recordedAt = 5_000L, syncId = "sync-1"))
        dao.insert(ScanFingerprintEntity(uid = "uid-1", hash = 2L, recordedAt = 500L, syncId = "sync-2"))
        dao.insert(ScanFingerprintEntity(uid = "uid-2", hash = 3L, recordedAt = 5_000L, syncId = "sync-3"))

        val result = dao.getRecentByUser(uid = "uid-1", sinceMillis = 1_000L)

        assertEquals(listOf(1L), result.map { it.hash })
    }

    @Test
    fun getRecentByUserSinHuellasDevuelveListaVacia() = runBlocking {
        val result = dao.getRecentByUser(uid = "uid-1", sinceMillis = 0L)

        assertEquals(emptyList<ScanFingerprintWithRecordStatus>(), result)
    }

    @Test
    fun getRecentByUserMarcaIsRecordDeletedSiElRegistroEstaEliminado() = runBlocking {
        wasteRecordDao.insert(
            WasteRecordEntity(
                category = WasteCategory.PLASTIC, weightKg = 1.0, points = 15,
                recordedAt = 1_000L, userId = "uid-1", syncId = "sync-1", isDeleted = true
            )
        )
        dao.insert(ScanFingerprintEntity(uid = "uid-1", hash = 1L, recordedAt = 1_000L, syncId = "sync-1"))

        val result = dao.getRecentByUser(uid = "uid-1", sinceMillis = 0L)

        assertTrue(result.single().isRecordDeleted)
    }

    @Test
    fun getRecentByUserMarcaIsRecordDeletedSiYaNoHayRegistroConEseSyncId() = runBlocking {
        // La eliminación ya se sincronizó con Firestore: la fila de waste_records ya no existe.
        dao.insert(ScanFingerprintEntity(uid = "uid-1", hash = 1L, recordedAt = 1_000L, syncId = "sync-borrado"))

        val result = dao.getRecentByUser(uid = "uid-1", sinceMillis = 0L)

        assertTrue(result.single().isRecordDeleted)
    }

    @Test
    fun getRecentByUserNoMarcaIsRecordDeletedSiElRegistroSigueVivo() = runBlocking {
        wasteRecordDao.insert(
            WasteRecordEntity(
                category = WasteCategory.PLASTIC, weightKg = 1.0, points = 15,
                recordedAt = 1_000L, userId = "uid-1", syncId = "sync-1", isDeleted = false
            )
        )
        dao.insert(ScanFingerprintEntity(uid = "uid-1", hash = 1L, recordedAt = 1_000L, syncId = "sync-1"))

        val result = dao.getRecentByUser(uid = "uid-1", sinceMillis = 0L)

        assertEquals(false, result.single().isRecordDeleted)
    }
}

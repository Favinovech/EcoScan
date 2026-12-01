package pe.ecoscan.app.data.local.dao

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import pe.ecoscan.app.data.local.EcoScanDatabase
import pe.ecoscan.app.data.local.entity.ChatMessageEntity

@RunWith(AndroidJUnit4::class)
class ChatMessageDaoTest {

    private lateinit var database: EcoScanDatabase
    private lateinit var dao: ChatMessageDao

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, EcoScanDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.chatMessageDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun message(uid: String, text: String, createdAt: Long, role: String = "USER") =
        ChatMessageEntity(userId = uid, role = role, text = text, createdAt = createdAt, source = "AI")

    @Test
    fun observeByUserDevuelveLaConversacionDelMasAntiguoAlMasReciente() = runBlocking {
        dao.insert(message("ana", "tercero", createdAt = 30L))
        dao.insert(message("ana", "primero", createdAt = 10L))
        dao.insert(message("ana", "segundo", createdAt = 20L))

        val result = dao.observeByUser("ana").first()

        assertEquals(listOf("primero", "segundo", "tercero"), result.map { it.text })
    }

    @Test
    fun observeByUserNoMezclaLasConversacionesDeOtrosUsuarios() = runBlocking {
        dao.insert(message("ana", "de ana", createdAt = 10L))
        dao.insert(message("luis", "de luis", createdAt = 20L))

        val result = dao.observeByUser("ana").first()

        assertEquals(listOf("de ana"), result.map { it.text })
    }

    @Test
    fun getRecentDevuelveLosUltimosDelMasNuevoAlMasAntiguo() = runBlocking {
        (1..5).forEach { dao.insert(message("ana", "m$it", createdAt = it * 10L)) }

        val result = dao.getRecent("ana", limit = 3)

        assertEquals(listOf("m5", "m4", "m3"), result.map { it.text })
    }

    @Test
    fun insertDevuelveUnIdNuevoParaCadaMensaje() = runBlocking {
        val first = dao.insert(message("ana", "uno", createdAt = 10L))
        val second = dao.insert(message("ana", "dos", createdAt = 20L))

        assertTrue(second > first)
    }

    @Test
    fun trimToLastConservaSoloLosUltimosMensajesDelUsuario() = runBlocking {
        (1..5).forEach { dao.insert(message("ana", "m$it", createdAt = it * 10L)) }
        dao.insert(message("luis", "de luis", createdAt = 5L))

        dao.trimToLast("ana", keep = 2)

        assertEquals(listOf("m4", "m5"), dao.observeByUser("ana").first().map { it.text })
        // No toca los mensajes de otros usuarios.
        assertEquals(listOf("de luis"), dao.observeByUser("luis").first().map { it.text })
    }

    @Test
    fun deleteByUserBorraSoloLaConversacionDeEseUsuario() = runBlocking {
        dao.insert(message("ana", "de ana", createdAt = 10L))
        dao.insert(message("luis", "de luis", createdAt = 20L))

        dao.deleteByUser("ana")

        assertTrue(dao.observeByUser("ana").first().isEmpty())
        assertEquals(listOf("de luis"), dao.observeByUser("luis").first().map { it.text })
    }
}
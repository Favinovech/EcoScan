package pe.ecoscan.app.data.repository

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.ecoscan.app.core.common.DispatcherProvider
import pe.ecoscan.app.core.network.ConnectivityObserver
import pe.ecoscan.app.data.local.dao.ChatMessageDao
import pe.ecoscan.app.data.local.entity.ChatMessageEntity
import pe.ecoscan.app.domain.chat.LocalEcoBotAnswerer
import pe.ecoscan.app.domain.model.ChatMessage
import pe.ecoscan.app.domain.model.ChatRole
import pe.ecoscan.app.domain.model.EcoBotContext
import pe.ecoscan.app.domain.model.ReplySource
import pe.ecoscan.app.domain.model.User
import pe.ecoscan.app.domain.model.WasteCategory
import pe.ecoscan.app.domain.model.WasteDisposalInfo
import pe.ecoscan.app.domain.repository.AuthRepository
import pe.ecoscan.app.domain.repository.EcoBotAssistant

@OptIn(ExperimentalCoroutinesApi::class)
class ChatRepositoryImplTest {

    private val testDispatcher = StandardTestDispatcher()

    private val fakeDispatcherProvider = object : DispatcherProvider {
        override val main = testDispatcher
        override val io = testDispatcher
        override val default = testDispatcher
    }

    private class FakeConnectivity(var online: Boolean) : ConnectivityObserver {
        override val isOnline: Flow<Boolean> get() = flowOf(online)
    }

    private val dao = mockk<ChatMessageDao>()
    private val authRepository = mockk<AuthRepository>()
    private val assistant = mockk<EcoBotAssistant>()
    private val connectivity = FakeConnectivity(online = true)
    private val context = EcoBotContext()

    private val repository = ChatRepositoryImpl(
        dao = dao,
        authRepository = authRepository,
        assistant = assistant,
        localAnswerer = LocalEcoBotAnswerer(),
        connectivityObserver = connectivity,
        dispatcherProvider = fakeDispatcherProvider
    )

    private val inserted = mutableListOf<ChatMessageEntity>()

    private fun givenSession(uid: String? = "uid-1") {
        every { authRepository.currentUser } returns flowOf(uid?.let { User(it, "ana@ecoscan.pe", true) })
        coEvery { dao.getRecent(any(), any()) } returns emptyList()
        coEvery { dao.insert(any()) } answers {
            inserted += firstArg<ChatMessageEntity>()
            inserted.size.toLong()
        }
        coEvery { dao.trimToLast(any(), any()) } returns Unit
    }

    // ---- Enviar mensajes ----

    @Test
    fun `con internet guarda la pregunta y la respuesta de la IA`() = runTest(testDispatcher) {
        givenSession()
        coEvery { assistant.reply(any(), any(), any()) } returns Result.success("Enjuágala y aplástala.")

        val result = repository.sendMessage("¿Cómo reciclo plástico?", context)

        val bot = result.getOrThrow()
        assertEquals("Enjuágala y aplástala.", bot.text)
        assertEquals(ChatRole.BOT, bot.role)
        assertEquals(ReplySource.AI, bot.source)
        assertEquals(2, inserted.size)
        assertEquals("USER", inserted[0].role)
        assertEquals("¿Cómo reciclo plástico?", inserted[0].text)
        assertEquals("BOT", inserted[1].role)
        assertEquals("uid-1", inserted[1].userId)
    }

    @Test
    fun `la respuesta se guarda despues de la pregunta`() = runTest(testDispatcher) {
        givenSession()
        coEvery { assistant.reply(any(), any(), any()) } returns Result.success("respuesta")

        repository.sendMessage("pregunta", context)

        assertTrue(inserted[1].createdAt > inserted[0].createdAt)
    }

    @Test
    fun `si la IA falla responde con la base local y lo marca`() = runTest(testDispatcher) {
        givenSession()
        coEvery { assistant.reply(any(), any(), any()) } returns Result.failure(IllegalStateException("API apagada"))

        val bot = repository.sendMessage("¿Qué hago con las pilas?", context).getOrThrow()

        assertEquals(ReplySource.LOCAL, bot.source)
        assertTrue(bot.text.contains(WasteDisposalInfo.getInstructions(WasteCategory.HAZARDOUS)))
        assertEquals("LOCAL", inserted[1].source)
    }

    @Test
    fun `sin internet ni consulta a la IA y responde con la base local`() = runTest(testDispatcher) {
        givenSession()
        connectivity.online = false

        val bot = repository.sendMessage("¿Cómo reciclo vidrio?", context).getOrThrow()

        assertEquals(ReplySource.LOCAL, bot.source)
        assertTrue(bot.text.contains(WasteDisposalInfo.getInstructions(WasteCategory.GLASS)))
        coVerify(exactly = 0) { assistant.reply(any(), any(), any()) }
    }

    @Test
    fun `a la IA se le envia el historial anterior de mas antiguo a mas nuevo`() = runTest(testDispatcher) {
        givenSession()
        // Room entrega primero lo más reciente.
        coEvery { dao.getRecent("uid-1", any()) } returns listOf(
            ChatMessageEntity(2, "uid-1", "BOT", "respuesta anterior", 20L, "AI"),
            ChatMessageEntity(1, "uid-1", "USER", "pregunta anterior", 10L, "AI")
        )
        val historySlot = slot<List<ChatMessage>>()
        coEvery { assistant.reply(any(), capture(historySlot), any()) } returns Result.success("ok")

        repository.sendMessage("pregunta nueva", context)

        assertEquals(listOf("pregunta anterior", "respuesta anterior"), historySlot.captured.map { it.text })
    }

    @Test
    fun `a la IA se le envian los datos del usuario`() = runTest(testDispatcher) {
        givenSession()
        val withData = EcoBotContext(district = "Miraflores", totalPoints = 99)
        val contextSlot = slot<EcoBotContext>()
        coEvery { assistant.reply(any(), any(), capture(contextSlot)) } returns Result.success("ok")

        repository.sendMessage("hola", withData)

        assertEquals(withData, contextSlot.captured)
    }

    @Test
    fun `solo se conservan los ultimos 200 mensajes`() = runTest(testDispatcher) {
        givenSession()
        coEvery { assistant.reply(any(), any(), any()) } returns Result.success("ok")

        repository.sendMessage("hola", context)

        coVerify { dao.trimToLast("uid-1", 200) }
    }

    @Test
    fun `sin sesion devuelve error y no guarda nada`() = runTest(testDispatcher) {
        givenSession(uid = null)

        val result = repository.sendMessage("hola", context)

        assertTrue(result.isFailure)
        assertEquals("Inicia sesión para usar EcoBot.", result.exceptionOrNull()?.message)
        coVerify(exactly = 0) { dao.insert(any()) }
    }

    // ---- Conversación ----

    @Test
    fun `observa la conversacion del usuario como modelos de dominio`() = runTest(testDispatcher) {
        givenSession()
        every { dao.observeByUser("uid-1") } returns flowOf(
            listOf(ChatMessageEntity(1, "uid-1", "USER", "hola", 10L, "AI"))
        )

        val messages = repository.observeConversation().first()

        assertEquals(listOf("hola"), messages.map { it.text })
        assertEquals(ChatRole.USER, messages.first().role)
    }

    @Test
    fun `sin sesion la conversacion esta vacia`() = runTest(testDispatcher) {
        givenSession(uid = null)

        assertTrue(repository.observeConversation().first().isEmpty())
    }

    @Test
    fun `borrar la conversacion elimina los mensajes del usuario`() = runTest(testDispatcher) {
        givenSession()
        coEvery { dao.deleteByUser("uid-1") } returns Unit

        val result = repository.clearConversation()

        assertTrue(result.isSuccess)
        coVerify { dao.deleteByUser("uid-1") }
    }

    @Test
    fun `borrar la conversacion sin sesion devuelve error`() = runTest(testDispatcher) {
        givenSession(uid = null)

        assertTrue(repository.clearConversation().isFailure)
        coVerify(exactly = 0) { dao.deleteByUser(any()) }
    }
}
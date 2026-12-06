package pe.ecoscan.app.data.repository

import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import pe.ecoscan.app.core.common.DispatcherProvider
import pe.ecoscan.app.core.network.ConnectivityObserver
import pe.ecoscan.app.data.local.dao.ChatMessageDao
import pe.ecoscan.app.data.local.entity.ChatMessageEntity
import pe.ecoscan.app.data.mapper.toDomain
import pe.ecoscan.app.domain.chat.LocalEcoBotAnswerer
import pe.ecoscan.app.domain.model.ChatMessage
import pe.ecoscan.app.domain.model.ChatRole
import pe.ecoscan.app.domain.model.EcoBotContext
import pe.ecoscan.app.domain.model.ReplySource
import pe.ecoscan.app.domain.repository.AuthRepository
import pe.ecoscan.app.domain.repository.ChatRepository
import pe.ecoscan.app.domain.repository.EcoBotAssistant
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "EcoBotChat"

// Mensajes anteriores que se leen de Room para dárselos a la IA.
private const val HISTORY_LOAD = 10

// Máximo de mensajes que se conservan guardados por usuario.
private const val MAX_STORED_MESSAGES = 200

// La conversación vive en Room (se ve sin conexión). Cada pregunta se guarda, se responde con
// la IA y, si no hay internet o la IA falla, con la base local de respaldo.
@Singleton
class ChatRepositoryImpl @Inject constructor(
    private val dao: ChatMessageDao,
    private val authRepository: AuthRepository,
    private val assistant: EcoBotAssistant,
    private val localAnswerer: LocalEcoBotAnswerer,
    private val connectivityObserver: ConnectivityObserver,
    private val dispatcherProvider: DispatcherProvider
) : ChatRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeConversation(): Flow<List<ChatMessage>> =
        authRepository.currentUser
            .map { user -> user?.uid }
            .distinctUntilChanged()
            .flatMapLatest { uid ->
                if (uid == null) {
                    flowOf(emptyList())
                } else {
                    dao.observeByUser(uid).map { entities -> entities.map { it.toDomain() } }
                }
            }

    override suspend fun sendMessage(text: String, context: EcoBotContext): Result<ChatMessage> =
        withContext(dispatcherProvider.io) {
            val uid = authRepository.currentUser.first()?.uid
                ?: return@withContext Result.failure(IllegalStateException("Inicia sesión para usar EcoBot."))
            try {
                // El historial se lee antes de guardar la pregunta nueva, que se envía aparte.
                val history = dao.getRecent(uid, HISTORY_LOAD).reversed().map { it.toDomain() }

                val askedAt = System.currentTimeMillis()
                dao.insert(newEntity(uid, ChatRole.USER, text, askedAt, ReplySource.AI))

                val (replyText, source) = obtainReply(text, history, context)
                val repliedAt = maxOf(System.currentTimeMillis(), askedAt + 1)
                val botEntity = newEntity(uid, ChatRole.BOT, replyText, repliedAt, source)
                val id = dao.insert(botEntity)
                dao.trimToLast(uid, MAX_STORED_MESSAGES)

                Result.success(botEntity.copy(id = id).toDomain())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    override suspend fun clearConversation(): Result<Unit> = withContext(dispatcherProvider.io) {
        val uid = authRepository.currentUser.first()?.uid
            ?: return@withContext Result.failure(IllegalStateException("Inicia sesión para usar EcoBot."))
        try {
            dao.deleteByUser(uid)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Sin internet ni se intenta con la IA (evita esperar a que se agote el tiempo); con
    // internet se usa la IA y, si falla por cualquier motivo, la base local.
    private suspend fun obtainReply(
        question: String,
        history: List<ChatMessage>,
        context: EcoBotContext
    ): Pair<String, ReplySource> {
        val localReply = { localAnswerer.answer(question, context) to ReplySource.LOCAL }

        if (!connectivityObserver.isOnline.first()) {
            Log.w(TAG, "Sin internet: no se consulta a la IA, se usa la base local.")
            return localReply()
        }

        return assistant.reply(question, history, context).fold(
            onSuccess = { reply -> reply to ReplySource.AI },
            onFailure = { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "La IA no respondió, se usa la base local: ${error.javaClass.simpleName}: ${error.message}")
                localReply()
            }
        )
    }

    private fun newEntity(
        uid: String,
        role: ChatRole,
        text: String,
        createdAt: Long,
        source: ReplySource
    ) = ChatMessageEntity(
        userId = uid,
        role = role.name,
        text = text,
        createdAt = createdAt,
        source = source.name
    )
}
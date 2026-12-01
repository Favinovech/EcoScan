package pe.ecoscan.app.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import pe.ecoscan.app.data.remote.ai.GeminiEcoBotAssistant
import pe.ecoscan.app.data.repository.ChatRepositoryImpl
import pe.ecoscan.app.data.voice.AndroidVoiceInput
import pe.ecoscan.app.data.voice.AndroidVoiceOutput
import pe.ecoscan.app.domain.repository.ChatRepository
import pe.ecoscan.app.domain.repository.EcoBotAssistant
import pe.ecoscan.app.domain.repository.VoiceInput
import pe.ecoscan.app.domain.repository.VoiceOutput
import javax.inject.Singleton

// Conecta cada contrato de EcoBot (HU12) con su implementación.
@Module
@InstallIn(SingletonComponent::class)
abstract class AiModule {

    @Binds
    @Singleton
    abstract fun bindChatRepository(impl: ChatRepositoryImpl): ChatRepository

    @Binds
    @Singleton
    abstract fun bindEcoBotAssistant(impl: GeminiEcoBotAssistant): EcoBotAssistant

    @Binds
    @Singleton
    abstract fun bindVoiceInput(impl: AndroidVoiceInput): VoiceInput

    @Binds
    @Singleton
    abstract fun bindVoiceOutput(impl: AndroidVoiceOutput): VoiceOutput
}
package pe.ecoscan.app.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import pe.ecoscan.app.data.repository.EcoPointsRepositoryImpl
import pe.ecoscan.app.data.repository.RewardRepositoryImpl
import pe.ecoscan.app.data.repository.ScanFingerprintRepositoryImpl
import pe.ecoscan.app.data.scanner.BitmapFingerprintExtractor
import pe.ecoscan.app.domain.repository.EcoPointsRepository
import pe.ecoscan.app.domain.repository.RewardRepository
import pe.ecoscan.app.domain.repository.ScanFingerprintRepository
import pe.ecoscan.app.domain.repository.ScanImageHasher
import javax.inject.Singleton

// Conecta cada contrato de EcoPuntos y anti-duplicados (HU10) con su implementación.
@Module
@InstallIn(SingletonComponent::class)
abstract class EcoPointsModule {

    @Binds
    @Singleton
    abstract fun bindScanImageHasher(impl: BitmapFingerprintExtractor): ScanImageHasher

    @Binds
    @Singleton
    abstract fun bindScanFingerprintRepository(impl: ScanFingerprintRepositoryImpl): ScanFingerprintRepository

    @Binds
    @Singleton
    abstract fun bindEcoPointsRepository(impl: EcoPointsRepositoryImpl): EcoPointsRepository

    @Binds
    @Singleton
    abstract fun bindRewardRepository(impl: RewardRepositoryImpl): RewardRepository
}

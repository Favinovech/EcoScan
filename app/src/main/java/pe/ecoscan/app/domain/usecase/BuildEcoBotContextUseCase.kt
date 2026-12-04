package pe.ecoscan.app.domain.usecase

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import pe.ecoscan.app.core.common.Resource
import pe.ecoscan.app.domain.chat.QuestionText
import pe.ecoscan.app.domain.model.EcoBotContext
import pe.ecoscan.app.domain.repository.AuthRepository
import pe.ecoscan.app.domain.repository.CollectionPointRepository
import pe.ecoscan.app.domain.repository.LocationRepository
import pe.ecoscan.app.domain.repository.ProfileRepository
import pe.ecoscan.app.domain.repository.WasteRecordRepository
import java.util.concurrent.TimeUnit
import javax.inject.Inject

// Reúne los datos del usuario con los que EcoBot personaliza la respuesta (HU12): su
// historial de reciclaje, su perfil, su ubicación y su saldo de EcoPuntos. Todo es
// opcional: si algo no está disponible (sin permiso de ubicación, sin perfil) se omite y
// el chat sigue funcionando.
class BuildEcoBotContextUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val profileRepository: ProfileRepository,
    private val wasteRecordRepository: WasteRecordRepository,
    private val locationRepository: LocationRepository,
    private val collectionPointRepository: CollectionPointRepository,
    private val getEcoPointsSummaryUseCase: GetEcoPointsSummaryUseCase,
    private val getHabitInsightsUseCase: GetHabitInsightsUseCase
) {

    suspend operator fun invoke(
        question: String,
        nowMillis: Long = System.currentTimeMillis()
    ): EcoBotContext {
        val user = authRepository.currentUser.first()
        val profile = user?.let { profileRepository.observeProfile(it.uid).first() }
        val records = wasteRecordRepository.getWasteRecords().first()
        // Meta ajustada de esta semana y material previsto (HU13, parte 4): mismos datos que
        // la pantalla «Recomendaciones», para que EcoBot responda igual a "¿qué me recomiendas?".
        // GetHabitInsightsUseCase exige sesión y nunca emite sin ella, así que solo se llama
        // cuando sí hay usuario.
        val insights = user?.let { getHabitInsightsUseCase(nowMillis).first() }

        val since = nowMillis - TimeUnit.DAYS.toMillis(RECENT_DAYS)
        val recent = records.filter { it.recordedAt >= since }
        val kgByCategory = recent.groupBy { it.category }.mapValues { (_, list) -> list.sumOf { it.weightKg } }

        // La ubicación es un dato opcional: si tarda, se responde sin ella.
        val location = withTimeoutOrNull(LOCATION_TIMEOUT_MS) { locationRepository.getCurrentLocation().getOrNull() }

        // Consultar los puntos de acopio es una llamada a internet: solo se hace cuando la
        // pregunta es sobre dónde llevar los residuos.
        val nearby = if (location != null && QuestionText.asksAboutPlaces(question)) {
            (collectionPointRepository.getNearbyPoints(location, NEARBY_RADIUS_METERS) as? Resource.Success)
                ?.data.orEmpty().take(MAX_NEARBY_POINTS)
        } else {
            emptyList()
        }

        // Saldo real (escaneos + reportes confirmados - canjes): el mismo que ve el usuario
        // en el historial y en «Mis EcoPuntos», no solo la suma de los escaneos.
        val balance = getEcoPointsSummaryUseCase().first().balance

        return EcoBotContext(
            userName = profile?.displayName?.takeIf { it.isNotBlank() },
            district = profile?.district?.takeIf { it.isNotBlank() },
            location = location,
            totalPoints = balance,
            totalRecords = records.size,
            weeklyGoalKg = profile?.weeklyGoalKg,
            adjustedWeeklyGoalKg = insights?.weeklyGoal?.goalKg,
            predictedMaterial = insights?.materialPrediction?.category,
            kgLast30Days = recent.sumOf { it.weightKg },
            kgByCategoryLast30Days = kgByCategory,
            recentRecords = records.sortedByDescending { it.recordedAt }.take(MAX_RECENT_RECORDS),
            nearbyPoints = nearby
        )
    }

    private companion object {
        const val RECENT_DAYS = 30L
        const val LOCATION_TIMEOUT_MS = 4_000L
        const val NEARBY_RADIUS_METERS = 3_000
        const val MAX_NEARBY_POINTS = 3
        const val MAX_RECENT_RECORDS = 5
    }
}
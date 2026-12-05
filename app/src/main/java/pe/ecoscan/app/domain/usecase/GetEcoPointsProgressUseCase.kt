package pe.ecoscan.app.domain.usecase

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import pe.ecoscan.app.domain.model.Badge
import pe.ecoscan.app.domain.model.EcoPointsLevelProgress
import pe.ecoscan.app.domain.model.EcoPointsProgress
import javax.inject.Inject

// Combina el saldo de EcoPuntos (parte 1) con el historial del usuario para calcular el
// nivel y las insignias (parte 2) en un solo Flow. El nivel usa los puntos GANADOS
// (scanPoints + reportPoints), nunca el saldo, para que canjear no haga bajar de nivel.
class GetEcoPointsProgressUseCase @Inject constructor(
    private val getEcoPointsSummaryUseCase: GetEcoPointsSummaryUseCase,
    private val getWasteRecordsUseCase: GetWasteRecordsUseCase
) {
    operator fun invoke(): Flow<EcoPointsProgress> =
        combine(getEcoPointsSummaryUseCase(), getWasteRecordsUseCase()) { summary, records ->
            val earnedPoints = summary.scanPoints + summary.reportPoints
            EcoPointsProgress(
                summary = summary,
                levelProgress = EcoPointsLevelProgress.calculate(earnedPoints),
                badges = Badge.calculateAll(records, summary.reportPoints)
            )
        }
}

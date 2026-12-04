package pe.ecoscan.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters

private val LIMA = ZoneId.of("America/Lima")

// Se ancla a un lunes fijo y se mueve con TemporalAdjusters para no depender de qué día de
// la semana cae una fecha concreta del calendario real.
private fun limaNowOn(dayOfWeek: DayOfWeek, hour: Int = 12): ZonedDateTime =
    ZonedDateTime.of(2026, 1, 5, hour, 0, 0, 0, LIMA).with(TemporalAdjusters.nextOrSame(dayOfWeek))

private fun record(category: WasteCategory, recordedAt: Long, weightKg: Double = 1.0) = WasteRecord(
    id = "r-${category.name}-$recordedAt",
    category = category,
    weightKg = weightKg,
    points = 10,
    recordedAt = recordedAt
)

private val NEUTRAL_MATERIAL_PREDICTION = MaterialPrediction(
    category = null,
    share = null,
    forecastKg = null,
    recordsInWindow = 0
)

private val NEUTRAL_LEVEL_PROGRESS = EcoPointsLevelProgress(
    currentLevel = EcoPointsLevel.SEED,
    nextLevel = EcoPointsLevel.SPROUT,
    progress = 0f,
    pointsToNextLevel = 100
)

private fun neutralEcoPointsProgress(badges: List<Badge> = emptyList()) = EcoPointsProgress(
    summary = EcoPointsSummary(scanPoints = 0, reportPoints = 0, redeemedPoints = 0),
    levelProgress = NEUTRAL_LEVEL_PROGRESS,
    badges = badges
)

// Meta ya alcanzada (currentWeekKg >= goalKg) para que, por defecto, la única acción
// presente sea "meta cumplida" y las pruebas de otras reglas puedan aislar lo que agregan.
private fun neutralWeeklyGoal() = WeeklyGoalInsight(
    goalKg = 5.0,
    profileGoalKg = 5,
    currentWeekKg = 5.0,
    progress = 1f,
    paceKg = null,
    reachesProfileGoal = false
)

private fun calculate(
    weeklyGoal: WeeklyGoalInsight = neutralWeeklyGoal(),
    materialPrediction: MaterialPrediction = NEUTRAL_MATERIAL_PREDICTION,
    ecoPointsProgress: EcoPointsProgress = neutralEcoPointsProgress(),
    currentStreakDays: Int = 0,
    records: List<WasteRecord> = emptyList(),
    collectionPointResult: CollectionPointRecommendationResult? = null,
    now: ZonedDateTime = limaNowOn(DayOfWeek.WEDNESDAY)
): List<RecommendedAction> = calculateRecommendedActions(
    insights = HabitInsights(weeklyGoal = weeklyGoal, materialPrediction = materialPrediction),
    ecoPointsProgress = ecoPointsProgress,
    currentStreakDays = currentStreakDays,
    records = records,
    collectionPointResult = collectionPointResult,
    now = now
)

class RecommendedActionsEngineTest {

    @Test
    fun `sin historial solo escanea tu primer residuo`() {
        val actions = calculateRecommendedActions(
            insights = null,
            ecoPointsProgress = neutralEcoPointsProgress(),
            currentStreakDays = 0,
            records = emptyList(),
            collectionPointResult = null,
            now = limaNowOn(DayOfWeek.WEDNESDAY)
        )
        assertEquals(listOf(RecommendedAction.FirstScan), actions)
    }

    @Test
    fun `meta atrasada es urgente con 3 dias o menos`() {
        val goal = neutralWeeklyGoal().copy(currentWeekKg = 1.0)
        val actions = calculate(weeklyGoal = goal, now = limaNowOn(DayOfWeek.FRIDAY))

        val goalBehind = actions.filterIsInstance<RecommendedAction.GoalBehind>().single()
        assertEquals(3, goalBehind.daysLeft)
        assertTrue(goalBehind.isUrgent)
        assertEquals(RecommendedAction.PRIORITY_GOAL_BEHIND_URGENT, goalBehind.priority)
    }

    @Test
    fun `meta atrasada no es urgente con 4 dias`() {
        val goal = neutralWeeklyGoal().copy(currentWeekKg = 1.0)
        val actions = calculate(weeklyGoal = goal, now = limaNowOn(DayOfWeek.THURSDAY))

        val goalBehind = actions.filterIsInstance<RecommendedAction.GoalBehind>().single()
        assertEquals(4, goalBehind.daysLeft)
        assertFalse(goalBehind.isUrgent)
        assertEquals(RecommendedAction.PRIORITY_GOAL_BEHIND, goalBehind.priority)
    }

    @Test
    fun `racha en riesgo con 2 dias o mas y sin registro hoy`() {
        val now = limaNowOn(DayOfWeek.WEDNESDAY)
        val records = listOf(record(WasteCategory.PLASTIC, now.minusDays(1).toInstant().toEpochMilli()))
        val actions = calculate(currentStreakDays = 2, records = records, now = now)

        assertTrue(actions.any { it is RecommendedAction.StreakAtRisk })
    }

    @Test
    fun `racha de 1 dia no genera riesgo`() {
        val now = limaNowOn(DayOfWeek.WEDNESDAY)
        val records = listOf(record(WasteCategory.PLASTIC, now.minusDays(1).toInstant().toEpochMilli()))
        val actions = calculate(currentStreakDays = 1, records = records, now = now)

        assertFalse(actions.any { it is RecommendedAction.StreakAtRisk })
    }

    @Test
    fun `racha en riesgo no se activa si hoy ya hay registro`() {
        val now = limaNowOn(DayOfWeek.WEDNESDAY)
        val records = listOf(record(WasteCategory.PLASTIC, now.toInstant().toEpochMilli()))
        val actions = calculate(currentStreakDays = 2, records = records, now = now)

        assertFalse(actions.any { it is RecommendedAction.StreakAtRisk })
    }

    @Test
    fun `llevalo a un punto cuando esta abierto y recibe el material previsto`() {
        val point = collectionPoint(acceptedMaterials = setOf(WasteCategory.PLASTIC))
        val result = recommended(point, openNow = true, predictedMaterial = WasteCategory.PLASTIC)

        val actions = calculate(collectionPointResult = result)

        val visit = actions.filterIsInstance<RecommendedAction.VisitCollectionPoint>().single()
        assertEquals(point, visit.point)
        assertEquals(WasteCategory.PLASTIC, visit.material)
    }

    @Test
    fun `un punto abierto que no recibe el material previsto no genera llevalo a un punto`() {
        val point = collectionPoint(acceptedMaterials = setOf(WasteCategory.GLASS))
        val result = recommended(point, openNow = true, predictedMaterial = WasteCategory.PLASTIC)

        val actions = calculate(collectionPointResult = result)

        assertFalse(actions.any { it is RecommendedAction.VisitCollectionPoint })
    }

    @Test
    fun `un punto cerrado no genera llevalo a un punto aunque reciba el material`() {
        val point = collectionPoint(acceptedMaterials = setOf(WasteCategory.PLASTIC))
        val result = recommended(point, openNow = false, predictedMaterial = WasteCategory.PLASTIC)

        val actions = calculate(collectionPointResult = result)

        assertFalse(actions.any { it is RecommendedAction.VisitCollectionPoint })
    }

    @Test
    fun `insignia al 50 por ciento activa insignia cerca`() {
        val badges = listOf(Badge(BadgeId.FIRST_STEP, goal = 100, progress = 50))
        val actions = calculate(ecoPointsProgress = neutralEcoPointsProgress(badges))

        assertTrue(actions.any { it is RecommendedAction.BadgeClose })
    }

    @Test
    fun `insignia al 49 por ciento no activa insignia cerca`() {
        val badges = listOf(Badge(BadgeId.FIRST_STEP, goal = 100, progress = 49))
        val actions = calculate(ecoPointsProgress = neutralEcoPointsProgress(badges))

        assertFalse(actions.any { it is RecommendedAction.BadgeClose })
    }

    @Test
    fun `con varias insignias cerca solo elige la mas cercana a completarse`() {
        val badges = listOf(
            Badge(BadgeId.FIRST_STEP, goal = 100, progress = 60),
            Badge(BadgeId.CONSISTENT, goal = 100, progress = 90)
        )
        val actions = calculate(ecoPointsProgress = neutralEcoPointsProgress(badges))

        val badgeClose = actions.filterIsInstance<RecommendedAction.BadgeClose>().single()
        assertEquals(BadgeId.CONSISTENT, badgeClose.badge.id)
    }

    @Test
    fun `nivel con 20 por ciento restante activa nivel cerca`() {
        val levelProgress = NEUTRAL_LEVEL_PROGRESS.copy(progress = 0.80f)
        val actions = calculate(
            ecoPointsProgress = EcoPointsProgress(
                summary = EcoPointsSummary(0, 0, 0),
                levelProgress = levelProgress,
                badges = emptyList()
            )
        )

        assertTrue(actions.any { it is RecommendedAction.LevelClose })
    }

    @Test
    fun `nivel con 21 por ciento restante no activa nivel cerca`() {
        val levelProgress = NEUTRAL_LEVEL_PROGRESS.copy(progress = 0.79f)
        val actions = calculate(
            ecoPointsProgress = EcoPointsProgress(
                summary = EcoPointsSummary(0, 0, 0),
                levelProgress = levelProgress,
                badges = emptyList()
            )
        )

        assertFalse(actions.any { it is RecommendedAction.LevelClose })
    }

    @Test
    fun `en el ultimo nivel no activa nivel cerca`() {
        val levelProgress = EcoPointsLevelProgress(
            currentLevel = EcoPointsLevel.FOREST,
            nextLevel = null,
            progress = 1f,
            pointsToNextLevel = 0
        )
        val actions = calculate(
            ecoPointsProgress = EcoPointsProgress(
                summary = EcoPointsSummary(0, 0, 0),
                levelProgress = levelProgress,
                badges = emptyList()
            )
        )

        assertFalse(actions.any { it is RecommendedAction.LevelClose })
    }

    @Test
    fun `hay material previsto activa reduce tu material`() {
        val prediction = NEUTRAL_MATERIAL_PREDICTION.copy(category = WasteCategory.PLASTIC)
        val actions = calculate(materialPrediction = prediction)

        val reduce = actions.filterIsInstance<RecommendedAction.ReduceMaterial>().single()
        assertEquals(WasteCategory.PLASTIC, reduce.category)
    }

    @Test
    fun `con 5 registros y una categoria sin movimiento en 90 dias sugiere probar otra categoria`() {
        val now = limaNowOn(DayOfWeek.WEDNESDAY)
        val nowMillis = now.toInstant().toEpochMilli()
        val records = listOf(
            record(WasteCategory.PLASTIC, nowMillis),
            record(WasteCategory.GLASS, nowMillis),
            record(WasteCategory.PAPER, nowMillis),
            record(WasteCategory.METAL, nowMillis),
            record(WasteCategory.ORGANIC, nowMillis)
        )
        val actions = calculate(records = records, now = now)

        val tryOther = actions.filterIsInstance<RecommendedAction.TryOtherCategory>().single()
        assertEquals(WasteCategory.HAZARDOUS, tryOther.category)
        assertEquals(WasteDisposalInfo.getDefaultPoints(WasteCategory.HAZARDOUS), tryOther.pointsPerKg)
    }

    @Test
    fun `con 4 registros no sugiere probar otra categoria`() {
        val now = limaNowOn(DayOfWeek.WEDNESDAY)
        val nowMillis = now.toInstant().toEpochMilli()
        val records = listOf(
            record(WasteCategory.PLASTIC, nowMillis),
            record(WasteCategory.GLASS, nowMillis),
            record(WasteCategory.PAPER, nowMillis),
            record(WasteCategory.METAL, nowMillis)
        )
        val actions = calculate(records = records, now = now)

        assertFalse(actions.any { it is RecommendedAction.TryOtherCategory })
    }

    @Test
    fun `meta cumplida sin alcanzar el ritmo la meta del perfil no sugiere subirla`() {
        val actions = calculate(weeklyGoal = neutralWeeklyGoal())

        val goalReached = actions.filterIsInstance<RecommendedAction.GoalReached>().single()
        assertFalse(goalReached.suggestsRaisingGoal)
    }

    @Test
    fun `meta cumplida y ritmo que alcanza la meta del perfil sugiere subirla`() {
        val goal = neutralWeeklyGoal().copy(reachesProfileGoal = true)
        val actions = calculate(weeklyGoal = goal)

        val goalReached = actions.filterIsInstance<RecommendedAction.GoalReached>().single()
        assertTrue(goalReached.suggestsRaisingGoal)
    }

    @Test
    fun `las acciones quedan ordenadas por prioridad descendente`() {
        val now = limaNowOn(DayOfWeek.FRIDAY)
        val goal = neutralWeeklyGoal().copy(currentWeekKg = 1.0)
        val records = listOf(record(WasteCategory.PLASTIC, now.minusDays(1).toInstant().toEpochMilli()))
        val badges = listOf(Badge(BadgeId.FIRST_STEP, goal = 100, progress = 50))

        val actions = calculate(
            weeklyGoal = goal,
            currentStreakDays = 2,
            records = records,
            ecoPointsProgress = neutralEcoPointsProgress(badges),
            now = now
        )

        val priorities = actions.map { it.priority }
        assertEquals(priorities.sortedDescending(), priorities)
        assertEquals(RecommendedActionType.GOAL_BEHIND, actions.first().type)
    }

    @Test
    fun `no hay mas de 5 acciones y ningun tipo se repite`() {
        val now = limaNowOn(DayOfWeek.FRIDAY)
        val yesterdayMillis = now.minusDays(1).toInstant().toEpochMilli()
        val goal = neutralWeeklyGoal().copy(currentWeekKg = 1.0)
        val records = listOf(
            record(WasteCategory.PLASTIC, yesterdayMillis),
            record(WasteCategory.GLASS, yesterdayMillis),
            record(WasteCategory.PAPER, yesterdayMillis),
            record(WasteCategory.METAL, yesterdayMillis),
            record(WasteCategory.ORGANIC, yesterdayMillis)
        )
        val badges = listOf(Badge(BadgeId.FIRST_STEP, goal = 100, progress = 50))
        val levelProgress = NEUTRAL_LEVEL_PROGRESS.copy(progress = 0.9f)
        val point = collectionPoint(acceptedMaterials = setOf(WasteCategory.PLASTIC))
        val collectionPointResult = recommended(point, openNow = true, predictedMaterial = WasteCategory.PLASTIC)
        val materialPrediction = NEUTRAL_MATERIAL_PREDICTION.copy(category = WasteCategory.PLASTIC)

        val actions = calculate(
            weeklyGoal = goal,
            materialPrediction = materialPrediction,
            ecoPointsProgress = EcoPointsProgress(EcoPointsSummary(0, 0, 0), levelProgress, badges),
            currentStreakDays = 2,
            records = records,
            collectionPointResult = collectionPointResult,
            now = now
        )

        assertEquals(RecommendedAction.MAX_ACTIONS, actions.size)
        assertEquals(actions.size, actions.map { it.type }.distinct().size)
    }
}

private fun collectionPoint(acceptedMaterials: Set<WasteCategory>) = CollectionPoint(
    id = "point-1",
    name = "Punto de prueba",
    location = GeoPoint(-12.1, -77.0),
    address = null,
    openingHours = null,
    acceptedMaterials = acceptedMaterials,
    distanceMeters = 500
)

private fun recommended(
    point: CollectionPoint,
    openNow: Boolean,
    predictedMaterial: WasteCategory?
) = CollectionPointRecommendationResult.Recommended(
    ranking = CollectionPointRanking(
        best = RankedCollectionPoint(
            collectionPoint = point,
            openingStatus = if (openNow) {
                OpeningHoursStatus.OpenNow(closesAt = null)
            } else {
                OpeningHoursStatus.Unknown
            }
        ),
        alternatives = emptyList()
    ),
    predictedMaterial = predictedMaterial,
    isStale = false
)

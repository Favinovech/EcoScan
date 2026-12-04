package pe.ecoscan.app.domain.model

// Identificador de cada insignia (HU10 parte 2). El nombre y la descripción que ve el
// usuario viven en strings.xml; aquí solo se calcula la meta y el progreso.
enum class BadgeId {
    FIRST_STEP,
    CONSISTENT,
    PLASTIC_FRIEND,
    GLASS_SAFE,
    PAPER_CARDBOARD,
    METAL_RECOVERED,
    COMPOSTER,
    RESPONSIBLE_HANDLING,
    TEN_KILOS,
    GREEN_WEEK,
    REPORTER
}

// Insignia calculada a partir del historial y el saldo: no se guarda en ningún lado.
// "progress" siempre queda acotado a [0, goal], así que unlocked == (progress >= goal).
data class Badge(
    val id: BadgeId,
    val goal: Int,
    val progress: Int
) {
    val unlocked: Boolean get() = progress >= goal

    companion object {
        private const val GREEN_WEEK_GOAL_DAYS = 7

        // Calcula las once insignias a partir de los registros del historial y los puntos de
        // reporte confirmados (reportPoints > 0 desbloquea "Reportero"; siempre 0 hasta la
        // parte 4). Sin registros, todas quedan bloqueadas con progreso 0.
        fun calculateAll(records: List<WasteRecord>, reportPoints: Int): List<Badge> {
            fun countOf(category: WasteCategory) = records.count { it.category == category }
            val totalKg = records.sumOf { it.weightKg }
            val longestStreakDays = longestRecyclingStreakDays(records.map { it.recordedAt })

            return listOf(
                Badge(BadgeId.FIRST_STEP, goal = 1, progress = records.size.coerceAtMost(1)),
                Badge(BadgeId.CONSISTENT, goal = 10, progress = records.size.coerceAtMost(10)),
                Badge(
                    BadgeId.PLASTIC_FRIEND,
                    goal = 10,
                    progress = countOf(WasteCategory.PLASTIC).coerceAtMost(10)
                ),
                Badge(BadgeId.GLASS_SAFE, goal = 5, progress = countOf(WasteCategory.GLASS).coerceAtMost(5)),
                Badge(
                    BadgeId.PAPER_CARDBOARD,
                    goal = 10,
                    progress = countOf(WasteCategory.PAPER).coerceAtMost(10)
                ),
                Badge(
                    BadgeId.METAL_RECOVERED,
                    goal = 5,
                    progress = countOf(WasteCategory.METAL).coerceAtMost(5)
                ),
                Badge(BadgeId.COMPOSTER, goal = 5, progress = countOf(WasteCategory.ORGANIC).coerceAtMost(5)),
                Badge(
                    BadgeId.RESPONSIBLE_HANDLING,
                    goal = 1,
                    progress = countOf(WasteCategory.HAZARDOUS).coerceAtMost(1)
                ),
                Badge(BadgeId.TEN_KILOS, goal = 10, progress = totalKg.toInt().coerceIn(0, 10)),
                Badge(
                    BadgeId.GREEN_WEEK,
                    goal = GREEN_WEEK_GOAL_DAYS,
                    progress = longestStreakDays.coerceAtMost(GREEN_WEEK_GOAL_DAYS)
                ),
                Badge(BadgeId.REPORTER, goal = 1, progress = if (reportPoints > 0) 1 else 0)
            )
        }
    }
}

package pe.ecoscan.app.domain.model

import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZonedDateTime

// Intérprete puro de un subconjunto del formato opening_hours de OpenStreetMap (HU13
// criterio 4): "24/7", reglas separadas por ";" con días opcionales ("Mo-Fr", "Mo,We,Fr",
// rangos que dan la vuelta como "Fr-Mo") y rangos de hora separados por coma u "off". Una
// regla sin días vale para todos los días, y una regla posterior reemplaza a la anterior
// para los días que menciona. Cualquier otra cosa (PH, meses, semanas, sunrise, "+",
// comentarios entre comillas o rangos que cruzan la medianoche) deja el horario entero
// como Unknown: nunca se inventa un horario.
fun interpretOpeningHours(openingHours: String?, at: ZonedDateTime): OpeningHoursStatus {
    val raw = openingHours?.trim()
    if (raw.isNullOrEmpty()) return OpeningHoursStatus.Unknown
    if (raw == "24/7") return OpeningHoursStatus.OpenNow(closesAt = null)

    val segments = raw.split(";").map { it.trim() }.filter { it.isNotEmpty() }
    if (segments.isEmpty()) return OpeningHoursStatus.Unknown

    val rangesByDay = mutableMapOf<DayOfWeek, List<TimeRange>?>()
    for (segment in segments) {
        val rule = parseRule(segment) ?: return OpeningHoursStatus.Unknown
        rule.days.forEach { day -> rangesByDay[day] = rule.ranges }
    }

    return evaluateStatus(rangesByDay, at)
}

private data class TimeRange(val start: LocalTime, val end: LocalTime)
private data class DayRule(val days: Set<DayOfWeek>, val ranges: List<TimeRange>?)

private val DAY_CODES = mapOf(
    "Mo" to DayOfWeek.MONDAY,
    "Tu" to DayOfWeek.TUESDAY,
    "We" to DayOfWeek.WEDNESDAY,
    "Th" to DayOfWeek.THURSDAY,
    "Fr" to DayOfWeek.FRIDAY,
    "Sa" to DayOfWeek.SATURDAY,
    "Su" to DayOfWeek.SUNDAY
)

private const val DAY_TOKEN = "(?:Mo|Tu|We|Th|Fr|Sa|Su)"
private val DAY_SELECTOR_REGEX = Regex("^$DAY_TOKEN(-$DAY_TOKEN)?(,$DAY_TOKEN(-$DAY_TOKEN)?)*$")
private val TIME_RANGE_REGEX = Regex("^([0-2]\\d:[0-5]\\d)-([0-2]\\d:[0-5]\\d)$")

// Una regla es "[días ](rangos de hora separados por coma | off)". Si el primer token
// antes del espacio no es un selector de días válido, no hay días: el resto (que no debe
// tener más espacios) es el cuerpo completo.
private fun parseRule(rule: String): DayRule? {
    val spaceIndex = rule.indexOf(' ')
    val daySelector: String?
    val body: String
    if (spaceIndex == -1) {
        daySelector = null
        body = rule
    } else {
        val firstToken = rule.substring(0, spaceIndex)
        if (DAY_SELECTOR_REGEX.matches(firstToken)) {
            daySelector = firstToken
            body = rule.substring(spaceIndex + 1).trim()
        } else {
            daySelector = null
            body = rule
        }
    }
    // Admite un espacio después de la coma entre rangos ("08:00-12:00, 14:00-18:00"): se
    // normaliza antes de exigir que el cuerpo no tenga más espacios.
    val normalizedBody = body.replace(Regex(",\\s+"), ",")
    if (normalizedBody.contains(' ')) return null

    val days = if (daySelector != null) {
        parseDaySelector(daySelector) ?: return null
    } else {
        DayOfWeek.entries.toSet()
    }
    val ranges = if (normalizedBody == "off") null else (parseTimeRanges(normalizedBody) ?: return null)
    return DayRule(days, ranges)
}

private fun parseDaySelector(selector: String): Set<DayOfWeek>? {
    val days = mutableSetOf<DayOfWeek>()
    for (token in selector.split(",")) {
        if ("-" in token) {
            val (startCode, endCode) = token.split("-", limit = 2)
            val start = DAY_CODES[startCode] ?: return null
            val end = DAY_CODES[endCode] ?: return null
            days += expandDayRange(start, end)
        } else {
            days += DAY_CODES[token] ?: return null
        }
    }
    return days
}

// Admite rangos que dan la vuelta (ej. "Fr-Mo" = viernes, sábado, domingo, lunes).
private fun expandDayRange(start: DayOfWeek, end: DayOfWeek): Set<DayOfWeek> {
    val days = mutableSetOf<DayOfWeek>()
    var current = start
    while (true) {
        days += current
        if (current == end) break
        current = current.plus(1)
    }
    return days
}

private fun parseTimeRanges(body: String): List<TimeRange>? {
    val ranges = mutableListOf<TimeRange>()
    for (part in body.split(",")) {
        val match = TIME_RANGE_REGEX.matchEntire(part) ?: return null
        val start = LocalTime.parse(match.groupValues[1])
        val end = LocalTime.parse(match.groupValues[2])
        // Rango que cruza la medianoche: no soportado.
        if (end <= start) return null
        ranges += TimeRange(start, end)
    }
    return ranges
}

private fun evaluateStatus(rangesByDay: Map<DayOfWeek, List<TimeRange>?>, at: ZonedDateTime): OpeningHoursStatus {
    val today = at.dayOfWeek
    val now = at.toLocalTime()
    val todayRanges = rangesByDay[today].orEmpty()

    todayRanges.firstOrNull { now >= it.start && now < it.end }?.let {
        return OpeningHoursStatus.OpenNow(it.end)
    }
    todayRanges.filter { it.start > now }.minByOrNull { it.start }?.let {
        return OpeningHoursStatus.OpensLaterToday(it.start)
    }
    // Hoy ya cerró (o nunca abre hoy): busca el próximo día con horario dentro de 7 días.
    // El recorrido incluye el propio "hoy" en el offset 7 para cubrir el caso en que es el
    // único día con horario (vuelve a abrir la próxima semana, el mismo día).
    for (offset in 1..7) {
        val day = today.plus(offset.toLong())
        val earliest = rangesByDay[day].orEmpty().minByOrNull { it.start } ?: continue
        return OpeningHoursStatus.ClosedToday(earliest.start, day)
    }
    return OpeningHoursStatus.Unknown
}

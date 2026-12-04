package pe.ecoscan.app.domain.chat

import pe.ecoscan.app.domain.model.ChatMessage
import pe.ecoscan.app.domain.model.ChatRole
import pe.ecoscan.app.domain.model.EcoBotContext
import pe.ecoscan.app.domain.model.WasteCategory
import pe.ecoscan.app.domain.model.WasteDisposalInfo
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// Arma lo que se le envía al modelo de IA: las instrucciones fijas de EcoBot, el bloque con
// los datos del usuario (historial y ubicación) y los turnos de la conversación.
object EcoBotPrompt {

    const val ROLE_USER = "user"
    const val ROLE_MODEL = "model"

    // Cuántos mensajes anteriores se reenvían al modelo para que mantenga el hilo.
    const val MAX_HISTORY_MESSAGES = 10

    data class Turn(val role: String, val text: String)

    // Instrucciones fijas: dan la personalidad y los límites de EcoBot. Los colores de los
    // contenedores salen de WasteDisposalInfo para que el bot diga lo mismo que la app.
    val systemInstruction: String
        get() {
            val containers = WasteCategory.entries.joinToString("; ") {
                "${it.displayName.lowercase()}: ${WasteDisposalInfo.getContainerColorName(it).lowercase()}"
            }
            return "Eres EcoBot, el asistente de reciclaje de la app EcoScan para usuarios de Perú. " +
                    "Respondes solo sobre reciclaje, separación de residuos, reducción de residuos, compostaje, " +
                    "puntos de acopio y el uso de la app EcoScan. Si te preguntan otra cosa, di con amabilidad que " +
                    "solo puedes ayudar con reciclaje y propón un tema relacionado. " +
                    "Responde en español, con tono amable y claro, en 120 palabras como máximo. " +
                    "Usa texto plano: sin Markdown, sin asteriscos, sin emojis y sin tablas. " +
                    "Si necesitas una lista, escribe una línea por elemento que empiece con un guion. " +
                    "En EcoScan los contenedores son: $containers. " +
                    "Usa la sección Datos del usuario para personalizar la respuesta (su historial y su ubicación) " +
                    "cuando sea relevante, sin repetirla completa. " +
                    "No inventes direcciones, horarios ni puntos de acopio: solo menciona los que aparezcan en " +
                    "Puntos de acopio cercanos; si no hay datos, sugiere abrir la pestaña Mapa de la app. " +
                    "Si no estás seguro de algo, dilo con honestidad."
        }

    private val DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM")

    // Texto con los datos del usuario. Por privacidad solo se envían el nombre de pila y una
    // ubicación aproximada (dos decimales, unos 1000 m), nunca la dirección exacta.
    fun contextBlock(context: EcoBotContext): String = buildString {
        appendLine("Datos del usuario (privados, úsalos solo para personalizar la respuesta):")
        context.userName?.takeIf { it.isNotBlank() }?.let { appendLine("- Nombre: ${it.trim().substringBefore(' ')}") }
        context.district?.takeIf { it.isNotBlank() }?.let { appendLine("- Distrito: $it") }
        val location = context.location
        if (location != null) {
            appendLine(
                "- Ubicación aproximada: " +
                        String.format(Locale.US, "%.2f, %.2f", location.latitude, location.longitude)
            )
        } else {
            appendLine("- Ubicación: no disponible")
        }
        appendLine("- EcoPuntos acumulados: ${context.totalPoints} (${context.totalRecords} registros)")
        context.weeklyGoalKg?.let { appendLine("- Meta del perfil: $it kg a la semana") }
        context.adjustedWeeklyGoalKg?.let {
            appendLine("- Meta ajustada de esta semana (según tu ritmo reciente): ${formatKg(it)} kg")
        }
        context.predictedMaterial?.let { appendLine("- Material que más suele desechar: ${it.displayName}") }
        if (context.totalRecords == 0) {
            appendLine("- Todavía no ha registrado residuos.")
        } else {
            appendLine("- Reciclado en los últimos 30 días: ${formatKg(context.kgLast30Days)} kg")
            if (context.kgByCategoryLast30Days.isNotEmpty()) {
                val byCategory = context.kgByCategoryLast30Days.entries
                    .sortedByDescending { it.value }
                    .joinToString(", ") { "${it.key.displayName} ${formatKg(it.value)} kg" }
                appendLine("- Por material: $byCategory")
            }
            if (context.recentRecords.isNotEmpty()) {
                val recent = context.recentRecords.joinToString(", ") {
                    "${it.category.displayName} ${formatKg(it.weightKg)} kg (${formatDate(it.recordedAt)})"
                }
                appendLine("- Últimos registros: $recent")
            }
        }
        if (context.nearbyPoints.isNotEmpty()) {
            appendLine("Puntos de acopio cercanos:")
            context.nearbyPoints.forEach { point ->
                val materials = point.acceptedMaterials.joinToString(", ") { it.displayName }
                    .ifEmpty { "materiales no especificados" }
                appendLine(
                    "- ${point.name ?: "Punto de acopio"} (a ${point.distanceMeters} m): $materials" +
                            (point.openingHours?.let { "; horario: $it" } ?: "") +
                            (point.address?.let { "; dirección: $it" } ?: "")
                )
            }
        }
    }.trimEnd()

    // Convierte el historial en turnos alternados user/model, como exige Gemini:
    // - se descarta lo que esté antes del primer mensaje del usuario,
    // - los mensajes seguidos del mismo autor se unen en uno solo,
    // - el último turno es siempre del usuario: la pregunta actual con los datos del usuario.
    fun buildTurns(history: List<ChatMessage>, question: String, context: EcoBotContext): List<Turn> {
        val turns = mutableListOf<Turn>()
        history.takeLast(MAX_HISTORY_MESSAGES).forEach { message ->
            val role = if (message.role == ChatRole.USER) ROLE_USER else ROLE_MODEL
            val last = turns.lastOrNull()
            when {
                last == null && role == ROLE_MODEL -> Unit
                last != null && last.role == role ->
                    turns[turns.lastIndex] = last.copy(text = last.text + "\n" + message.text)
                else -> turns += Turn(role, message.text)
            }
        }

        val currentQuestion = contextBlock(context) + "\n\nPregunta del usuario: " + question
        val last = turns.lastOrNull()
        if (last != null && last.role == ROLE_USER) {
            turns[turns.lastIndex] = last.copy(text = last.text + "\n" + currentQuestion)
        } else {
            turns += Turn(ROLE_USER, currentQuestion)
        }
        return turns
    }

    private fun formatKg(value: Double): String = String.format(Locale.US, "%.1f", value)

    private fun formatDate(millis: Long): String =
        DATE_FORMAT.format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))
}
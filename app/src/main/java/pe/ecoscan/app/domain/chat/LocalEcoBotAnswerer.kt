package pe.ecoscan.app.domain.chat

import pe.ecoscan.app.domain.model.EcoBotContext
import pe.ecoscan.app.domain.model.WasteCategory
import pe.ecoscan.app.domain.model.WasteDisposalInfo
import java.util.Locale
import javax.inject.Inject

// Base de conocimiento local de EcoBot (HU12): responde las preguntas más comunes sin
// internet. Se usa cuando no hay conexión o cuando la IA no responde. Funciona por palabras
// clave y también puede contestar con los datos del usuario (su historial y los puntos
// cercanos que ya tenga).
class LocalEcoBotAnswerer @Inject constructor() {

    private class Entry(val keywords: List<String>, val answer: String)

    fun answer(question: String, context: EcoBotContext = EcoBotContext()): String {
        val normalized = QuestionText.normalize(question)
        val tokens = QuestionText.tokens(normalized)

        fun score(entry: Entry): Int = entry.keywords.count { QuestionText.matches(normalized, tokens, it) }
        fun best(entries: List<Entry>): Entry? =
            entries.map { it to score(it) }.filter { it.second > 0 }.maxByOrNull { it.second }?.first

        if (STATS_PHRASES.any { normalized.contains(it) }) return statsAnswer(context)

        val asksPlace = QuestionText.asksAboutPlaces(question)

        best(MATERIAL_ENTRIES)?.let { material ->
            return if (asksPlace) material.answer + "\n\n" + placesAnswer(context) else material.answer
        }
        if (asksPlace) return placesAnswer(context)

        return best(GENERAL_ENTRIES)?.answer ?: DEFAULT_ANSWER
    }

    private fun statsAnswer(context: EcoBotContext): String {
        if (context.totalRecords == 0) {
            return "Todavía no tienes residuos registrados. Escanea tu primer residuo en la pestaña " +
                    "Escanear y empezarás a sumar EcoPuntos."
        }
        val byCategory = context.kgByCategoryLast30Days.entries
            .sortedByDescending { it.value }
            .joinToString(", ") { "${it.key.displayName.lowercase()} ${formatKg(it.value)} kg" }
        return buildString {
            append("Llevas ${context.totalPoints} EcoPuntos con ${context.totalRecords} registros. ")
            append("En los últimos 30 días reciclaste ${formatKg(context.kgLast30Days)} kg")
            if (byCategory.isNotEmpty()) append(" ($byCategory)")
            append(".")
            context.weeklyGoalKg?.let { append(" Tu meta del perfil es de $it kg a la semana.") }
            context.adjustedWeeklyGoalKg?.let { append(" Tu meta ajustada de esta semana es de ${formatKg(it)} kg.") }
            context.predictedMaterial?.let { append(" Lo que más sueles desechar es ${it.displayName.lowercase()}.") }
        }
    }

    private fun placesAnswer(context: EcoBotContext): String {
        if (context.nearbyPoints.isEmpty()) {
            return "Abre la pestaña Mapa para ver los puntos de acopio cercanos a ti: puedes filtrarlos por " +
                    "material y distancia, y el botón Cómo llegar te lleva hasta allí."
        }
        val lines = context.nearbyPoints.joinToString("\n") { point ->
            val materials = point.acceptedMaterials.joinToString(", ") { it.displayName }
                .ifEmpty { "materiales no especificados" }
            "- ${point.name ?: "Punto de acopio"} (a ${point.distanceMeters} m): $materials"
        }
        return "Estos son los puntos de acopio más cercanos:\n$lines\n" +
                "En la pestaña Mapa ves el resto y cómo llegar."
    }

    private fun formatKg(value: Double): String = String.format(Locale.US, "%.1f", value)

    private companion object {

        val STATS_PHRASES = listOf(
            "mis puntos", "cuantos puntos", "mis ecopuntos", "cuantos ecopuntos", "puntos llevo",
            "ecopuntos llevo", "puntos tengo", "ecopuntos tengo", "mi historial", "mis registros",
            "cuanto he reciclado", "cuanto reciclo", "mi progreso", "mi meta", "mi avance",
            "que me recomiendas", "recomendacion", "recomendaciones"
        )

        fun material(category: WasteCategory, extra: String) =
            "${category.displayName}: ${WasteDisposalInfo.getInstructions(category)} $extra"

        // Las entradas más específicas van primero: si una pregunta coincide con dos materiales
        // con la misma cantidad de palabras, gana la que aparece antes en la lista.
        val MATERIAL_ENTRIES = listOf(
            Entry(
                listOf("tetra", "tetrapak", "caja de leche", "caja de jugo"),
                "Los envases tipo Tetra Pak tienen varias capas de material. Enjuágalos, aplánalos y déjalos secar. " +
                        "No todos los puntos los reciben, así que revisa en la pestaña Mapa cuáles aceptan este material."
            ),
            Entry(
                listOf("aceite", "aceite de cocina"),
                "No viertas el aceite de cocina usado al desagüe. Déjalo enfriar, guárdalo en una botella cerrada " +
                        "y llévalo a un punto de acopio que lo reciba."
            ),
            Entry(
                listOf("pila", "bateria", "foco", "bombilla", "fluorescente", "aerosol", "quimico", "pintura", "solvente", "medicamento"),
                material(
                    WasteCategory.HAZARDOUS,
                    "No los botes al tacho común ni al desagüe: contaminan el suelo y el agua. " +
                            "Guárdalos en un recipiente cerrado y llévalos a un punto de acopio autorizado."
                )
            ),
            Entry(
                listOf("celular", "electronico", "raee", "computadora", "cargador", "cable", "laptop"),
                "Los aparatos electrónicos tienen metales y sustancias peligrosas. No los botes con la basura común: " +
                        "llévalos a un punto de acopio de residuos electrónicos o a una campaña de recojo."
            ),
            Entry(
                listOf("vidrio", "de vidrio", "frasco", "cristal"),
                material(
                    WasteCategory.GLASS,
                    "Los espejos, vasos de cristal y la cerámica no se reciclan junto con los envases de vidrio."
                )
            ),
            Entry(
                listOf("plastico", "de plastico", "botella", "pet", "envase", "tapa", "bolsa", "tapper", "sorbete", "vaso"),
                material(
                    WasteCategory.PLASTIC,
                    "Si está muy sucio o es una bolsa muy fina, es mejor desecharlo con los residuos comunes."
                )
            ),
            Entry(
                listOf("papel", "de papel", "carton", "de carton", "periodico", "revista", "cuaderno", "caja"),
                material(
                    WasteCategory.PAPER,
                    "El papel con grasa o mojado no se recicla. Aplasta las cajas de cartón para ahorrar espacio."
                )
            ),
            Entry(
                listOf("metal", "de metal", "lata", "aluminio", "de aluminio", "hojalata", "chatarra"),
                material(
                    WasteCategory.METAL,
                    "Las latas de conserva y de bebida se reciclan igual si están limpias."
                )
            ),
            Entry(
                listOf("organico", "cascara", "restos", "compost", "fruta", "verdura", "borra"),
                material(
                    WasteCategory.ORGANIC,
                    "Para compost casero usa cáscaras, restos de frutas y verduras y hojas; evita carnes, lácteos y aceites."
                )
            )
        )

        val GENERAL_ENTRIES = listOf(
            Entry(
                listOf("hola", "buenas", "buenos dias", "buenas tardes", "buenas noches", "hey"),
                "¡Hola! Soy EcoBot, tu asistente de reciclaje. Puedo explicarte cómo separar plástico, vidrio, " +
                        "papel, metal, orgánicos y residuos peligrosos. ¿Qué quieres saber?"
            ),
            Entry(
                listOf("gracias", "genial", "excelente"),
                "¡De nada! Si tienes otra duda sobre reciclaje, aquí estoy."
            ),
            Entry(
                listOf("escanear", "escaneo", "camara", "codigo de barras", "como funciona", "como uso", "ecoscan", "app"),
                "En la pestaña Escanear apuntas la cámara al residuo o a su código de barras. EcoScan identifica el " +
                        "material, te dice en qué contenedor va y suma EcoPuntos. Después lo ves en la pestaña Historial."
            ),
            Entry(
                listOf("color", "colores", "contenedor", "contenedores", "tacho", "tachos"),
                "Los contenedores en EcoScan son: " +
                        WasteCategory.entries.joinToString("; ") {
                            "${it.displayName.lowercase()}: ${WasteDisposalInfo.getContainerColorName(it).lowercase()}"
                        } + "."
            ),
            Entry(
                listOf("ecopuntos", "puntos", "ganar", "sumar"),
                "Ganas EcoPuntos por cada kilo que registras, y depende del material: " +
                        WasteCategory.entries.joinToString("; ") {
                            "${it.displayName.lowercase()} ${WasteDisposalInfo.getDefaultPoints(it)} por kg"
                        } + "."
            ),
            Entry(
                listOf("reducir", "reutilizar", "evitar", "ahorrar", "consejo", "consejos", "tip", "tips"),
                "Tres ideas para generar menos residuos: lleva tu propia bolsa y botella reutilizable, compra a " +
                        "granel o con envases retornables, y repara o reutiliza antes de desechar. Reciclar es el último paso."
            ),
            Entry(
                listOf("impacto", "co2", "agua", "ambiente", "planeta"),
                "Reciclar ahorra energía y materias primas, y evita emisiones de CO2. En Historial > Dashboard " +
                        "puedes ver el CO2 evitado y el agua ahorrada con lo que reciclaste."
            )
        )

        const val DEFAULT_ANSWER =
            "No encontré una respuesta guardada para esa pregunta. Sin conexión puedo ayudarte con cómo reciclar " +
                    "plástico, vidrio, papel, metal, orgánicos, pilas y aceite, qué color de contenedor usar, dónde " +
                    "llevar tus residuos y cómo ganar EcoPuntos. Prueba con una de esas preguntas."
    }
}
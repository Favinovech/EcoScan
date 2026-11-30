package pe.ecoscan.app.data.remote.ai

object EcoBotConfig {

    // Modelo de Gemini que responde en el chat. Los modelos de Gemini se renuevan seguido y los
    // antiguos se apagan: revisa la lista vigente en la página "Supported models" de Firebase AI
    // Logic. gemini-3.5-flash-lite es rápido y barato; para respuestas más elaboradas se puede
    // cambiar por gemini-3.8-flash.
    const val MODEL_NAME = "gemini-3.5-flash-lite"

    // Respuestas cortas: sirven para leerlas en voz alta y gastan menos cuota.
    const val MAX_OUTPUT_TOKENS = 512
    const val TEMPERATURE = 0.4f

    // Tiempo máximo de espera de la IA antes de usar la base local.
    const val RESPONSE_TIMEOUT_MS = 20_000L
}
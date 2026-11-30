package pe.ecoscan.app.domain.chat

private val MARKDOWN_SYMBOLS = Regex("[*_`#>~]+")
private val LINK = Regex("\\[([^\\]]*)]\\([^)]*\\)")
private val BULLET_AT_LINE_START = Regex("(?m)^\\s*[-•]\\s+")
private val EXTRA_SPACES = Regex("[ \\t]+")
private val EXTRA_BREAKS = Regex("\\n{2,}")

// Limpia una respuesta para que el sintetizador de voz no lea símbolos de Markdown
// ("asterisco asterisco"), enlaces completos ni viñetas.
fun toSpeakableText(text: String): String =
    text
        .replace(LINK, "$1")
        .replace(BULLET_AT_LINE_START, "")
        .replace(MARKDOWN_SYMBOLS, "")
        .replace(EXTRA_SPACES, " ")
        .replace(EXTRA_BREAKS, "\n")
        .trim()
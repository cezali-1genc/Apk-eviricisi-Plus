package com.example.apktranslatorpro.core.text

data class TranslationProtectionConfig(
    val preservePlaceholders: Boolean = true,
    val preserveMarkupTags: Boolean = true,
    val excludeTechnicalTerms: Boolean = true,
    val excludedTerms: List<String> = DEFAULT_TECHNICAL_TERMS
) {
    companion object {
        val DEFAULT_TECHNICAL_TERMS: List<String> = listOf(
            "Android",
            "APK",
            "API",
            "Bluetooth",
            "Wi-Fi",
            "USB",
            "NFC",
            "GPS",
            "URL",
            "HTTP",
            "HTTPS",
            "JSON",
            "XML",
            "HTML",
            "SDK",
            "DEX",
            "Smali",
            "ARSC",
            "SHA-256",
            "SSL",
            "TLS",
            "OAuth",
            "Firebase",
            "Gemini"
        )
    }
}

data class ProtectedText(
    val maskedText: String,
    val tokens: List<String>
)

object PlaceholderProtector {

    private val PRINTF_REGEX = Regex("""%(?:\d+\$)?[-#+ 0,(]*(?:\d+)?(?:\.\d+)?[a-zA-Z%]""")
    private val BRACE_PLACEHOLDER_REGEX = Regex("""\{\{[^{}]+\}\}|\{[^{}]+\}|\$\{[^{}]+\}""")
    private val RESOURCE_REF_REGEX = Regex("""@[a-zA-Z0-9_]+/[a-zA-Z0-9_.]+""")
    private val URL_REGEX = Regex("""https?://[^\s<>"]+""")
    private val ESCAPE_SEQ_REGEX = Regex("""\\[ntr]|[\r\n]""")
    private val MARKUP_TAG_REGEX = Regex("""</?[a-zA-Z][a-zA-Z0-9:_-]*(?:\s+[^<>]*)?/?>""")
    private val MARKER_RESTORE_REGEX = Regex("""⟦\s*(\d+)\s*⟧""")

    private val NON_TRANSLATABLE_KEY_PREFIXES = listOf(
        "pref_key_", "key_", "firebase_", "google_", "gcm_", "fcm_", "default_web_client_id",
        "project_id", "ga_trackingId", "com.crashlytics"
    )
    private val NON_TRANSLATABLE_KEY_EXACT = setOf(
        "authority", "file_provider_authority", "package_name", "version_name", "build_time"
    )

    fun protect(
        text: String,
        config: TranslationProtectionConfig = TranslationProtectionConfig()
    ): ProtectedText {
        if (text.isEmpty() || (!config.preservePlaceholders && !config.preserveMarkupTags && !config.excludeTechnicalTerms)) {
            return ProtectedText(maskedText = text, tokens = emptyList())
        }

        val matches = mutableListOf<IntRange>()

        fun collectNonOverlapping(regex: Regex) {
            regex.findAll(text).forEach { result ->
                val range = result.range
                if (matches.none { existing -> rangesOverlap(existing, range) }) {
                    matches.add(range)
                }
            }
        }

        if (config.preserveMarkupTags) {
            collectNonOverlapping(MARKUP_TAG_REGEX)
        }

        if (config.preservePlaceholders) {
            collectNonOverlapping(URL_REGEX)
            collectNonOverlapping(RESOURCE_REF_REGEX)
            collectNonOverlapping(PRINTF_REGEX)
            collectNonOverlapping(BRACE_PLACEHOLDER_REGEX)
            collectNonOverlapping(ESCAPE_SEQ_REGEX)
        }

        if (config.excludeTechnicalTerms && config.excludedTerms.isNotEmpty()) {
            val sortedTerms = config.excludedTerms
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinctBy { it.lowercase() }
                .sortedByDescending { it.length }
            for (term in sortedTerms) {
                val termRegex = Regex(
                    """(?<![\p{L}\p{N}_])${Regex.escape(term)}(?![\p{L}\p{N}_])""",
                    RegexOption.IGNORE_CASE
                )
                collectNonOverlapping(termRegex)
            }
        }

        if (matches.isEmpty()) {
            return ProtectedText(maskedText = text, tokens = emptyList())
        }

        matches.sortBy { it.first }

        val sb = StringBuilder(text.length)
        val tokens = mutableListOf<String>()
        var cursor = 0
        for (range in matches) {
            if (range.first > cursor) {
                sb.append(text, cursor, range.first)
            }
            val token = text.substring(range.first, range.last + 1)
            val tokenIndex = tokens.size
            tokens.add(token)
            sb.append("⟦").append(tokenIndex).append("⟧")
            cursor = range.last + 1
        }
        if (cursor < text.length) {
            sb.append(text, cursor, text.length)
        }

        return ProtectedText(maskedText = sb.toString(), tokens = tokens)
    }

    fun restore(translatedText: String, tokens: List<String>): String {
        if (tokens.isEmpty() || translatedText.isEmpty()) return translatedText
        return MARKER_RESTORE_REGEX.replace(translatedText) { match ->
            val idx = match.groupValues[1].toIntOrNull()
            if (idx != null && idx in tokens.indices) {
                tokens[idx]
            } else {
                match.value
            }
        }
    }

    fun verifyPlaceholdersPreserved(
        original: String,
        translated: String,
        config: TranslationProtectionConfig = TranslationProtectionConfig()
    ): Boolean {
        if (config.preservePlaceholders) {
            val origPrintf = PRINTF_REGEX.findAll(original).map { it.value }.filter { it != "%%" }.toList()
            val trPrintf = PRINTF_REGEX.findAll(translated).map { it.value }.filter { it != "%%" }.toList()
            if (origPrintf.sorted() != trPrintf.sorted()) return false

            val origBraces = BRACE_PLACEHOLDER_REGEX.findAll(original).map { it.value }.toList()
            val trBraces = BRACE_PLACEHOLDER_REGEX.findAll(translated).map { it.value }.toList()
            if (origBraces.sorted() != trBraces.sorted()) return false
        }

        if (config.preserveMarkupTags) {
            val origTags = MARKUP_TAG_REGEX.findAll(original).map { normalizeTagSignature(it.value) }.toList()
            val trTags = MARKUP_TAG_REGEX.findAll(translated).map { normalizeTagSignature(it.value) }.toList()
            if (origTags != trTags) return false
        }

        return true
    }

    fun repairMissingPlaceholders(
        original: String,
        translated: String,
        config: TranslationProtectionConfig = TranslationProtectionConfig()
    ): String {
        return if (verifyPlaceholdersPreserved(original, translated, config)) {
            translated
        } else {
            original
        }
    }

    fun isWholeTextExcluded(
        text: String,
        config: TranslationProtectionConfig = TranslationProtectionConfig()
    ): Boolean {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return true
        if (URL_REGEX.matches(trimmed) || RESOURCE_REF_REGEX.matches(trimmed)) return true
        if (trimmed.none { it.isLetter() }) return true
        if (config.excludeTechnicalTerms) {
            if (config.excludedTerms.any { it.trim().equals(trimmed, ignoreCase = true) }) {
                return true
            }
        }
        return false
    }

    fun isLikelyNonTranslatable(key: String, text: String): Boolean {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return true
        val lowerKey = key.lowercase()
        if (lowerKey in NON_TRANSLATABLE_KEY_EXACT ||
            NON_TRANSLATABLE_KEY_PREFIXES.any { lowerKey.startsWith(it.lowercase()) }
        ) {
            return true
        }
        if (URL_REGEX.matches(trimmed) || RESOURCE_REF_REGEX.matches(trimmed)) return true
        if (trimmed.none { it.isLetter() }) return true
        return false
    }

    fun extractTokens(text: String): List<String> =
        protect(
            text = text,
            config = TranslationProtectionConfig(
                preservePlaceholders = true,
                preserveMarkupTags = true,
                excludeTechnicalTerms = false
            )
        ).tokens

    private fun rangesOverlap(a: IntRange, b: IntRange): Boolean =
        a.first <= b.last && b.first <= a.last

    private fun normalizeTagSignature(tag: String): String {
        val isClosing = tag.startsWith("</")
        val isSelfClosing = tag.endsWith("/>")
        val name = tag.removePrefix("</").removePrefix("<")
            .substringBefore(' ')
            .substringBefore('>')
            .removeSuffix("/")
            .lowercase()
        return buildString {
            if (isClosing) append('/')
            append(name)
            if (isSelfClosing) append('/')
        }
    }
}

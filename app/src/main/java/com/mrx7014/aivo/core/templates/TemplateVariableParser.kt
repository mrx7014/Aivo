package com.mrx7014.aivo.core.templates

/**
 * Extracts unique `{variable}` placeholders from prompt templates and fills them cleanly.
 */
object TemplateVariableParser {

    private val PLACEHOLDER_REGEX = Regex("""\{([A-Za-z0-9_\u0600-\u06FF][A-Za-z0-9_\-\s\u0600-\u06FF]{0,31})\}""")

    fun extractVariables(template: String): List<String> {
        if (template.isBlank()) return emptyList()
        val seen = LinkedHashSet<String>()
        PLACEHOLDER_REGEX.findAll(template).forEach { match ->
            val key = match.groupValues.getOrNull(1)?.trim().orEmpty()
            if (key.isNotEmpty()) seen.add(key)
        }
        return seen.toList()
    }

    fun hasVariables(template: String): Boolean = extractVariables(template).isNotEmpty()

    fun render(template: String, values: Map<String, String>): String {
        if (template.isBlank() || values.isEmpty()) return template
        return PLACEHOLDER_REGEX.replace(template) { match ->
            val key = match.groupValues.getOrNull(1)?.trim().orEmpty()
            val replacement = values[key]?.trim()
            if (!replacement.isNullOrEmpty()) replacement else match.value
        }
    }
}

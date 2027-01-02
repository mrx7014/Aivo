package com.mrx7014.aivo.core.preferences

import kotlinx.serialization.Serializable

@Serializable
data class PromptTemplate(
    val id: String,
    val command: String,
    val title: String,
    val titleAr: String = "",
    val promptText: String,
    val isBuiltIn: Boolean = false
) {
    val normalizedCommand: String
        get() = PromptTemplatesDefaults.normalizeCommand(command)
}

object PromptTemplatesDefaults {
    fun normalizeCommand(raw: String): String {
        val cleaned = raw.trim()
            .removePrefix("/")
            .lowercase()
            .replace(Regex("\\s+"), "_")
            .replace(Regex("[^a-z0-9\\u0600-\\u06FF_-]"), "")
        return "/$cleaned"
    }

    val DEFAULT_LIST: List<PromptTemplate> = listOf(
        PromptTemplate(
            id = "tpl-summarize",
            command = "summarize",
            title = "Summarize",
            titleAr = "تلخيص",
            promptText = "Summarize the following clearly in concise bullet points:\n\n",
            isBuiltIn = true
        ),
        PromptTemplate(
            id = "tpl-translate",
            command = "translate",
            title = "Translate to {language}",
            titleAr = "ترجمة إلى {language}",
            promptText = "Translate the following naturally into {language}, preserving meaning and tone:\n\n",
            isBuiltIn = true
        ),
        PromptTemplate(
            id = "tpl-fix",
            command = "fix",
            title = "Fix Code & Bugs",
            titleAr = "تصحيح الكود",
            promptText = "Find bugs, edge cases, and performance issues in this code, then provide the fixed version with a brief explanation:\n\n",
            isBuiltIn = true
        ),
        PromptTemplate(
            id = "tpl-explain",
            command = "explain",
            title = "Explain ({level})",
            titleAr = "شرح ({level})",
            promptText = "Explain the following concept for a {level} audience step by step in clear language with an example:\n\n",
            isBuiltIn = true
        ),
        PromptTemplate(
            id = "tpl-review",
            command = "review",
            title = "Architecture Review",
            titleAr = "مراجعة معمارية",
            promptText = "Review the following for security, maintainability, and clean architecture. List concrete improvements:\n\n",
            isBuiltIn = true
        ),
        PromptTemplate(
            id = "tpl-bullets",
            command = "bullets",
            title = "Key Takeaways",
            titleAr = "أهم النقاط",
            promptText = "Extract the key takeaways and action items from the text below:\n\n",
            isBuiltIn = true
        )
    )
}

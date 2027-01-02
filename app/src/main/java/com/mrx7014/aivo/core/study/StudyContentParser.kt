package com.mrx7014.aivo.core.study

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class StudyFlashcard(
    val front: String,
    val back: String
)

@Serializable
data class StudyQuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int = 0,
    val explanation: String = ""
)

@Serializable
data class StudyDeck(
    val title: String = "",
    val flashcards: List<StudyFlashcard> = emptyList(),
    val quiz: List<StudyQuizQuestion> = emptyList()
) {
    val isEmpty: Boolean get() = flashcards.isEmpty() && quiz.isEmpty()
}

/**
 * Prompt builder and resilient JSON parser for Study Mode (flashcards + quiz generated from a reply).
 */
object StudyContentParser {

    private val lenientJson = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    fun buildPrompt(replyText: String): String = buildString {
        appendLine("Create a concise study deck (4 to 6 flashcards and 3 to 5 multiple-choice quiz questions) based ONLY on the material below.")
        appendLine("Write everything in the SAME language as the source material (Arabic if Arabic, English if English).")
        appendLine("Respond with valid JSON ONLY (no extra prose) matching this exact schema:")
        appendLine("""{"title":"Short topic title","flashcards":[{"front":"Question or term","back":"Clear concise answer"}],"quiz":[{"question":"Question text","options":["A","B","C","D"],"correctIndex":0,"explanation":"Why this answer is right"}]}""")
        appendLine()
        appendLine("Source material:")
        append(replyText.take(6_000))
    }

    fun parse(rawOutput: String): StudyDeck? {
        if (rawOutput.isBlank()) return null
        val jsonSlice = extractJsonObject(rawOutput) ?: return null
        val decoded = runCatching { lenientJson.decodeFromString<StudyDeck>(jsonSlice) }.getOrNull()
            ?: return null

        val cleanCards = decoded.flashcards
            .mapNotNull { c ->
                val f = c.front.trim()
                val b = c.back.trim()
                if (f.isNotEmpty() && b.isNotEmpty()) StudyFlashcard(f, b) else null
            }
            .take(12)

        val cleanQuiz = decoded.quiz
            .mapNotNull { q ->
                val question = q.question.trim()
                val opts = q.options.map { it.trim() }.filter { it.isNotEmpty() }.take(5)
                if (question.isNotEmpty() && opts.size >= 2) {
                    StudyQuizQuestion(
                        question = question,
                        options = opts,
                        correctIndex = q.correctIndex.coerceIn(0, opts.lastIndex),
                        explanation = q.explanation.trim()
                    )
                } else {
                    null
                }
            }
            .take(10)

        if (cleanCards.isEmpty() && cleanQuiz.isEmpty()) return null
        return StudyDeck(
            title = decoded.title.trim(),
            flashcards = cleanCards,
            quiz = cleanQuiz
        )
    }

    private fun extractJsonObject(raw: String): String? {
        val trimmed = raw.trim()
        val fenceRegex = Regex("""```(?:json)?\s*([\s\S]*?)```""", RegexOption.IGNORE_CASE)
        val candidate = fenceRegex.find(trimmed)?.groupValues?.getOrNull(1)?.trim() ?: trimmed
        val start = candidate.indexOf('{')
        val end = candidate.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        return candidate.substring(start, end + 1)
    }
}

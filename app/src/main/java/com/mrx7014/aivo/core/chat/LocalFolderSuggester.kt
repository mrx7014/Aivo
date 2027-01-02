package com.mrx7014.aivo.core.chat

import com.mrx7014.aivo.domain.model.ChatFolder
import com.mrx7014.aivo.domain.model.Conversation
import java.util.Locale

data class FolderSuggestion(
    val folder: ChatFolder,
    val score: Int
)

/**
 * 100% local, zero-network folder suggester for unfiled chats.
 * Matches normalized Arabic and Latin tokens from the new chat's title and opening message
 * against each folder's name, instructions, and existing chat titles inside that folder.
 * Suggestions are NEVER applied automatically — the UI always requires explicit user approval.
 */
object LocalFolderSuggester {

    private val STOP_WORDS = setOf(
        "the", "and", "for", "with", "that", "this", "from", "have", "what", "how",
        "are", "you", "can", "please", "help", "about", "into", "new", "chat",
        "في", "من", "على", "إلى", "الى", "عن", "مع", "هذا", "هذه", "التي", "الذي",
        "كيف", "ماذا", "هل", "ممكن", "اريد", "أريد", "محادثة", "جديدة"
    )

    private val TOKEN_REGEX = Regex("""[A-Za-z0-9\u0600-\u06FF]{2,}""")

    fun suggestFolder(
        chatTitle: String,
        firstUserMessage: String,
        folders: List<ChatFolder>,
        existingConversations: List<Conversation>
    ): FolderSuggestion? {
        if (folders.isEmpty()) return null
        val queryTokens = tokenize("$chatTitle $firstUserMessage")
        if (queryTokens.isEmpty()) return null

        val titlesByFolder = existingConversations
            .filter { !it.folderId.isNullOrBlank() }
            .groupBy { it.folderId!! }

        var best: FolderSuggestion? = null
        var secondBestScore = 0

        for (folder in folders) {
            val nameTokens = tokenize(folder.name)
            val promptTokens = tokenize(folder.systemPrompt)
            val historyTokens = titlesByFolder[folder.id]
                .orEmpty()
                .take(30)
                .flatMap { tokenize(it.title) }
                .toSet()

            var score = 0
            // Strong direct boost if folder name appears verbatim in title/prompt
            val normalizedFolderName = normalizeArabic(folder.name.trim().lowercase(Locale.ROOT))
            val normalizedQuery = normalizeArabic("$chatTitle $firstUserMessage".lowercase(Locale.ROOT))
            if (normalizedFolderName.length >= 3 && normalizedQuery.contains(normalizedFolderName)) {
                score += 6
            }

            for (tok in queryTokens) {
                if (tok in nameTokens) score += 4
                if (tok in promptTokens) score += 2
                if (tok in historyTokens) score += 2
            }

            if (score > (best?.score ?: 0)) {
                secondBestScore = best?.score ?: 0
                best = FolderSuggestion(folder = folder, score = score)
            } else if (score > secondBestScore) {
                secondBestScore = score
            }
        }

        val winner = best ?: return null
        // Require confident score (>= 4) and clear margin over runner-up to avoid noisy guesses
        return if (winner.score >= 4 && winner.score > secondBestScore) winner else null
    }

    internal fun tokenize(text: String): Set<String> {
        if (text.isBlank()) return emptySet()
        val norm = normalizeArabic(text.lowercase(Locale.ROOT))
        return TOKEN_REGEX.findAll(norm)
            .map { it.value }
            .filter { it.length >= 2 && it !in STOP_WORDS }
            .toSet()
    }

    private fun normalizeArabic(input: String): String = input
        .replace('أ', 'ا')
        .replace('إ', 'ا')
        .replace('آ', 'ا')
        .replace('ة', 'ه')
        .replace('ى', 'ي')
        .replace(Regex("[\u064B-\u0652\u0670]"), "")
}

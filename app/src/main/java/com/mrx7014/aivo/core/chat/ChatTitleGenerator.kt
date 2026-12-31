package com.mrx7014.aivo.core.chat

import com.mrx7014.aivo.core.markdown.MarkdownPlainText

/**
 * Deterministic, bilingual (EN + AR) conversation title generator.
 *
 * Produces a concise, meaningful title after the first user/assistant exchange without
 * spending extra API quota or risking free-tier rate limits.
 */
object ChatTitleGenerator {

    private const val MAX_TITLE_CHARS = 42
    private const val MAX_TITLE_WORDS = 7

    private val URL_REGEX = Regex("""https?://\S+""", RegexOption.IGNORE_CASE)
    private val CODE_FENCE_REGEX = Regex("""```[\s\S]*?```""")
    private val HEADING_REGEX = Regex("""(?m)^\s{0,3}#{1,4}\s+(.+)$""")
    private val NUMBER_PREFIX_REGEX = Regex("""^\s*(?:\d+[.):\-]\s*|[-*•]\s*)""")

    private val LEADING_EN_FILLERS = listOf(
        "could you please", "would you please", "can you please",
        "i would like you to", "i want you to", "i need you to",
        "explain to me how", "explain to me", "explain how to", "explain how", "explain why", "explain what", "explain",
        "tell me about", "tell me how to", "tell me how", "tell me",
        "show me how to", "show me how", "show me",
        "help me to", "help me with", "help me",
        "good morning", "good evening", "hi there", "hey there",
        "i want to", "i need to",
        "can you", "could you", "would you", "will you",
        "what is the", "what is", "what are",
        "how do i", "how can i", "how does", "how do", "how to",
        "give me", "write me", "write a", "write an", "write",
        "create a", "create an", "make a", "make an",
        "please", "pls", "hello", "hi", "hey"
    ).sortedByDescending { it.length }

    private val LEADING_AR_FILLERS = listOf(
        "السلام عليكم ورحمة الله وبركاته",
        "السلام عليكم",
        "أهلاً بك", "اهلا بك", "أهلاً", "اهلا", "مرحباً", "مرحبا", "ازيك", "إزيك",
        "لو سمحت", "من فضلك", "بعد إذنك", "بعد اذنك",
        "ممكن تساعدني في", "ممكن تشرحلي", "ممكن تشرح لي", "ممكن تكتبلي", "ممكن تكتب لي", "ممكن",
        "عايز أعرف", "عايز اعرف", "عايزك", "عايز", "أريد أن", "اريد ان", "أريد", "اريد",
        "ساعدني في", "ساعدني",
        "اشرح لي", "اشرحلي", "اكتب لي", "اكتبلي", "قولي", "قل لي", "اعمل لي", "اعملي"
    ).sortedByDescending { it.length }

    private val GENERIC_PROMPTS = setOf(
        "hi", "hello", "hey", "help", "test", "testing", "ok", "thanks", "thank you",
        "explain", "explain this", "summarize", "summarize this", "translate", "translate this",
        "fix this", "check this", "read this", "what is this", "analyze this",
        "مرحبا", "مرحباً", "اهلا", "أهلاً", "السلام عليكم", "مساعدة", "تجربة", "شكرا", "شكراً",
        "اشرح", "اشرح هذا", "اشرحلي ده", "اشرح ده", "لخص", "لخص هذا", "لخص ده", "ترجم", "ترجم هذا", "ترجم ده"
    )

    private val ASSISTANT_OPENER_REGEX = Regex(
        """^(?:sure|certainly|of course|absolutely|great question|here(?:'s| is| are)|happy to help|let(?:'s| me)|okay|ok|بالتأكيد|بالطبع|أكيد|حسناً|حسنا|تفضل|إليك|اليك|بكل سرور)[!:,.\-،؛\s]*""",
        RegexOption.IGNORE_CASE
    )

    /**
     * Quick clean title derived immediately from the user's first prompt before the reply arrives.
     */
    fun draftTitle(
        userPrompt: String,
        attachmentName: String? = null,
        fallback: String = "New chat"
    ): String {
        val cleaned = extractTopicFromPrompt(userPrompt)
        if (cleaned.isNotBlank() && !isGenericPrompt(userPrompt, cleaned)) {
            return formatFinalTitle(cleaned)
        }
        val attTitle = cleanAttachmentTitle(attachmentName)
        if (attTitle.isNotBlank()) return attTitle
        if (cleaned.isNotBlank()) return formatFinalTitle(cleaned)
        return fallback
    }

    /**
     * Generates a short, meaningful title after the first user + assistant exchange.
     */
    fun generateTitle(
        userPrompt: String,
        assistantReply: String,
        attachmentName: String? = null,
        fallback: String = "New chat"
    ): String {
        val promptTopic = extractTopicFromPrompt(userPrompt)
        val promptIsGeneric = isGenericPrompt(userPrompt, promptTopic)

        // When user prompt is vague, greeting-only, or attachment-only, pull topic from assistant reply
        if (promptTopic.isBlank() || promptIsGeneric) {
            val replyTopic = extractTopicFromReply(assistantReply)
            if (replyTopic.isNotBlank()) {
                return formatFinalTitle(replyTopic)
            }
            val attTitle = cleanAttachmentTitle(attachmentName)
            if (attTitle.isNotBlank()) return attTitle
        }

        if (promptTopic.isNotBlank()) {
            return formatFinalTitle(promptTopic)
        }

        val replyFallback = extractTopicFromReply(assistantReply)
        if (replyFallback.isNotBlank()) {
            return formatFinalTitle(replyFallback)
        }

        return cleanAttachmentTitle(attachmentName).ifBlank { fallback }
    }

    private fun extractTopicFromPrompt(raw: String): String {
        if (raw.isBlank()) return ""
        val noCode = CODE_FENCE_REGEX.replace(raw, " ")
        val noUrls = URL_REGEX.replace(noCode, " ")
        val plain = MarkdownPlainText.toPlainPreview(noUrls, maxLen = 600)
        val firstChunk = plain
            .lineSequence()
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() }
            .orEmpty()
        var text = NUMBER_PREFIX_REGEX.replace(firstChunk, "").trim()

        // Strip up to 5 layered conversational fillers ("Hi! Could you please explain how...")
        repeat(5) {
            val stripped = stripOneLeadingFiller(text)
            if (stripped == text) return@repeat
            text = stripped
        }

        // Take first clause/sentence if the prompt is long
        val sentence = text.split(Regex("""[.!?\n؟؛]"""))
            .map { it.trim() }
            .firstOrNull { it.length >= 4 }
            ?: text

        return sentence.trim('"', '\'', '“', '”', '«', '»', ':', '-', '—', ',', '،', '?', '؟', '!', '.', ' ')
    }

    private fun extractTopicFromReply(reply: String): String {
        if (reply.isBlank()) return ""
        val noCode = CODE_FENCE_REGEX.replace(reply, " ")

        // 1. Prefer a clean Markdown heading if present near the top of the reply
        val heading = HEADING_REGEX.find(noCode.take(1200))?.groupValues?.getOrNull(1)?.trim()
        if (!heading.isNullOrBlank()) {
            val cleanHeading = MarkdownPlainText.toPlainPreview(URL_REGEX.replace(heading, " "), maxLen = 200)
                .let { NUMBER_PREFIX_REGEX.replace(it, "") }
                .trim('"', '\'', '“', '”', '«', '»', ':', '-', '—', ',', '،', '?', '؟', '!', '.', ' ')
            if (cleanHeading.length >= 3 && !isGenericPrompt(cleanHeading, cleanHeading)) {
                return cleanHeading
            }
        }

        // 2. Otherwise inspect the first meaningful non-filler line/sentence
        val plain = MarkdownPlainText.toPlainPreview(URL_REGEX.replace(noCode, " "), maxLen = 600)
        val firstSentence = plain
            .split(Regex("""[\n.!?؟؛]"""))
            .map { ASSISTANT_OPENER_REGEX.replace(it.trim(), "").trim() }
            .map { NUMBER_PREFIX_REGEX.replace(it, "").trim() }
            .firstOrNull { it.length >= 4 && !isGenericPrompt(it, it) }
            .orEmpty()

        return firstSentence.trim('"', '\'', '“', '”', '«', '»', ':', '-', '—', ',', '،', '?', '؟', '!', '.', ' ')
    }

    private fun stripOneLeadingFiller(input: String): String {
        val trimmed = input.trimStart(' ', ',', '،', '!', '?', '؟', '.', ':', '-', '—')
        val lower = trimmed.lowercase()
        for (filler in LEADING_EN_FILLERS) {
            if (lower.startsWith(filler)) {
                val after = trimmed.substring(filler.length)
                if (after.isEmpty() || !after[0].isLetterOrDigit()) {
                    return after.trimStart(' ', ',', '!', '?', '.', ':', '-', '—')
                }
            }
        }
        for (filler in LEADING_AR_FILLERS) {
            if (trimmed.startsWith(filler)) {
                val after = trimmed.substring(filler.length)
                if (after.isEmpty() || after[0].isWhitespace() || after[0] in setOf('،', '!', '؟', '.', ':', '-', '—')) {
                    return after.trimStart(' ', '،', '!', '؟', '.', ':', '-', '—')
                }
            }
        }
        return trimmed
    }

    private fun isGenericPrompt(rawPrompt: String, cleanedPrompt: String): Boolean {
        val rawNorm = rawPrompt.trim().lowercase().trim('!', '?', '؟', '.', ',', '،', ' ')
        val cleanNorm = cleanedPrompt.trim().lowercase().trim('!', '?', '؟', '.', ',', '،', ' ')
        if (cleanNorm.length < 3) return true
        return rawNorm in GENERIC_PROMPTS || cleanNorm in GENERIC_PROMPTS
    }

    private fun cleanAttachmentTitle(attachmentName: String?): String {
        val name = attachmentName?.trim().orEmpty()
        if (name.isEmpty()) return ""
        val withoutExt = name.substringBeforeLast('.').ifBlank { name }
            .replace('_', ' ')
            .replace('-', ' ')
            .replace(Regex("""\s+"""), " ")
            .trim()
        return formatFinalTitle(withoutExt)
    }

    private fun formatFinalTitle(raw: String): String {
        val collapsed = raw.replace(Regex("""\s+"""), " ").trim()
        if (collapsed.isEmpty()) return ""

        val words = collapsed.split(' ').filter { it.isNotBlank() }
        val limitedWords = if (words.size > MAX_TITLE_WORDS) {
            words.take(MAX_TITLE_WORDS).joinToString(" ")
        } else {
            collapsed
        }

        val bounded = if (limitedWords.length <= MAX_TITLE_CHARS) {
            limitedWords
        } else {
            val cut = limitedWords.take(MAX_TITLE_CHARS)
            val lastSpace = cut.lastIndexOf(' ')
            val cleanCut = if (lastSpace >= MAX_TITLE_CHARS / 2) cut.substring(0, lastSpace) else cut
            cleanCut.trimEnd(' ', ',', '،', '-', '—', ':') + "…"
        }

        val firstChar = bounded.firstOrNull() ?: return ""
        return if (firstChar in 'a'..'z') {
            firstChar.uppercaseChar() + bounded.substring(1)
        } else {
            bounded
        }
    }
}

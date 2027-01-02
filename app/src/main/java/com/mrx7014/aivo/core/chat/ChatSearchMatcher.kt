package com.mrx7014.aivo.core.chat

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import com.mrx7014.aivo.domain.model.ChatMessage

data class ChatSearchHit(
    val messageIndex: Int,
    val messageId: String,
    val occurrenceInMessage: Int
)

/**
 * Finds all case-insensitive substring hits inside a chat and applies visual highlights to
 * Compose [AnnotatedString]s.
 */
object ChatSearchMatcher {

    fun findHits(messages: List<ChatMessage>, query: String): List<ChatSearchHit> {
        val clean = query.trim()
        if (clean.isEmpty()) return emptyList()
        val hits = mutableListOf<ChatSearchHit>()
        messages.forEachIndexed { msgIdx, msg ->
            val text = msg.content
            if (text.isEmpty()) return@forEachIndexed
            var start = 0
            var occ = 0
            while (start < text.length) {
                val found = text.indexOf(clean, startIndex = start, ignoreCase = true)
                if (found < 0) break
                hits.add(
                    ChatSearchHit(
                        messageIndex = msgIdx,
                        messageId = msg.id,
                        occurrenceInMessage = occ
                    )
                )
                occ++
                start = found + clean.length
            }
        }
        return hits
    }

    fun highlightAnnotatedString(
        source: AnnotatedString,
        query: String,
        highlightBg: Color,
        highlightFg: Color
    ): AnnotatedString {
        val clean = query.trim()
        if (clean.isEmpty() || source.text.isEmpty()) return source
        val raw = source.text
        val firstMatch = raw.indexOf(clean, startIndex = 0, ignoreCase = true)
        if (firstMatch < 0) return source

        return buildAnnotatedString {
            append(source)
            var idx = firstMatch
            while (idx >= 0 && idx < raw.length) {
                val end = (idx + clean.length).coerceAtMost(raw.length)
                addStyle(
                    style = SpanStyle(
                        background = highlightBg,
                        color = highlightFg,
                        fontWeight = FontWeight.Bold
                    ),
                    start = idx,
                    end = end
                )
                idx = raw.indexOf(clean, startIndex = end, ignoreCase = true)
            }
        }
    }
}

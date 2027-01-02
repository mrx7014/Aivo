package com.mrx7014.aivo.core.preferences

import com.mrx7014.aivo.domain.model.AttachmentType
import com.mrx7014.aivo.domain.model.MessageAttachment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatDraftStoreTest {

    @Test
    fun draftsStayIsolatedPerChatIncludingAttachmentsAndScrollPosition() {
        val store = ChatDraftStore(dataStore = null)
        val attA = MessageAttachment(
            id = "att-a",
            type = AttachmentType.FILE,
            displayName = "spec.txt",
            mimeType = "text/plain",
            sizeBytes = 128
        )
        val attB = MessageAttachment(
            id = "att-b",
            type = AttachmentType.IMAGE,
            displayName = "photo.png",
            mimeType = "image/png",
            sizeBytes = 4096
        )

        store.updateText("chat-1", "Draft for chat one")
        store.addAttachments("chat-1", listOf(attA))
        store.saveScrollPosition("chat-1", ChatScrollPosition(firstVisibleItemIndex = 7, firstVisibleItemScrollOffset = 42, autoFollow = false))

        store.updateText("chat-2", "Draft for chat two")
        store.addAttachments("chat-2", listOf(attB))
        store.saveScrollPosition("chat-2", ChatScrollPosition(firstVisibleItemIndex = 2, firstVisibleItemScrollOffset = 10, autoFollow = true))

        assertEquals("Draft for chat one", store.getDraft("chat-1").text)
        assertEquals(listOf(attA), store.getDraft("chat-1").attachments)
        assertEquals(7, store.getScrollPosition("chat-1")?.firstVisibleItemIndex)
        assertEquals(false, store.getScrollPosition("chat-1")?.autoFollow)

        assertEquals("Draft for chat two", store.getDraft("chat-2").text)
        assertEquals(listOf(attB), store.getDraft("chat-2").attachments)

        store.clearDraft("chat-1")
        assertTrue(store.getDraft("chat-1").isEmpty)
        assertEquals("Draft for chat two", store.getDraft("chat-2").text)
    }

    @Test
    fun privateGhostDraftLivesInMemoryOnlyAndClearsIndependently() {
        val store = ChatDraftStore(dataStore = null)
        val normalKey = ChatDraftStore.keyFor(conversationId = "conv-42", isGhost = false, isUncensored = false)
        val ghostKey = ChatDraftStore.keyFor(conversationId = "conv-42", isGhost = true, isUncensored = false)

        assertTrue(ChatDraftStore.isPrivateKey(ghostKey))
        store.updateText(normalKey, "Normal unsent reply")
        store.saveScrollPosition(normalKey, ChatScrollPosition(firstVisibleItemIndex = 12, firstVisibleItemScrollOffset = 88, autoFollow = false))

        store.updateText(ghostKey, "Secret private draft")
        store.saveScrollPosition(ghostKey, ChatScrollPosition(firstVisibleItemIndex = 1, firstVisibleItemScrollOffset = 5, autoFollow = true))

        // Leaving Private clears ghost session without touching normal chat draft or scroll position
        store.clearGhostSession()

        assertTrue(store.getDraft(ghostKey).isEmpty)
        assertNull(store.getScrollPosition(ghostKey))
        assertEquals("Normal unsent reply", store.getDraft(normalKey).text)
        assertEquals(12, store.getScrollPosition(normalKey)?.firstVisibleItemIndex)
        assertEquals(88, store.getScrollPosition(normalKey)?.firstVisibleItemScrollOffset)
    }
}

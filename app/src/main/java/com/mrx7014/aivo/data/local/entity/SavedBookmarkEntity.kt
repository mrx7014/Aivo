package com.mrx7014.aivo.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "saved_bookmarks",
    indices = [
        Index(value = ["conversationId"]),
        Index(value = ["messageId"]),
        Index(value = ["createdAt"])
    ]
)
data class SavedBookmarkEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val conversationTitle: String,
    val messageId: String,
    val kind: String, // "REPLY" or "CODE_BLOCK"
    val title: String,
    val content: String,
    val codeLanguage: String = "",
    val modelId: String? = null,
    val providerName: String? = null,
    val createdAt: Long
)

package com.mrx7014.aivo.data.local.entity

import androidx.room.Entity
import androidx.room.Index

/**
 * Daily aggregate usage record per provider and model.
 * Stores strictly local counts (requests and exact API vs estimated input/output tokens)
 * with zero message content so even Private/Ghost chats can be counted privately.
 */
@Entity(
    tableName = "usage_records",
    primaryKeys = ["dateKey", "providerId", "modelId"],
    indices = [
        Index(value = ["dateKey"]),
        Index(value = ["providerId"])
    ]
)
data class UsageRecordEntity(
    /** Local calendar date in `YYYY-MM-DD` format. */
    val dateKey: String,
    val providerId: String,
    val modelId: String,
    val providerName: String,
    val requestCount: Int = 0,
    val reportedRequestCount: Int = 0,
    val estimatedRequestCount: Int = 0,
    val inputTokens: Long = 0L,
    val outputTokens: Long = 0L,
    val estimatedInputTokens: Long = 0L,
    val estimatedOutputTokens: Long = 0L,
    val updatedAt: Long = System.currentTimeMillis()
)

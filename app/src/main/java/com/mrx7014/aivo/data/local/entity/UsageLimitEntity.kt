package com.mrx7014.aivo.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Stores live API rate-limit header snapshots and optional user-configured daily limits per provider.
 * Never hardcodes provider quotas since free tiers differ and change frequently.
 */
@Entity(tableName = "usage_limits")
data class UsageLimitEntity(
    @PrimaryKey
    val providerId: String,
    val providerName: String,
    val headerRequestsLimit: Int? = null,
    val headerRequestsRemaining: Int? = null,
    val headerTokensLimit: Long? = null,
    val headerTokensRemaining: Long? = null,
    val headerResetText: String? = null,
    val headerUpdatedAt: Long? = null,
    val userDailyRequestLimit: Int? = null,
    val userDailyTokenLimit: Long? = null
)

package com.mrx7014.aivo.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.mrx7014.aivo.data.local.entity.UsageLimitEntity
import com.mrx7014.aivo.data.local.entity.UsageRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UsageDao {

    @Query("SELECT * FROM usage_records WHERE dateKey >= :sinceDateKey ORDER BY dateKey DESC, updatedAt DESC")
    fun observeRecordsSince(sinceDateKey: String): Flow<List<UsageRecordEntity>>

    @Query("SELECT * FROM usage_records ORDER BY dateKey DESC, updatedAt DESC")
    suspend fun getAllRecords(): List<UsageRecordEntity>

    @Query(
        "SELECT * FROM usage_records WHERE dateKey = :dateKey AND providerId = :providerId AND modelId = :modelId LIMIT 1"
    )
    suspend fun getRecord(dateKey: String, providerId: String, modelId: String): UsageRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecord(record: UsageRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecords(records: List<UsageRecordEntity>)

    @Query("DELETE FROM usage_records")
    suspend fun deleteAllRecords()

    @Query("SELECT * FROM usage_limits ORDER BY providerName ASC")
    fun observeAllLimits(): Flow<List<UsageLimitEntity>>

    @Query("SELECT * FROM usage_limits")
    suspend fun getAllLimits(): List<UsageLimitEntity>

    @Query("SELECT * FROM usage_limits WHERE providerId = :providerId LIMIT 1")
    suspend fun getLimit(providerId: String): UsageLimitEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLimit(limit: UsageLimitEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLimits(limits: List<UsageLimitEntity>)
}

package com.mrx7014.aivo.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.mrx7014.aivo.data.local.entity.SavedBookmarkEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedBookmarkDao {
    @Query("SELECT * FROM saved_bookmarks ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<SavedBookmarkEntity>>

    @Query("SELECT * FROM saved_bookmarks ORDER BY createdAt DESC")
    suspend fun getAll(): List<SavedBookmarkEntity>

    @Query("SELECT * FROM saved_bookmarks WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SavedBookmarkEntity?

    @Query("SELECT * FROM saved_bookmarks WHERE messageId = :messageId AND kind = 'REPLY' LIMIT 1")
    suspend fun getReplyBookmark(messageId: String): SavedBookmarkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SavedBookmarkEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<SavedBookmarkEntity>)

    @Query("DELETE FROM saved_bookmarks WHERE id = :id")
    suspend fun deleteById(id: String)
}

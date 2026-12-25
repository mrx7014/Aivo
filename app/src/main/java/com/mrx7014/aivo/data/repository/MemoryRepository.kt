package com.mrx7014.aivo.data.repository

import com.mrx7014.aivo.data.local.dao.MemoryDao
import com.mrx7014.aivo.data.local.entity.MemoryEntity
import com.mrx7014.aivo.domain.model.MemoryEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Local memory storage. Memories are only saved after explicit user creation or approval.
 */
@Singleton
class MemoryRepository @Inject constructor(
    private val memoryDao: MemoryDao
) {
    fun observeMemories(): Flow<List<MemoryEntry>> =
        memoryDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun getEnabledMemories(): List<MemoryEntry> =
        memoryDao.getEnabled().map { it.toDomain() }

    suspend fun saveMemory(
        id: String? = null,
        content: String,
        category: String = "",
        isEnabled: Boolean = true
    ): MemoryEntry {
        val now = System.currentTimeMillis()
        val existing = if (id != null) {
            memoryDao.getEnabled().firstOrNull { it.id == id }
        } else null
        val entity = MemoryEntity(
            id = id ?: UUID.randomUUID().toString(),
            content = content.trim(),
            category = category.trim(),
            isEnabled = isEnabled,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        memoryDao.upsert(entity)
        return entity.toDomain()
    }

    suspend fun setEnabled(entry: MemoryEntry, enabled: Boolean) {
        memoryDao.upsert(
            MemoryEntity(
                id = entry.id,
                content = entry.content,
                category = entry.category,
                isEnabled = enabled,
                createdAt = entry.createdAt,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteMemory(id: String) {
        memoryDao.deleteById(id)
    }

    private fun MemoryEntity.toDomain(): MemoryEntry = MemoryEntry(
        id = id,
        content = content,
        category = category,
        isEnabled = isEnabled,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

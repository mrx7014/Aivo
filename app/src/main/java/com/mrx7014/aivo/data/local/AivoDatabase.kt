package com.mrx7014.aivo.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.mrx7014.aivo.data.local.dao.ConversationDao
import com.mrx7014.aivo.data.local.dao.FavoriteModelDao
import com.mrx7014.aivo.data.local.dao.MemoryDao
import com.mrx7014.aivo.data.local.dao.MessageDao
import com.mrx7014.aivo.data.local.dao.PersonaDao
import com.mrx7014.aivo.data.local.dao.ProviderDao
import com.mrx7014.aivo.data.local.entity.ConversationEntity
import com.mrx7014.aivo.data.local.entity.FavoriteModelEntity
import com.mrx7014.aivo.data.local.entity.MemoryEntity
import com.mrx7014.aivo.data.local.entity.MessageEntity
import com.mrx7014.aivo.data.local.entity.PersonaEntity
import com.mrx7014.aivo.data.local.entity.ProviderEntity

@Database(
    entities = [
        ProviderEntity::class,
        ConversationEntity::class,
        MessageEntity::class,
        FavoriteModelEntity::class,
        PersonaEntity::class,
        MemoryEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class AivoDatabase : RoomDatabase() {
    abstract fun providerDao(): ProviderDao
    abstract fun conversationDao(): ConversationDao
    abstract fun messageDao(): MessageDao
    abstract fun favoriteModelDao(): FavoriteModelDao
    abstract fun personaDao(): PersonaDao
    abstract fun memoryDao(): MemoryDao
}

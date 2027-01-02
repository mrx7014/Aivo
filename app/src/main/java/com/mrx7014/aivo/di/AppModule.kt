package com.mrx7014.aivo.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import com.mrx7014.aivo.core.crypto.AndroidKeystoreCipher
import com.mrx7014.aivo.core.crypto.SecretCipher
import com.mrx7014.aivo.data.local.AivoDatabase
import com.mrx7014.aivo.data.local.dao.ArenaVoteDao
import com.mrx7014.aivo.data.local.dao.ConversationDao
import com.mrx7014.aivo.data.local.dao.FavoriteModelDao
import com.mrx7014.aivo.data.local.dao.FolderDao
import com.mrx7014.aivo.data.local.dao.MemoryDao
import com.mrx7014.aivo.data.local.dao.MessageDao
import com.mrx7014.aivo.data.local.dao.PersonaDao
import com.mrx7014.aivo.data.local.dao.ProviderDao
import com.mrx7014.aivo.data.local.dao.SpaceDao
import com.mrx7014.aivo.data.local.dao.UsageDao
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

private val Context.aivoDataStore: DataStore<Preferences> by preferencesDataStore(name = "aivo_settings")

@Module
@InstallIn(SingletonComponent::class)
abstract class CryptoModule {
    @Binds
    @Singleton
    abstract fun bindSecretCipher(impl: AndroidKeystoreCipher): SecretCipher
}

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
        explicitNulls = false
        prettyPrint = true
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    @Provides
    @Singleton
    fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        context.aivoDataStore

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AivoDatabase =
        Room.databaseBuilder(context, AivoDatabase::class.java, "aivo.db")
            .addMigrations(
                AivoDatabase.MIGRATION_1_2,
                AivoDatabase.MIGRATION_2_3,
                AivoDatabase.MIGRATION_3_4,
                AivoDatabase.MIGRATION_4_5,
                AivoDatabase.MIGRATION_5_6,
                AivoDatabase.MIGRATION_6_7,
                AivoDatabase.MIGRATION_7_8,
                AivoDatabase.MIGRATION_8_9,
                AivoDatabase.MIGRATION_9_10,
                AivoDatabase.MIGRATION_10_11,
                AivoDatabase.MIGRATION_11_12
            )
            .build()

    @Provides
    fun provideFolderDao(db: AivoDatabase): FolderDao = db.folderDao()

    @Provides
    fun provideProviderDao(db: AivoDatabase): ProviderDao = db.providerDao()

    @Provides
    fun provideConversationDao(db: AivoDatabase): ConversationDao = db.conversationDao()

    @Provides
    fun provideMessageDao(db: AivoDatabase): MessageDao = db.messageDao()

    @Provides
    fun provideFavoriteModelDao(db: AivoDatabase): FavoriteModelDao = db.favoriteModelDao()

    @Provides
    fun providePersonaDao(db: AivoDatabase): PersonaDao = db.personaDao()

    @Provides
    fun provideMemoryDao(db: AivoDatabase): MemoryDao = db.memoryDao()

    @Provides
    fun provideSpaceDao(db: AivoDatabase): SpaceDao = db.spaceDao()

    @Provides
    fun provideArenaVoteDao(db: AivoDatabase): ArenaVoteDao = db.arenaVoteDao()

    @Provides
    fun provideUsageDao(db: AivoDatabase): UsageDao = db.usageDao()

    @Provides
    fun provideSavedBookmarkDao(db: AivoDatabase): com.mrx7014.aivo.data.local.dao.SavedBookmarkDao =
        db.savedBookmarkDao()
}

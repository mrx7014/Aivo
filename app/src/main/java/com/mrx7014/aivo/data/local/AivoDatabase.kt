package com.mrx7014.aivo.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.mrx7014.aivo.data.local.dao.ArenaVoteDao
import com.mrx7014.aivo.data.local.dao.ConversationDao
import com.mrx7014.aivo.data.local.dao.FavoriteModelDao
import com.mrx7014.aivo.data.local.dao.FolderDao
import com.mrx7014.aivo.data.local.dao.MemoryDao
import com.mrx7014.aivo.data.local.dao.MessageDao
import com.mrx7014.aivo.data.local.dao.PersonaDao
import com.mrx7014.aivo.data.local.dao.ProviderDao
import com.mrx7014.aivo.data.local.dao.SavedBookmarkDao
import com.mrx7014.aivo.data.local.dao.SpaceDao
import com.mrx7014.aivo.data.local.dao.UsageDao
import com.mrx7014.aivo.data.local.entity.ArenaVoteEntity
import com.mrx7014.aivo.data.local.entity.ConversationEntity
import com.mrx7014.aivo.data.local.entity.FavoriteModelEntity
import com.mrx7014.aivo.data.local.entity.FolderEntity
import com.mrx7014.aivo.data.local.entity.MemoryEntity
import com.mrx7014.aivo.data.local.entity.MessageEntity
import com.mrx7014.aivo.data.local.entity.PersonaEntity
import com.mrx7014.aivo.data.local.entity.ProviderEntity
import com.mrx7014.aivo.data.local.entity.SavedBookmarkEntity
import com.mrx7014.aivo.data.local.entity.SpaceEntity
import com.mrx7014.aivo.data.local.entity.UsageLimitEntity
import com.mrx7014.aivo.data.local.entity.UsageRecordEntity

@Database(
    entities = [
        FolderEntity::class,
        ProviderEntity::class,
        ConversationEntity::class,
        MessageEntity::class,
        FavoriteModelEntity::class,
        PersonaEntity::class,
        MemoryEntity::class,
        SpaceEntity::class,
        ArenaVoteEntity::class,
        UsageRecordEntity::class,
        UsageLimitEntity::class,
        SavedBookmarkEntity::class
    ],
    version = 12,
    exportSchema = true
)
abstract class AivoDatabase : RoomDatabase() {
    abstract fun folderDao(): FolderDao
    abstract fun providerDao(): ProviderDao
    abstract fun conversationDao(): ConversationDao
    abstract fun messageDao(): MessageDao
    abstract fun favoriteModelDao(): FavoriteModelDao
    abstract fun personaDao(): PersonaDao
    abstract fun memoryDao(): MemoryDao
    abstract fun spaceDao(): SpaceDao
    abstract fun arenaVoteDao(): ArenaVoteDao
    abstract fun usageDao(): UsageDao
    abstract fun savedBookmarkDao(): SavedBookmarkDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE conversations ADD COLUMN isUncensored INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `folders` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `colorHex` INTEGER NOT NULL,
                        `isUncensored` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("ALTER TABLE conversations ADD COLUMN folderId TEXT")
                db.execSQL("ALTER TABLE messages ADD COLUMN tokenCount INTEGER")
                db.execSQL("ALTER TABLE messages ADD COLUMN tokensPerSecond REAL")
                db.execSQL("ALTER TABLE messages ADD COLUMN branchGroupId TEXT")
                db.execSQL("ALTER TABLE messages ADD COLUMN branchIndex INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE messages ADD COLUMN isSelectedBranch INTEGER NOT NULL DEFAULT 1")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE messages ADD COLUMN searchSourcesJson TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE messages ADD COLUMN isInterrupted INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE conversations ADD COLUMN lastModelProviderName TEXT")
                db.execSQL(
                    """
                    UPDATE conversations
                    SET modelId = COALESCE(
                        (
                            SELECT m.modelId FROM messages m
                            WHERE m.conversationId = conversations.id
                              AND m.role = 'ASSISTANT'
                              AND m.isSelectedBranch = 1
                              AND m.isError = 0
                              AND m.modelId IS NOT NULL
                              AND TRIM(m.modelId) != ''
                            ORDER BY m.createdAt DESC
                            LIMIT 1
                        ),
                        modelId
                    ),
                    lastModelProviderName = COALESCE(
                        (
                            SELECT m.providerName FROM messages m
                            WHERE m.conversationId = conversations.id
                              AND m.role = 'ASSISTANT'
                              AND m.isSelectedBranch = 1
                              AND m.isError = 0
                              AND m.providerName IS NOT NULL
                              AND TRIM(m.providerName) != ''
                            ORDER BY m.createdAt DESC
                            LIMIT 1
                        ),
                        (
                            SELECT p.name FROM providers p
                            WHERE p.id = conversations.providerId
                            LIMIT 1
                        )
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `spaces` (
                        `id` TEXT NOT NULL,
                        `repoId` TEXT NOT NULL,
                        `directUrl` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `emoji` TEXT NOT NULL DEFAULT '',
                        `sdk` TEXT NOT NULL DEFAULT '',
                        `mode` TEXT NOT NULL DEFAULT 'WEBVIEW',
                        `userForcedWebView` INTEGER NOT NULL DEFAULT 0,
                        `gradioEndpoint` TEXT,
                        `gradioApiPrefix` TEXT,
                        `gradioInputSchemaJson` TEXT,
                        `openaiModelId` TEXT,
                        `encryptedApiKey` TEXT NOT NULL DEFAULT '',
                        `pinned` INTEGER NOT NULL DEFAULT 0,
                        `supportsAttachments` INTEGER NOT NULL DEFAULT 0,
                        `supportsThinking` INTEGER NOT NULL DEFAULT 0,
                        `supportsSearch` INTEGER NOT NULL DEFAULT 0,
                        `lastUrl` TEXT,
                        `lastScrollY` INTEGER NOT NULL DEFAULT 0,
                        `hasShownPrivacyNotice` INTEGER NOT NULL DEFAULT 0,
                        `createdAt` INTEGER NOT NULL,
                        `lastCheckedAt` INTEGER,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_spaces_repoId` ON `spaces` (`repoId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_spaces_directUrl` ON `spaces` (`directUrl`)")
                db.execSQL("ALTER TABLE conversations ADD COLUMN conversationType TEXT NOT NULL DEFAULT 'API'")
                db.execSQL("ALTER TABLE conversations ADD COLUMN spaceId TEXT")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `arena_votes` (
                        `roundKey` TEXT NOT NULL,
                        `leftProviderId` TEXT NOT NULL,
                        `leftProviderName` TEXT NOT NULL,
                        `leftModelId` TEXT NOT NULL,
                        `rightProviderId` TEXT NOT NULL,
                        `rightProviderName` TEXT NOT NULL,
                        `rightModelId` TEXT NOT NULL,
                        `choice` TEXT NOT NULL,
                        `leftLatencyMs` INTEGER,
                        `rightLatencyMs` INTEGER,
                        `leftTokensPerSecond` REAL,
                        `rightTokensPerSecond` REAL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`roundKey`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_arena_votes_createdAt` ON `arena_votes` (`createdAt`)")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE messages ADD COLUMN isGeminiGrounded INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE messages ADD COLUMN groundingExpiresAt INTEGER")
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `usage_records` (
                        `dateKey` TEXT NOT NULL,
                        `providerId` TEXT NOT NULL,
                        `modelId` TEXT NOT NULL,
                        `providerName` TEXT NOT NULL,
                        `requestCount` INTEGER NOT NULL,
                        `reportedRequestCount` INTEGER NOT NULL,
                        `estimatedRequestCount` INTEGER NOT NULL,
                        `inputTokens` INTEGER NOT NULL,
                        `outputTokens` INTEGER NOT NULL,
                        `estimatedInputTokens` INTEGER NOT NULL,
                        `estimatedOutputTokens` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`dateKey`, `providerId`, `modelId`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_usage_records_dateKey` ON `usage_records` (`dateKey`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_usage_records_providerId` ON `usage_records` (`providerId`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `usage_limits` (
                        `providerId` TEXT NOT NULL,
                        `providerName` TEXT NOT NULL,
                        `headerRequestsLimit` INTEGER,
                        `headerRequestsRemaining` INTEGER,
                        `headerTokensLimit` INTEGER,
                        `headerTokensRemaining` INTEGER,
                        `headerResetText` TEXT,
                        `headerUpdatedAt` INTEGER,
                        `userDailyRequestLimit` INTEGER,
                        `userDailyTokenLimit` INTEGER,
                        PRIMARY KEY(`providerId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `saved_bookmarks` (
                        `id` TEXT NOT NULL,
                        `conversationId` TEXT NOT NULL,
                        `conversationTitle` TEXT NOT NULL,
                        `messageId` TEXT NOT NULL,
                        `kind` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `codeLanguage` TEXT NOT NULL DEFAULT '',
                        `modelId` TEXT,
                        `providerName` TEXT,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_saved_bookmarks_conversationId` ON `saved_bookmarks` (`conversationId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_saved_bookmarks_messageId` ON `saved_bookmarks` (`messageId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_saved_bookmarks_createdAt` ON `saved_bookmarks` (`createdAt`)")
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE personas ADD COLUMN preferredProviderId TEXT")
                db.execSQL("ALTER TABLE personas ADD COLUMN preferredModelId TEXT")
            }
        }

        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE messages ADD COLUMN isTruncated INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE messages ADD COLUMN isPendingOffline INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE messages ADD COLUMN isPinned INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE folders ADD COLUMN systemPrompt TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE folders ADD COLUMN defaultProviderId TEXT")
                db.execSQL("ALTER TABLE folders ADD COLUMN defaultModelId TEXT")
                db.execSQL("ALTER TABLE providers ADD COLUMN namedApiKeysJson TEXT NOT NULL DEFAULT '[]'")
            }
        }
    }
}

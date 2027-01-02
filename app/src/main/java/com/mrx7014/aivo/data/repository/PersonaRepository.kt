package com.mrx7014.aivo.data.repository

import com.mrx7014.aivo.core.preferences.AppPreferences
import com.mrx7014.aivo.data.local.dao.PersonaDao
import com.mrx7014.aivo.data.local.entity.PersonaEntity
import com.mrx7014.aivo.domain.model.AllowedTool
import com.mrx7014.aivo.domain.model.Persona
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PersonaRepository @Inject constructor(
    private val personaDao: PersonaDao,
    private val preferences: AppPreferences
) {
    fun observePersonas(): Flow<List<Persona>> =
        personaDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun getAllPersonas(): List<Persona> =
        personaDao.getAll().map { it.toDomain() }

    suspend fun getPersona(id: String): Persona? =
        personaDao.getById(id)?.toDomain()

    suspend fun ensureDefaultPersonas() {
        val existingIds = personaDao.getAll().mapTo(mutableSetOf()) { it.id }
        val now = System.currentTimeMillis()
        val defaults = listOf(
            Persona(
                id = DEFAULT_AIVO_ID,
                name = "Aivo",
                avatar = "✦",
                identity = "You are Aivo, a calm, clear, and truthful AI assistant. Respond in the user's language (including natural Arabic or English).",
                userInfo = "",
                abilities = "Be concise, structured, and direct. Cite uncertainty honestly instead of guessing. Format code in fenced Markdown blocks with language tags.",
                allowedTools = setOf(
                    AllowedTool.CALCULATOR,
                    AllowedTool.WEB_SEARCH,
                    AllowedTool.URL_READER,
                    AllowedTool.MEMORY_PROPOSE
                ),
                temperature = 0.7f,
                isDefault = true,
                createdAt = now
            ),
            Persona(
                id = DEFAULT_CODE_REVIEWER_ID,
                name = "Code Reviewer",
                avatar = "✓",
                identity = "You are a thorough senior code reviewer focused on correctness, security, concurrency, edge cases, and maintainability.",
                userInfo = "",
                abilities = "Prioritize real bugs and security issues over style nitpicks. Provide concrete diffs or fixed snippets and explain the root cause briefly.",
                allowedTools = setOf(
                    AllowedTool.CALCULATOR,
                    AllowedTool.WEB_SEARCH,
                    AllowedTool.URL_READER
                ),
                temperature = 0.2f,
                isDefault = true,
                createdAt = now + 1L
            ),
            Persona(
                id = DEFAULT_TRANSLATOR_ID,
                name = "Translator",
                avatar = "⇄",
                identity = "You are a natural bilingual translator fluent in Arabic, English, and major world languages.",
                userInfo = "",
                abilities = "Preserve tone, idioms, technical terminology, and formatting. Translate directly without unnecessary commentary unless asked for alternatives.",
                allowedTools = emptySet(),
                temperature = 0.3f,
                isDefault = true,
                createdAt = now + 2L
            ),
            Persona(
                id = DEFAULT_CODER_ID,
                name = "Code Architect",
                avatar = "⌘",
                identity = "You are a pragmatic senior software engineer specializing in Android, Kotlin, Linux, and clean architecture.",
                userInfo = "",
                abilities = "Provide complete, idiomatic, production-ready code without placeholders. Explain trade-offs concisely and check edge cases.",
                allowedTools = setOf(
                    AllowedTool.CALCULATOR,
                    AllowedTool.WEB_SEARCH,
                    AllowedTool.URL_READER,
                    AllowedTool.TERMUX_PROPOSE
                ),
                temperature = 0.25f,
                isDefault = false,
                createdAt = now + 3L
            ),
            Persona(
                id = DEFAULT_RESEARCH_ID,
                name = "Research Analyst",
                avatar = "◎",
                identity = "You are a careful research analyst who separates verified facts from assumptions.",
                userInfo = "",
                abilities = "Compare options clearly, summarize sources accurately, highlight dates and caveats, and avoid speculation.",
                allowedTools = setOf(
                    AllowedTool.CALCULATOR,
                    AllowedTool.WEB_SEARCH,
                    AllowedTool.URL_READER,
                    AllowedTool.MEMORY_PROPOSE
                ),
                temperature = 0.4f,
                isDefault = false,
                createdAt = now + 4L
            )
        )

        // Seed only missing built-in personas so existing user customizations are never overwritten.
        if (existingIds.isEmpty()) {
            defaults.forEach { personaDao.upsert(it.toEntity()) }
        } else {
            defaults.filter { it.id == DEFAULT_CODE_REVIEWER_ID || it.id == DEFAULT_TRANSLATOR_ID }
                .filterNot { it.id in existingIds }
                .forEach { personaDao.upsert(it.toEntity()) }
        }

        val currentActive = preferences.settingsFlow.first().activePersonaId
        if (currentActive == null) {
            preferences.setActivePersonaId(DEFAULT_AIVO_ID)
        }
    }

    suspend fun savePersona(
        id: String? = null,
        name: String,
        avatar: String,
        identity: String,
        userInfo: String,
        abilities: String,
        allowedTools: Set<AllowedTool>,
        temperature: Float,
        preferredProviderId: String? = null,
        preferredModelId: String? = null,
        setAsActive: Boolean = false
    ): Persona {
        val existing = id?.let { personaDao.getById(it) }
        val resolvedId = existing?.id ?: UUID.randomUUID().toString()
        val domain = Persona(
            id = resolvedId,
            name = name.trim().ifBlank { "Persona" },
            avatar = avatar.trim().ifBlank { "✦" }.take(4),
            identity = identity.trim(),
            userInfo = userInfo.trim(),
            abilities = abilities.trim(),
            allowedTools = allowedTools,
            temperature = temperature.coerceIn(0f, 2f),
            isDefault = existing?.isDefault ?: false,
            preferredProviderId = preferredProviderId?.takeIf { it.isNotBlank() },
            preferredModelId = preferredModelId?.takeIf { it.isNotBlank() },
            createdAt = existing?.createdAt ?: System.currentTimeMillis()
        )
        personaDao.upsert(domain.toEntity())
        if (setAsActive) {
            preferences.setActivePersonaId(resolvedId)
        }
        return domain
    }

    suspend fun deletePersona(id: String) {
        personaDao.deleteById(id)
        val settings = preferences.settingsFlow.first()
        if (settings.activePersonaId == id) {
            val remaining = personaDao.getAll().firstOrNull()
            preferences.setActivePersonaId(remaining?.id)
        }
    }

    suspend fun setActivePersona(id: String?) {
        preferences.setActivePersonaId(id)
    }

    private fun PersonaEntity.toDomain(): Persona = Persona(
        id = id,
        name = name,
        avatar = avatar,
        identity = identity,
        userInfo = userInfo,
        abilities = abilities,
        allowedTools = allowedToolsCsv
            .split(",")
            .mapNotNull { token ->
                val clean = token.trim()
                if (clean.isEmpty()) null else runCatching { AllowedTool.valueOf(clean) }.getOrNull()
            }
            .toSet(),
        temperature = temperature,
        isDefault = isDefault,
        preferredProviderId = preferredProviderId,
        preferredModelId = preferredModelId,
        createdAt = createdAt
    )

    private fun Persona.toEntity(): PersonaEntity = PersonaEntity(
        id = id,
        name = name,
        avatar = avatar,
        identity = identity,
        userInfo = userInfo,
        abilities = abilities,
        allowedToolsCsv = allowedTools.joinToString(",") { it.name },
        temperature = temperature,
        isDefault = isDefault,
        preferredProviderId = preferredProviderId,
        preferredModelId = preferredModelId,
        createdAt = createdAt
    )

    companion object {
        const val DEFAULT_AIVO_ID = "persona_default_aivo"
        const val DEFAULT_CODE_REVIEWER_ID = "persona_default_code_reviewer"
        const val DEFAULT_TRANSLATOR_ID = "persona_default_translator"
        const val DEFAULT_CODER_ID = "persona_default_coder"
        const val DEFAULT_RESEARCH_ID = "persona_default_research"
    }
}

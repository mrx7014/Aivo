package com.mrx7014.aivo.core.update

import com.mrx7014.aivo.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

data class AppReleaseUpdate(
    val versionTag: String,
    val title: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val releasePageUrl: String
)

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val update: AppReleaseUpdate) : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data class Error(val reason: String) : UpdateCheckResult
}

@Serializable
private data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    val name: String? = null,
    val body: String? = null,
    @SerialName("html_url") val htmlUrl: String = "",
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<GitHubReleaseAssetDto> = emptyList()
)

@Serializable
private data class GitHubReleaseAssetDto(
    val name: String = "",
    @SerialName("browser_download_url") val browserDownloadUrl: String = ""
)

@Singleton
class UpdateChecker @Inject constructor(
    private val okHttpClient: OkHttpClient,
    private val json: Json
) {
    suspend fun checkLatestRelease(
        currentVersionName: String = BuildConfig.VERSION_NAME,
        endpointUrl: String = LATEST_RELEASE_API_URL
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        try {
            val client = okHttpClient.newBuilder()
                .connectTimeout(12, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .callTimeout(20, TimeUnit.SECONDS)
                .build()
            val request = Request.Builder()
                .url(endpointUrl)
                .get()
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "Aivo/$currentVersionName")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext UpdateCheckResult.Error("HTTP ${response.code}")
                }
                val body = response.body.string()
                parseReleaseResponse(body, currentVersionName)
            }
        } catch (e: Exception) {
            UpdateCheckResult.Error(e.message ?: e.javaClass.simpleName)
        }
    }

    internal fun parseReleaseResponse(
        jsonBody: String,
        currentVersionName: String
    ): UpdateCheckResult {
        val dto = runCatching { json.decodeFromString<GitHubReleaseDto>(jsonBody) }.getOrNull()
            ?: return UpdateCheckResult.Error("Malformed release payload")
        if (dto.draft || dto.prerelease || dto.tagName.isBlank()) {
            return UpdateCheckResult.UpToDate
        }
        if (!isNewerVersion(remoteTag = dto.tagName, currentVersion = currentVersionName)) {
            return UpdateCheckResult.UpToDate
        }
        val pageUrl = dto.htmlUrl.trim().takeIf { it.startsWith("https://") }
            ?: RELEASES_PAGE_URL
        val apkAssetUrl = dto.assets
            .firstOrNull { it.name.endsWith(".apk", ignoreCase = true) && it.browserDownloadUrl.startsWith("https://") }
            ?.browserDownloadUrl
        return UpdateCheckResult.UpdateAvailable(
            AppReleaseUpdate(
                versionTag = dto.tagName.trim(),
                title = dto.name?.trim().takeUnless { it.isNullOrBlank() } ?: dto.tagName.trim(),
                releaseNotes = dto.body?.trim().orEmpty(),
                downloadUrl = apkAssetUrl ?: pageUrl,
                releasePageUrl = pageUrl
            )
        )
    }

    companion object {
        const val LATEST_RELEASE_API_URL = "https://api.github.com/repos/mrx7014/Aivo/releases/latest"
        const val RELEASES_PAGE_URL = "https://github.com/mrx7014/Aivo/releases"
        const val DAILY_INTERVAL_MS = 24L * 60L * 60L * 1000L

        fun shouldRunAutomaticCheck(
            enabled: Boolean,
            lastCheckedAtMs: Long,
            nowMs: Long = System.currentTimeMillis()
        ): Boolean {
            if (!enabled) return false
            if (lastCheckedAtMs <= 0L) return true
            return (nowMs - lastCheckedAtMs) >= DAILY_INTERVAL_MS
        }

        fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean {
            val remote = parseSemverParts(remoteTag)
            val current = parseSemverParts(currentVersion)
            if (remote.isEmpty() || current.isEmpty()) return false
            val maxLen = maxOf(remote.size, current.size)
            for (i in 0 until maxLen) {
                val r = remote.getOrElse(i) { 0 }
                val c = current.getOrElse(i) { 0 }
                if (r != c) return r > c
            }
            return false
        }

        internal fun parseSemverParts(raw: String): List<Int> {
            val cleaned = raw.trim()
                .removePrefix("v")
                .removePrefix("V")
                .substringBefore('-')
                .substringBefore('+')
            if (cleaned.isBlank()) return emptyList()
            return cleaned.split('.').mapNotNull { part -> part.toIntOrNull() }
        }
    }
}

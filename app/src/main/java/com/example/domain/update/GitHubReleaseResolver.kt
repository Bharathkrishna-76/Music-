package com.example.domain.update

import com.example.domain.model.AppReleaseConfig
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

private data class GitHubReleaseAssetDto(
    @Json(name = "name") val name: String = "",
    @Json(name = "browser_download_url") val browserDownloadUrl: String = ""
)

private data class GitHubLatestReleaseDto(
    @Json(name = "tag_name") val tagName: String = "",
    @Json(name = "draft") val draft: Boolean = false,
    @Json(name = "body") val body: String = "",
    @Json(name = "assets") val assets: List<GitHubReleaseAssetDto> = emptyList()
)

/**
 * Automatically checks the latest GitHub Release when an active [AppReleaseConfig] points to a
 * GitHub release APK URL, so publishing a new APK via GitHub Actions immediately triggers the
 * Home Screen update pop-up when users open the app.
 */
object GitHubReleaseResolver {

    private val repoRegex = Regex(
        pattern = """^https://github\.com/([A-Za-z0-9_.\-]+)/([A-Za-z0-9_.\-]+)/releases(?:/.*)?$""",
        option = RegexOption.IGNORE_CASE
    )

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val releaseAdapter by lazy {
        moshi.adapter(GitHubLatestReleaseDto::class.java)
    }

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .build()
    }

    /**
     * Extracts `owner to repo` from a GitHub release URL (e.g.
     * `https://github.com/owner/repo/releases/download/v1.6.2/resonance-release.apk`).
     */
    fun extractOwnerRepo(downloadUrl: String): Pair<String, String>? {
        val match = repoRegex.matchEntire(downloadUrl.trim()) ?: return null
        val owner = match.groupValues[1]
        val repo = match.groupValues[2].removeSuffix(".git")
        if (owner.isBlank() || repo.isBlank()) return null
        return owner to repo
    }

    /**
     * Pure JSON parser & merger for `GET /repos/{owner}/{repo}/releases/latest`.
     * Returns an upgraded [AppReleaseConfig] if GitHub's latest release has a strictly newer
     * semantic version than [baseConfig] and contains a valid HTTPS `.apk` asset.
     */
    fun mergeGitHubReleaseJson(
        baseConfig: AppReleaseConfig,
        jsonBody: String,
        installedVersionCode: Int
    ): AppReleaseConfig {
        if (!baseConfig.isActive) return baseConfig
        val parsed = runCatching { releaseAdapter.fromJson(jsonBody) }.getOrNull() ?: return baseConfig
        if (parsed.draft) return baseConfig

        val cleanVersion = parsed.tagName.trim().removePrefix("v").removePrefix("V").trim()
        if (cleanVersion.isBlank()) return baseConfig

        // Only promote if GitHub's release is strictly newer than the Firestore config version
        val diffFromBase = AppUpdateChecker.compareVersionNames(baseConfig.latestVersionName, cleanVersion)
        if (diffFromBase == null || diffFromBase >= 0) {
            return baseConfig
        }

        val apkUrl = parsed.assets
            .firstOrNull { asset ->
                asset.name.lowercase().endsWith(".apk") &&
                    AppUpdateChecker.normalizeUpdateUrl(asset.browserDownloadUrl) != null
            }
            ?.browserDownloadUrl
            ?.trim()
            ?: return baseConfig

        val mergedNotes = parsed.body.trim().ifBlank { baseConfig.releaseNotes }.take(2000)

        return baseConfig.copy(
            latestVersionCode = maxOf(baseConfig.latestVersionCode + 1, installedVersionCode + 1),
            latestVersionName = cleanVersion,
            downloadUrl = apkUrl,
            releaseNotes = mergedNotes,
            isActive = true
        )
    }

    /**
     * Queries GitHub Releases API on [Dispatchers.IO] when [baseConfig] is active and hosted on
     * GitHub Releases. Never throws; falls back cleanly to [baseConfig] on any network/rate error.
     */
    suspend fun resolveNewerReleaseIfAvailable(
        baseConfig: AppReleaseConfig?,
        installedVersionCode: Int
    ): AppReleaseConfig? {
        if (baseConfig == null || !baseConfig.isActive) return baseConfig
        val (owner, repo) = extractOwnerRepo(baseConfig.downloadUrl) ?: return baseConfig

        return withContext(Dispatchers.IO) {
            runCatching {
                val request = Request.Builder()
                    .url("https://api.github.com/repos/$owner/$repo/releases/latest")
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "Resonance-Android-Updater")
                    .get()
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@use baseConfig
                    val body = response.body?.string().orEmpty()
                    if (body.isBlank()) return@use baseConfig
                    mergeGitHubReleaseJson(
                        baseConfig = baseConfig,
                        jsonBody = body,
                        installedVersionCode = installedVersionCode
                    )
                }
            }.getOrDefault(baseConfig)
        }
    }
}

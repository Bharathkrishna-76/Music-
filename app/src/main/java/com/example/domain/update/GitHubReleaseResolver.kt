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
    @param:Json(name = "name") val name: String = "",
    @param:Json(name = "browser_download_url") val browserDownloadUrl: String = ""
)

private data class GitHubLatestReleaseDto(
    @param:Json(name = "tag_name") val tagName: String = "",
    @param:Json(name = "name") val releaseName: String = "",
    @param:Json(name = "draft") val draft: Boolean = false,
    @param:Json(name = "body") val body: String = "",
    @param:Json(name = "assets") val assets: List<GitHubReleaseAssetDto> = emptyList()
)

/**
 * Automatically checks the latest GitHub Release on app launch and resume so publishing a new APK
 * via GitHub Actions immediately triggers the Home Screen update pop-up with zero manual URL
 * pasting in Creator Studio.
 *
 * Respects Firestore `appConfig/release` whenever the admin explicitly pauses updates
 * (`isActive == false`), and merges optional Firestore screenshot/mandatory settings when active.
 */
object GitHubReleaseResolver {

    private val repoUrlRegex = Regex(
        pattern = """^https://github\.com/([A-Za-z0-9_.\-]+)/([A-Za-z0-9_.\-]+)/releases(?:/.*)?$""",
        option = RegexOption.IGNORE_CASE
    )

    private val slugRegex = Regex(
        pattern = """^([A-Za-z0-9_.\-]+)/([A-Za-z0-9_.\-]+)$"""
    )

    private val buildNumberRegex = Regex(
        pattern = """\bBuild\s+(\d{1,7})\b""",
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
     * Extracts `owner to repo` from either a GitHub release URL or a bare `owner/repo` slug.
     */
    fun extractOwnerRepo(urlOrSlug: String): Pair<String, String>? {
        val trimmed = urlOrSlug.trim()
        if (trimmed.isBlank()) return null
        val urlMatch = repoUrlRegex.matchEntire(trimmed)
        if (urlMatch != null) {
            val owner = urlMatch.groupValues[1]
            val repo = urlMatch.groupValues[2].removeSuffix(".git")
            if (owner.isNotBlank() && repo.isNotBlank()) return owner to repo
        }
        val slugMatch = slugRegex.matchEntire(trimmed)
        if (slugMatch != null) {
            val owner = slugMatch.groupValues[1]
            val repo = slugMatch.groupValues[2].removeSuffix(".git")
            if (owner.isNotBlank() && repo.isNotBlank()) return owner to repo
        }
        return null
    }

    /**
     * Pure JSON parser & merger for `GET /repos/{owner}/{repo}/releases/latest`.
     * Works BOTH when [baseConfig] exists in Firestore (upgrading it if GitHub has a newer tag)
     * AND when [baseConfig] is `null` (zero-paste standalone GitHub release discovery).
     */
    fun mergeGitHubReleaseJson(
        baseConfig: AppReleaseConfig?,
        jsonBody: String,
        installedVersionCode: Int,
        installedVersionName: String = ""
    ): AppReleaseConfig? {
        // Respect explicit admin pause in Firestore
        if (baseConfig != null && !baseConfig.isActive) return baseConfig

        val parsed = runCatching { releaseAdapter.fromJson(jsonBody) }.getOrNull() ?: return baseConfig
        if (parsed.draft) return baseConfig

        val cleanVersion = parsed.tagName.trim().removePrefix("v").removePrefix("V").trim()
        if (cleanVersion.isBlank()) return baseConfig

        val apkUrl = parsed.assets
            .firstOrNull { asset ->
                asset.name.lowercase().endsWith(".apk") &&
                    AppUpdateChecker.normalizeUpdateUrl(asset.browserDownloadUrl) != null
            }
            ?.browserDownloadUrl
            ?.trim()
            ?: return baseConfig

        val parsedBuildCode = buildNumberRegex.find(parsed.releaseName)?.groupValues?.getOrNull(1)?.toIntOrNull()
            ?: buildNumberRegex.find(parsed.body)?.groupValues?.getOrNull(1)?.toIntOrNull()

        // If Firestore already has an active config, only promote if GitHub's release is strictly newer
        if (baseConfig != null) {
            val diffFromBase = AppUpdateChecker.compareVersionNames(baseConfig.latestVersionName, cleanVersion)
            val isNewerByVersion = diffFromBase != null && diffFromBase < 0
            val isNewerByBuild = parsedBuildCode != null && parsedBuildCode > baseConfig.latestVersionCode
            if (!isNewerByVersion && !isNewerByBuild) {
                return baseConfig
            }
            val resolvedCode = parsedBuildCode?.coerceAtLeast(baseConfig.latestVersionCode + 1)
                ?: maxOf(baseConfig.latestVersionCode + 1, installedVersionCode + 1)
            val mergedNotes = parsed.body.trim().ifBlank { baseConfig.releaseNotes }.take(2000)
            return baseConfig.copy(
                latestVersionCode = resolvedCode,
                latestVersionName = cleanVersion,
                downloadUrl = apkUrl,
                releaseNotes = mergedNotes,
                isActive = true
            )
        }

        // Standalone mode (no Firestore release doc yet): construct live config straight from GitHub
        val semVerDiffFromInstalled = if (installedVersionName.isNotBlank()) {
            AppUpdateChecker.compareVersionNames(installedVersionName, cleanVersion)
        } else {
            null
        }
        val inferredCode = when {
            parsedBuildCode != null -> parsedBuildCode
            semVerDiffFromInstalled != null && semVerDiffFromInstalled < 0 -> installedVersionCode + 1
            else -> installedVersionCode
        }
        val notes = parsed.body.trim().ifBlank { "Latest Resonance update (v$cleanVersion)." }.take(2000)
        return AppReleaseConfig(
            id = "github_release",
            latestVersionCode = inferredCode.coerceAtLeast(1),
            latestVersionName = cleanVersion,
            downloadUrl = apkUrl,
            screenshotUrl = "",
            releaseNotes = notes,
            isMandatory = false,
            isActive = true
        )
    }

    /**
     * Queries GitHub Releases API on [Dispatchers.IO] using either the active Firestore release's
     * GitHub URL or [defaultReleasesRepo] baked in by the GitHub Actions build workflow.
     * Never throws; falls back cleanly to [baseConfig] on any network/rate error.
     */
    suspend fun resolveNewerReleaseIfAvailable(
        baseConfig: AppReleaseConfig?,
        installedVersionCode: Int,
        installedVersionName: String = "",
        defaultReleasesRepo: String = ""
    ): AppReleaseConfig? {
        if (baseConfig != null && !baseConfig.isActive) return baseConfig
        val (owner, repo) = baseConfig?.downloadUrl?.let { extractOwnerRepo(it) }
            ?: extractOwnerRepo(defaultReleasesRepo)
            ?: return baseConfig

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
                        installedVersionCode = installedVersionCode,
                        installedVersionName = installedVersionName
                    )
                }
            }.getOrDefault(baseConfig)
        }
    }
}

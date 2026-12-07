package com.example.domain.update

import com.example.domain.model.AppReleaseConfig
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

private data class GitHubReleaseAssetDto(
    @param:Json(name = "name") val name: String? = null,
    @param:Json(name = "browser_download_url") val browserDownloadUrl: String? = null
)

private data class GitHubLatestReleaseDto(
    @param:Json(name = "tag_name") val tagName: String? = null,
    @param:Json(name = "name") val releaseName: String? = null,
    @param:Json(name = "draft") val draft: Boolean? = null,
    @param:Json(name = "prerelease") val prerelease: Boolean? = null,
    @param:Json(name = "body") val body: String? = null,
    @param:Json(name = "assets") val assets: List<GitHubReleaseAssetDto>? = null
)

data class GitHubReleaseCheckResult(
    val config: AppReleaseConfig?,
    val checkedRepo: String = "",
    val httpStatus: Int? = null,
    val fromGitHub: Boolean = false,
    val errorDetail: String? = null
)

/**
 * Automatically checks the latest GitHub Release on app launch, resume, and manual update checks
 * so publishing a new APK via GitHub Actions immediately triggers the Home Screen update pop-up
 * with zero manual URL pasting.
 *
 * Supports:
 * - Baked-in `BuildConfig.GITHUB_RELEASES_REPO` (set automatically by the GitHub workflow),
 *   which always takes priority over any stale Firestore `appConfig/release` document.
 * - Nullable GitHub JSON fields (`"body": null`, `"name": null`) without Moshi parse failures.
 * - Automatic fallback from `/releases/latest` to `/releases?per_page=10` if a release is not
 *   marked latest or has no APK attached.
 */
object GitHubReleaseResolver {

    private val repoUrlRegex = Regex(
        pattern = """^https?://(?:www\.)?github\.com/([A-Za-z0-9_.\-]+)/([A-Za-z0-9_.\-]+?)(?:\.git)?(?:/.*)?$""",
        option = RegexOption.IGNORE_CASE
    )

    private val slugRegex = Regex(
        pattern = """^([A-Za-z0-9_.\-]+)/([A-Za-z0-9_.\-]+?)(?:\.git)?/?$"""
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

    private val releaseListAdapter by lazy {
        val listType = Types.newParameterizedType(List::class.java, GitHubLatestReleaseDto::class.java)
        moshi.adapter<List<GitHubLatestReleaseDto>>(listType)
    }

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .build()
    }

    /**
     * Extracts `owner to repo` from a GitHub URL (repo root, releases page, or APK asset URL)
     * or a bare `owner/repo` slug.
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
     * When [preferGitHubOverBase] is true (workflow-linked repo), the live GitHub release is
     * authoritative and cannot be silenced by an older/paused Firestore document.
     */
    fun mergeGitHubReleaseJson(
        baseConfig: AppReleaseConfig?,
        jsonBody: String,
        installedVersionCode: Int,
        installedVersionName: String = "",
        preferGitHubOverBase: Boolean = false
    ): AppReleaseConfig? {
        if (!preferGitHubOverBase && baseConfig != null && !baseConfig.isActive) return baseConfig
        val parsed = runCatching { releaseAdapter.fromJson(jsonBody) }.getOrNull() ?: return baseConfig
        return buildConfigFromDto(
            dto = parsed,
            baseConfig = baseConfig,
            installedVersionCode = installedVersionCode,
            installedVersionName = installedVersionName,
            preferGitHubOverBase = preferGitHubOverBase
        ) ?: baseConfig
    }

    /**
     * Pure JSON parser for `GET /repos/{owner}/{repo}/releases?per_page=10`.
     * Picks the newest non-draft release containing a valid HTTPS `.apk` asset.
     */
    fun mergeGitHubReleaseListJson(
        baseConfig: AppReleaseConfig?,
        jsonBody: String,
        installedVersionCode: Int,
        installedVersionName: String = "",
        preferGitHubOverBase: Boolean = false
    ): AppReleaseConfig? {
        if (!preferGitHubOverBase && baseConfig != null && !baseConfig.isActive) return baseConfig
        val releases = runCatching { releaseListAdapter.fromJson(jsonBody) }.getOrNull().orEmpty()
        for (dto in releases) {
            val candidate = buildConfigFromDto(
                dto = dto,
                baseConfig = baseConfig,
                installedVersionCode = installedVersionCode,
                installedVersionName = installedVersionName,
                preferGitHubOverBase = preferGitHubOverBase
            )
            if (candidate != null) return candidate
        }
        return baseConfig
    }

    private fun buildConfigFromDto(
        dto: GitHubLatestReleaseDto,
        baseConfig: AppReleaseConfig?,
        installedVersionCode: Int,
        installedVersionName: String,
        preferGitHubOverBase: Boolean
    ): AppReleaseConfig? {
        if (dto.draft == true) return null

        val cleanVersion = dto.tagName.orEmpty().trim().removePrefix("v").removePrefix("V").trim()
        if (cleanVersion.isBlank()) return null

        val apkUrl = dto.assets.orEmpty()
            .firstOrNull { asset ->
                asset.name.orEmpty().lowercase().endsWith(".apk") &&
                    AppUpdateChecker.normalizeUpdateUrl(asset.browserDownloadUrl.orEmpty()) != null
            }
            ?.browserDownloadUrl
            ?.trim()
            ?: return null

        val titleText = dto.releaseName.orEmpty()
        val bodyText = dto.body.orEmpty()
        val parsedBuildCode = buildNumberRegex.find(titleText)?.groupValues?.getOrNull(1)?.toIntOrNull()
            ?: buildNumberRegex.find(bodyText)?.groupValues?.getOrNull(1)?.toIntOrNull()

        // Workflow-linked direct mode (or no Firestore base doc): GitHub Releases is the source of truth
        if (baseConfig == null || preferGitHubOverBase) {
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
            val notes = bodyText.trim().ifBlank { "Latest Resonance update (v$cleanVersion)." }.take(2000)
            val screenshot = if (baseConfig != null && baseConfig.isActive) baseConfig.screenshotUrl else ""
            return AppReleaseConfig(
                id = "github_release",
                latestVersionCode = inferredCode.coerceAtLeast(1),
                latestVersionName = cleanVersion,
                downloadUrl = apkUrl,
                screenshotUrl = screenshot,
                releaseNotes = notes,
                isMandatory = false,
                isActive = true
            )
        }

        // Firestore-derived mode: promote only if GitHub's release is strictly newer than Firestore
        val diffFromBase = AppUpdateChecker.compareVersionNames(baseConfig.latestVersionName, cleanVersion)
        val isNewerByVersion = diffFromBase != null && diffFromBase < 0
        val isNewerByBuild = parsedBuildCode != null && parsedBuildCode > baseConfig.latestVersionCode
        if (!isNewerByVersion && !isNewerByBuild) {
            return baseConfig
        }
        val resolvedCode = parsedBuildCode?.coerceAtLeast(baseConfig.latestVersionCode + 1)
            ?: maxOf(baseConfig.latestVersionCode + 1, installedVersionCode + 1)
        val mergedNotes = bodyText.trim().ifBlank { baseConfig.releaseNotes }.take(2000)
        return baseConfig.copy(
            id = "github_release",
            latestVersionCode = resolvedCode,
            latestVersionName = cleanVersion,
            downloadUrl = apkUrl,
            releaseNotes = mergedNotes,
            isActive = true
        )
    }

    /**
     * Queries GitHub Releases API on [Dispatchers.IO] and returns detailed diagnostic info so the
     * UI can report exact repo & version status when checking for updates.
     */
    suspend fun checkLatestRelease(
        baseConfig: AppReleaseConfig?,
        installedVersionCode: Int,
        installedVersionName: String = "",
        defaultReleasesRepo: String = ""
    ): GitHubReleaseCheckResult {
        val bakedRepo = extractOwnerRepo(defaultReleasesRepo)
        val baseRepo = baseConfig?.downloadUrl?.let { extractOwnerRepo(it) }
        val preferGitHub = bakedRepo != null
        val target = bakedRepo ?: baseRepo

        if (!preferGitHub && baseConfig != null && !baseConfig.isActive) {
            return GitHubReleaseCheckResult(
                config = baseConfig,
                checkedRepo = target?.let { "${it.first}/${it.second}" }.orEmpty(),
                fromGitHub = false,
                errorDetail = null
            )
        }

        if (target == null) {
            return GitHubReleaseCheckResult(
                config = baseConfig,
                checkedRepo = "",
                fromGitHub = false,
                errorDetail = "No GitHub repository linked to this build. Install an APK built by the GitHub workflow."
            )
        }

        val (owner, repo) = target
        val slug = "$owner/$repo"

        return withContext(Dispatchers.IO) {
            runCatching {
                // 1) Try /releases/latest first (no-cache so fresh workflow releases appear immediately)
                val latestRes = executeGitHubGet("https://api.github.com/repos/$owner/$repo/releases/latest")
                if (latestRes.code in 200..299 && latestRes.body.isNotBlank()) {
                    val parsed = mergeGitHubReleaseJson(
                        baseConfig = baseConfig,
                        jsonBody = latestRes.body,
                        installedVersionCode = installedVersionCode,
                        installedVersionName = installedVersionName,
                        preferGitHubOverBase = preferGitHub
                    )
                    if (parsed != null && (parsed.id == "github_release" || parsed != baseConfig)) {
                        return@withContext GitHubReleaseCheckResult(
                            config = parsed,
                            checkedRepo = slug,
                            httpStatus = latestRes.code,
                            fromGitHub = true
                        )
                    }
                }

                // 2) Fallback to /releases?per_page=10 (handles prereleases, re-edited tags, or missing latest flag)
                val listRes = executeGitHubGet("https://api.github.com/repos/$owner/$repo/releases?per_page=10")
                if (listRes.code in 200..299 && listRes.body.isNotBlank()) {
                    val parsed = mergeGitHubReleaseListJson(
                        baseConfig = baseConfig,
                        jsonBody = listRes.body,
                        installedVersionCode = installedVersionCode,
                        installedVersionName = installedVersionName,
                        preferGitHubOverBase = preferGitHub
                    )
                    if (parsed != null && (parsed.id == "github_release" || parsed != baseConfig)) {
                        return@withContext GitHubReleaseCheckResult(
                            config = parsed,
                            checkedRepo = slug,
                            httpStatus = listRes.code,
                            fromGitHub = true
                        )
                    }
                    return@withContext GitHubReleaseCheckResult(
                        config = baseConfig,
                        checkedRepo = slug,
                        httpStatus = listRes.code,
                        fromGitHub = false,
                        errorDetail = "No published GitHub release with an .apk asset found in $slug."
                    )
                }

                val statusCode = listRes.code.takeIf { it > 0 } ?: latestRes.code
                val reason = when (statusCode) {
                    404 -> "GitHub returned 404 for $slug. Verify the repository is public and has a published release."
                    403 -> "GitHub API rate limit reached (HTTP 403). Try again in a few minutes."
                    else -> "GitHub release check returned HTTP $statusCode for $slug."
                }
                GitHubReleaseCheckResult(
                    config = baseConfig,
                    checkedRepo = slug,
                    httpStatus = statusCode,
                    fromGitHub = false,
                    errorDetail = reason
                )
            }.getOrElse { err ->
                GitHubReleaseCheckResult(
                    config = baseConfig,
                    checkedRepo = slug,
                    httpStatus = null,
                    fromGitHub = false,
                    errorDetail = "Network error checking $slug: ${err.message ?: "Unable to reach GitHub"}"
                )
            }
        }
    }

    /**
     * Convenience wrapper returning only the resolved [AppReleaseConfig].
     */
    suspend fun resolveNewerReleaseIfAvailable(
        baseConfig: AppReleaseConfig?,
        installedVersionCode: Int,
        installedVersionName: String = "",
        defaultReleasesRepo: String = ""
    ): AppReleaseConfig? = checkLatestRelease(
        baseConfig = baseConfig,
        installedVersionCode = installedVersionCode,
        installedVersionName = installedVersionName,
        defaultReleasesRepo = defaultReleasesRepo
    ).config

    private data class HttpResponseSnapshot(
        val code: Int,
        val body: String
    )

    private fun executeGitHubGet(url: String): HttpResponseSnapshot {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "Resonance-Android-Updater")
            .header("Cache-Control", "no-cache")
            .get()
            .build()
        return client.newCall(request).execute().use { response ->
            HttpResponseSnapshot(
                code = response.code,
                body = response.body?.string().orEmpty()
            )
        }
    }
}

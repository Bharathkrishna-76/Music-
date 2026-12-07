package com.example.domain.update

import com.example.domain.drive.DriveLinkParser
import com.example.domain.model.AppReleaseConfig

sealed interface AppUpdateDecision {
    data object UpToDate : AppUpdateDecision
    data class UpdateAvailable(
        val config: AppReleaseConfig,
        val installedVersionCode: Int,
        val installedVersionName: String
    ) : AppUpdateDecision
}

/**
 * Evaluates whether the running app should display an update prompt on launch.
 *
 * Guarantees:
 * 1. Once the user installs a build whose `installedVersionCode >= config.latestVersionCode`,
 *    this ALWAYS returns [AppUpdateDecision.UpToDate] so the app never prompts again for an
 *    update that is already installed.
 * 2. For optional updates (`isMandatory == false`), dismissing/skipping a specific version code
 *    prevents repeated prompts for that version until a strictly newer `latestVersionCode` ships.
 */
object AppUpdateChecker {

    fun evaluate(
        config: AppReleaseConfig?,
        installedVersionCode: Int,
        installedVersionName: String,
        dismissedVersionCode: Int = 0,
        ignoreDismissed: Boolean = false,
        isAdmin: Boolean = false,
        completedVersionCode: Int = 0
    ): AppUpdateDecision {
        if (config == null) return AppUpdateDecision.UpToDate
        if (!config.isActive) return AppUpdateDecision.UpToDate
        if (normalizeUpdateUrl(config.downloadUrl) == null) return AppUpdateDecision.UpToDate

        // Once updated to latest (or newer), never ask for update again — also honor verified
        // post-download APK reinstalls. If installedVersionCode < latestVersionCode and the
        // versionName is equal (e.g. two workflow runs under v1.6.4 with Build 18 -> Build 19),
        // treat it as a valid newer build; only block when installed versionName is strictly greater.
        val effectiveInstalledCode = maxOf(installedVersionCode, completedVersionCode)
        if (effectiveInstalledCode >= config.latestVersionCode) {
            return AppUpdateDecision.UpToDate
        }
        val semVerDiff = compareVersionNames(installedVersionName, config.latestVersionName)
        if (semVerDiff != null && semVerDiff > 0) {
            return AppUpdateDecision.UpToDate
        }

        // Respect dismissal for optional updates, and always allow admins to skip even mandatory
        // updates so they can enter Admin Studio to turn off or roll back a release.
        if ((!config.isMandatory || isAdmin) && !ignoreDismissed && dismissedVersionCode >= config.latestVersionCode) {
            return AppUpdateDecision.UpToDate
        }

        return AppUpdateDecision.UpdateAvailable(
            config = config,
            installedVersionCode = installedVersionCode,
            installedVersionName = installedVersionName
        )
    }

    /**
     * Compares dotted numeric semantic versions such as "1.6.2" vs "1.6.1" (optionally prefixed
     * with "v" or suffixed with "-rc1"). Returns > 0 if [installed] > [target], 0 if equal,
     * < 0 if [installed] < [target], or null if either string cannot be parsed cleanly.
     */
    fun compareVersionNames(installed: String, target: String): Int? {
        val left = parseNumericVersionParts(installed) ?: return null
        val right = parseNumericVersionParts(target) ?: return null
        val maxLen = maxOf(left.size, right.size)
        for (i in 0 until maxLen) {
            val l = left.getOrElse(i) { 0 }
            val r = right.getOrElse(i) { 0 }
            if (l != r) return l.compareTo(r)
        }
        return 0
    }

    private fun parseNumericVersionParts(raw: String): List<Int>? {
        val cleaned = raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
            .trim()
        if (cleaned.isBlank()) return null
        val parts = cleaned.split('.')
        if (parts.isEmpty()) return null
        val nums = parts.map { it.toIntOrNull() ?: return null }
        return nums
    }

    /**
     * Validates that the update destination uses secure HTTPS.
     */
    fun normalizeUpdateUrl(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return null
        if (trimmed.length > 1000) return null
        val lower = trimmed.lowercase()
        if (!lower.startsWith("https://")) {
            return null
        }
        val afterScheme = trimmed.substringAfter("://")
        if (afterScheme.isBlank() || !afterScheme.contains('.')) return null
        return trimmed
    }

    /**
     * Converts Google Drive share/view/uc links into `drive.usercontent.google.com` direct download
     * URLs with `confirm=t` so mobile browsers download the APK immediately instead of getting
     * trapped in the Google Drive app preview or >25 MB virus-scan interstitial page.
     */
    fun resolveDirectDownloadUrl(raw: String): String? {
        val normalized = normalizeUpdateUrl(raw) ?: return null
        val lower = normalized.lowercase()
        val isDriveUrl = lower.contains("drive.google.com") ||
            lower.contains("docs.google.com") ||
            lower.contains("drive.usercontent.google.com")
        if (isDriveUrl) {
            val parsed = DriveLinkParser.extractAndValidate(normalized)
            if (parsed is DriveLinkParser.ParseResult.Valid) {
                return buildDirectDriveApkUrl(parsed.fileId)
            }
        }
        return normalized
    }

    fun buildDirectDriveApkUrl(fileId: String): String =
        "https://drive.usercontent.google.com/download?id=${fileId.trim()}&export=download&authuser=0&confirm=t"
}

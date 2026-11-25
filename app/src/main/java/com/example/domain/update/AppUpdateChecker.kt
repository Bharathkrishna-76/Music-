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
        // post-download APK reinstalls on devices where remote metadata slightly outpaced APK code.
        val effectiveInstalledCode = maxOf(installedVersionCode, completedVersionCode)
        if (effectiveInstalledCode >= config.latestVersionCode) {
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

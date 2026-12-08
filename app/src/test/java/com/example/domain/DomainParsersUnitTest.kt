package com.example.domain

import androidx.compose.ui.unit.dp
import com.example.domain.drive.DriveLinkParser
import com.example.domain.lyrics.LyricsParser
import com.example.domain.model.AppReleaseConfig
import com.example.domain.model.UserListeningStats
import com.example.domain.streak.StreakAchievementEngine
import com.example.domain.update.AppUpdateChecker
import com.example.domain.update.AppUpdateDecision
import com.example.domain.update.GitHubReleaseResolver
import com.example.domain.youtube.YouTubeLinkParser
import com.example.ui.components.PlayerVisualStyle
import com.example.ui.components.WindowHeightSize
import com.example.ui.components.WindowWidthSize
import com.example.ui.components.calculateResponsiveWindowInfo
import com.example.ui.screens.parseBulkTrackLines
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainParsersUnitTest {

    @Test
    fun driveLinkParser_extractsFileIdFromStandardShareUrl() {
        val result = DriveLinkParser.extractAndValidate(
            "https://drive.google.com/file/d/1AbCdEfGhIjKlMnOpQrStUvWxYz/view?usp=sharing"
        )
        assertTrue(result is DriveLinkParser.ParseResult.Valid)
        assertEquals(
            "1AbCdEfGhIjKlMnOpQrStUvWxYz",
            (result as DriveLinkParser.ParseResult.Valid).fileId
        )
    }

    @Test
    fun driveLinkParser_extractsFileIdFromQueryIdUrl() {
        val result = DriveLinkParser.extractAndValidate(
            "https://drive.google.com/open?id=1ZyXwVuTsRqPoNmLkJiHgFeDcBa"
        )
        assertTrue(result is DriveLinkParser.ParseResult.Valid)
        assertEquals(
            "1ZyXwVuTsRqPoNmLkJiHgFeDcBa",
            (result as DriveLinkParser.ParseResult.Valid).fileId
        )
    }

    @Test
    fun driveLinkParser_acceptsRawFileIdAndRejectsInvalidInput() {
        val raw = DriveLinkParser.extractAndValidate("1AbCdEfGhIjKlMnOpQrStUv")
        assertTrue(raw is DriveLinkParser.ParseResult.Valid)

        val invalid = DriveLinkParser.extractAndValidate("https://example.com/not-a-drive-link")
        assertTrue(invalid is DriveLinkParser.ParseResult.Invalid)
    }

    @Test
    fun driveLinkParser_normalizesDriveImageUrlsAndDetectsLocalUris() {
        val fileId = "1AbCdEfGhIjKlMnOpQrStUvWxYz"
        val expectedPublic = "https://lh3.googleusercontent.com/d/$fileId=w1000"

        assertEquals(expectedPublic, DriveLinkParser.buildPublicImageUrl(fileId))
        assertEquals(
            expectedPublic,
            DriveLinkParser.normalizeImageUrl("https://drive.google.com/file/d/$fileId/view?usp=sharing")
        )
        assertEquals(
            expectedPublic,
            DriveLinkParser.normalizeImageUrl("https://drive.google.com/uc?export=view&id=$fileId")
        )
        assertEquals(
            expectedPublic,
            DriveLinkParser.normalizeImageUrl("https://drive.google.com/thumbnail?id=$fileId&sz=w800")
        )
        assertEquals(
            expectedPublic,
            DriveLinkParser.normalizeImageUrl(expectedPublic)
        )
        assertEquals(
            "https://cdn.example.com/art/cover.jpg",
            DriveLinkParser.normalizeImageUrl("https://cdn.example.com/art/cover.jpg")
        )

        // Fallback chain for Drive CDN resilience across phones
        val fallback1 = DriveLinkParser.fallbackImageUrlFor(expectedPublic)
        assertEquals("https://drive.google.com/thumbnail?id=$fileId&sz=w1000", fallback1)
        val fallback2 = DriveLinkParser.fallbackImageUrlFor(fallback1)
        assertEquals("https://drive.google.com/uc?export=view&id=$fileId", fallback2)

        // Local device URI detection
        assertTrue(DriveLinkParser.isLocalDeviceUri("file:///data/user/0/app/files/admin_covers/cover_1.jpg"))
        assertTrue(DriveLinkParser.isLocalDeviceUri("content://media/picker/0/photo/1"))
        assertFalse(DriveLinkParser.isLocalDeviceUri(expectedPublic))
        assertFalse(DriveLinkParser.isLocalDeviceUri(""))
        assertNull(DriveLinkParser.normalizeImageUrl("   "))
    }

    @Test
    fun lyricsParser_parsesLrcAndFindsActiveLine() {
        val lrc = """
            [00:05.50] First verse softly plays
            [00:12.00] Second line rises
            Plain un-timestamped note
        """.trimIndent()

        val parsed = LyricsParser.parse(lrc)
        assertEquals(3, parsed.size)
        assertEquals(5500L, parsed[0].timestampMs)
        assertEquals("First verse softly plays", parsed[0].text)
        assertEquals(12000L, parsed[1].timestampMs)
        assertNull(parsed[2].timestampMs)

        assertEquals(-1, LyricsParser.activeLineIndex(parsed, 2000L))
        assertEquals(0, LyricsParser.activeLineIndex(parsed, 6000L))
        assertEquals(1, LyricsParser.activeLineIndex(parsed, 15000L))
    }

    @Test
    fun lyricsParser_parsesDemoLrcLyricsSuccessfully() {
        val parsed = LyricsParser.parse(LyricsParser.DEMO_LRC_LYRICS)
        assertTrue(parsed.isNotEmpty())
        assertTrue(parsed.any { it.timestampMs != null })
        val activeAtTenSec = LyricsParser.activeLineIndex(parsed, 10000L)
        assertTrue(activeAtTenSec >= 0)
    }

    @Test
    fun bulkTrackParser_handlesPipeDashAndBareDriveLinks() {
        val raw = """
            Midnight Echo | https://drive.google.com/file/d/1AbCdEfGhIjKlMnOpQrStUvWxYz/view
            Dawn Pulse - https://drive.google.com/open?id=1ZyXwVuTsRqPoNmLkJiHgFeDcBa
            https://drive.google.com/file/d/1QwErTyUiOpAsDfGhJkLzXcVbNm/view
        """.trimIndent()

        val drafts = parseBulkTrackLines(raw)
        assertEquals(3, drafts.size)
        assertEquals("Midnight Echo", drafts[0].title)
        assertEquals("https://drive.google.com/file/d/1AbCdEfGhIjKlMnOpQrStUvWxYz/view", drafts[0].driveInput)
        assertEquals("Dawn Pulse", drafts[1].title)
        assertEquals("https://drive.google.com/open?id=1ZyXwVuTsRqPoNmLkJiHgFeDcBa", drafts[1].driveInput)
        assertEquals("Track 1", drafts[2].title)
        assertEquals("https://drive.google.com/file/d/1QwErTyUiOpAsDfGhJkLzXcVbNm/view", drafts[2].driveInput)
    }

    @Test
    fun streakEngine_tracksDailyStreakIncrementSameDayAndMissedDayReset() {
        val empty = UserListeningStats(userId = "u1")

        // Day 1: starts streak at 1 and unlocks first_note
        val day1 = StreakAchievementEngine.computeUpdate(
            existing = empty,
            userId = "u1",
            displayName = "Aria",
            addedListenMs = 60_000L,
            isNewSongPlay = true,
            todayKey = "2026-11-20",
            yesterdayKey = "2026-11-19"
        )
        assertEquals(1, day1.updatedStats.currentStreak)
        assertEquals(1, day1.updatedStats.longestStreak)
        assertTrue(day1.streakIncreasedToday)
        assertTrue(day1.newlyUnlockedBadges.any { it.id == "first_note" })

        // Same day second checkpoint: streak stays 1, does not re-trigger streak celebration
        val day1Again = StreakAchievementEngine.computeUpdate(
            existing = day1.updatedStats,
            userId = "u1",
            displayName = "Aria",
            addedListenMs = 120_000L,
            isNewSongPlay = false,
            todayKey = "2026-11-20",
            yesterdayKey = "2026-11-19"
        )
        assertEquals(1, day1Again.updatedStats.currentStreak)
        assertEquals(180_000L, day1Again.updatedStats.todayListenMs)
        assertFalse(day1Again.streakIncreasedToday)

        // Day 2 consecutive: increments to 2
        val day2 = StreakAchievementEngine.computeUpdate(
            existing = day1Again.updatedStats,
            userId = "u1",
            displayName = "Aria",
            addedListenMs = 60_000L,
            isNewSongPlay = true,
            todayKey = "2026-11-21",
            yesterdayKey = "2026-11-20"
        )
        assertEquals(2, day2.updatedStats.currentStreak)
        assertEquals(2, day2.updatedStats.longestStreak)
        assertTrue(day2.streakIncreasedToday)

        // Day 3 consecutive: increments to 3 and unlocks streak_3
        val day3 = StreakAchievementEngine.computeUpdate(
            existing = day2.updatedStats,
            userId = "u1",
            displayName = "Aria",
            addedListenMs = 60_000L,
            isNewSongPlay = true,
            todayKey = "2026-11-22",
            yesterdayKey = "2026-11-21",
            playlistsCount = 1,
            favouritesCount = 5
        )
        assertEquals(3, day3.updatedStats.currentStreak)
        assertTrue(day3.newlyUnlockedBadges.any { it.id == "streak_3" })
        assertTrue(day3.newlyUnlockedBadges.any { it.id == "curator" })
        assertTrue(day3.newlyUnlockedBadges.any { it.id == "superfan" })

        // Skipped days: resets currentStreak to 1 while keeping longestStreak = 3
        val afterGap = StreakAchievementEngine.computeUpdate(
            existing = day3.updatedStats,
            userId = "u1",
            displayName = "Aria",
            addedListenMs = 30_000L,
            isNewSongPlay = true,
            todayKey = "2026-11-26",
            yesterdayKey = "2026-11-25"
        )
        assertEquals(1, afterGap.updatedStats.currentStreak)
        assertEquals(3, afterGap.updatedStats.longestStreak)
        assertEquals("0m", StreakAchievementEngine.formatWatchTime(0L))
        assertEquals("1h 15m", StreakAchievementEngine.formatWatchTime(75 * 60_000L))
    }

    @Test
    fun responsiveWindowInfo_adaptsAcross320_360_393_432_TabletAndLandscapeConfigs() {
        // 1. Small phone: 320dp x 533dp portrait
        val small320 = calculateResponsiveWindowInfo(widthDp = 320, heightDp = 533, fontScale = 1.0f)
        assertEquals(WindowWidthSize.COMPACT_SMALL, small320.widthSize)
        assertEquals(WindowHeightSize.MEDIUM, small320.heightSize)
        assertTrue(small320.isSmallWidth)
        assertTrue(small320.isShortHeight)
        assertFalse(small320.useNavigationRail)
        assertEquals(12.dp, small320.horizontalPadding)
        assertEquals(1, small320.trophyGridColumns)
        assertTrue(small320.vinylPlatterSize <= 192.dp)

        // 2. Standard phone: 360dp x 780dp portrait
        val phone360 = calculateResponsiveWindowInfo(widthDp = 360, heightDp = 780, fontScale = 1.0f)
        assertEquals(WindowWidthSize.COMPACT, phone360.widthSize)
        assertEquals(WindowHeightSize.MEDIUM, phone360.heightSize)
        assertFalse(phone360.isSmallWidth)
        assertFalse(phone360.isShortHeight)
        assertEquals(20.dp, phone360.horizontalPadding)
        assertEquals(2, phone360.trophyGridColumns)

        // 3. Modern phone: 393dp x 851dp portrait (standard development phone)
        val phone393 = calculateResponsiveWindowInfo(widthDp = 393, heightDp = 851, fontScale = 1.0f)
        assertEquals(WindowWidthSize.COMPACT, phone393.widthSize)
        assertEquals(WindowHeightSize.MEDIUM, phone393.heightSize)
        assertEquals(20.dp, phone393.horizontalPadding)
        assertEquals(160.dp, phone393.mediaCardWidth)

        // 4. Large phone: 432dp x 936dp portrait
        val phone432 = calculateResponsiveWindowInfo(widthDp = 432, heightDp = 936, fontScale = 1.0f)
        assertEquals(WindowWidthSize.COMPACT, phone432.widthSize)
        assertEquals(WindowHeightSize.EXPANDED, phone432.heightSize)
        assertEquals(2, phone432.trophyGridColumns)

        // 5. Enlarged system font scale (1.35x) on 360dp phone
        val largeFont = calculateResponsiveWindowInfo(widthDp = 360, heightDp = 780, fontScale = 1.35f)
        assertTrue(largeFont.isLargeFontScale)
        assertEquals(1, largeFont.trophyGridColumns)

        // 6. Phone in Landscape: 780dp x 360dp
        val landscapePhone = calculateResponsiveWindowInfo(widthDp = 780, heightDp = 360, fontScale = 1.0f)
        assertEquals(WindowWidthSize.MEDIUM, landscapePhone.widthSize)
        assertEquals(WindowHeightSize.COMPACT, landscapePhone.heightSize)
        assertTrue(landscapePhone.isLandscape)
        assertTrue(landscapePhone.isShortHeight)
        assertTrue(landscapePhone.useNavigationRail)
        assertTrue(landscapePhone.vinylPlatterSize <= 180.dp)

        // 7. Tablet / Foldable Expanded: 960dp x 720dp
        val tablet = calculateResponsiveWindowInfo(widthDp = 960, heightDp = 720, fontScale = 1.0f)
        assertEquals(WindowWidthSize.EXPANDED, tablet.widthSize)
        assertTrue(tablet.isExpandedWidth)
        assertTrue(tablet.useNavigationRail)
        assertEquals(3, tablet.trophyGridColumns)
        assertEquals(32.dp, tablet.horizontalPadding)
    }

    @Test
    fun youtubeLinkParser_extractsIdsThumbnailsAndCanonicalUrls() {
        val watchRes = YouTubeLinkParser.extractAndValidate(
            "https://www.youtube.com/watch?v=dQw4w9WgXcQ&list=PL12345"
        )
        assertTrue(watchRes is YouTubeLinkParser.ParseResult.Valid)
        val validWatch = watchRes as YouTubeLinkParser.ParseResult.Valid
        assertEquals("dQw4w9WgXcQ", validWatch.videoId)
        assertEquals("https://www.youtube.com/watch?v=dQw4w9WgXcQ", validWatch.canonicalUrl)
        assertEquals("https://img.youtube.com/vi/dQw4w9WgXcQ/hqdefault.jpg", validWatch.thumbnailUrl)

        val shortRes = YouTubeLinkParser.extractAndValidate("https://youtu.be/AbCdEf12345?si=xyz")
        assertTrue(shortRes is YouTubeLinkParser.ParseResult.Valid)
        assertEquals("AbCdEf12345", (shortRes as YouTubeLinkParser.ParseResult.Valid).videoId)

        val shortsRes = YouTubeLinkParser.extractAndValidate("https://youtube.com/shorts/9XyZ_01-23A")
        assertTrue(shortsRes is YouTubeLinkParser.ParseResult.Valid)
        assertEquals("9XyZ_01-23A", (shortsRes as YouTubeLinkParser.ParseResult.Valid).videoId)

        val rawRes = YouTubeLinkParser.extractAndValidate("kJQP7kiw5Fk")
        assertTrue(rawRes is YouTubeLinkParser.ParseResult.Valid)
        assertEquals("kJQP7kiw5Fk", (rawRes as YouTubeLinkParser.ParseResult.Valid).videoId)

        val invalidRes = YouTubeLinkParser.extractAndValidate("https://example.com/not-youtube")
        assertTrue(invalidRes is YouTubeLinkParser.ParseResult.Invalid)
    }

    @Test
    fun streakEngine_unlocksOfflineDownloadAt30ContinuousDays() {
        val day0 = UserListeningStats(userId = "u1", currentStreak = 0, longestStreak = 0)
        assertFalse(StreakAchievementEngine.isOfflineDownloadUnlocked(day0))
        assertEquals(0, StreakAchievementEngine.offlineUnlockProgressDays(day0, "2026-11-24", "2026-11-23"))

        val day29 = UserListeningStats(
            userId = "u1",
            currentStreak = 29,
            longestStreak = 29,
            lastActiveDate = "2026-11-24"
        )
        assertFalse(StreakAchievementEngine.isOfflineDownloadUnlocked(day29))
        assertEquals(29, StreakAchievementEngine.offlineUnlockProgressDays(day29, "2026-11-24", "2026-11-23"))

        val day30 = day29.copy(currentStreak = 30, longestStreak = 30)
        assertTrue(StreakAchievementEngine.isOfflineDownloadUnlocked(day30))
        assertEquals(30, StreakAchievementEngine.offlineUnlockProgressDays(day30, "2026-11-24", "2026-11-23"))

        // Remains unlocked if longestStreak reached 30 even after a gap
        val afterGap = day30.copy(currentStreak = 1, longestStreak = 30, lastActiveDate = "2026-12-10")
        assertTrue(StreakAchievementEngine.isOfflineDownloadUnlocked(afterGap))
        assertEquals(30, StreakAchievementEngine.offlineUnlockProgressDays(afterGap, "2026-12-10", "2026-12-09"))
    }

    @Test
    fun appUpdateChecker_promptsOlderBuildsAndNeverRepeatsOnceUpdated() {
        val releaseV3 = AppReleaseConfig(
            latestVersionCode = 3,
            latestVersionName = "1.5.0",
            downloadUrl = "https://drive.google.com/uc?export=download&id=1AbCdEfGhIjKlMnOpQrStUv",
            releaseNotes = "New features and bug fixes",
            isMandatory = false,
            isActive = true
        )

        // Older build (code 2 < 3) gets prompted automatically on launch
        val olderResult = AppUpdateChecker.evaluate(
            config = releaseV3,
            installedVersionCode = 2,
            installedVersionName = "1.4.0",
            dismissedVersionCode = 0
        )
        assertTrue(olderResult is AppUpdateDecision.UpdateAvailable)

        // Once updated to build 3 (or newer), NEVER asks again even if mandatory or manual check
        val updatedResult = AppUpdateChecker.evaluate(
            config = releaseV3.copy(isMandatory = true),
            installedVersionCode = 3,
            installedVersionName = "1.5.0",
            dismissedVersionCode = 0,
            ignoreDismissed = true
        )
        assertEquals(AppUpdateDecision.UpToDate, updatedResult)

        // Optional update dismissed for v3 stays silent until v4 launches
        val dismissedV3 = AppUpdateChecker.evaluate(
            config = releaseV3,
            installedVersionCode = 2,
            installedVersionName = "1.4.0",
            dismissedVersionCode = 3
        )
        assertEquals(AppUpdateDecision.UpToDate, dismissedV3)

        val newerV4 = AppUpdateChecker.evaluate(
            config = releaseV3.copy(latestVersionCode = 4, latestVersionName = "1.6.0"),
            installedVersionCode = 2,
            installedVersionName = "1.4.0",
            dismissedVersionCode = 3
        )
        assertTrue(newerV4 is AppUpdateDecision.UpdateAvailable)

        // Mandatory update still blocks regular users even if dismissed, but admins can ALWAYS skip
        val mandatoryV3 = releaseV3.copy(isMandatory = true)
        val regularMandatory = AppUpdateChecker.evaluate(
            config = mandatoryV3,
            installedVersionCode = 2,
            installedVersionName = "1.4.0",
            dismissedVersionCode = 3,
            isAdmin = false
        )
        assertTrue(regularMandatory is AppUpdateDecision.UpdateAvailable)

        val adminSkippedMandatory = AppUpdateChecker.evaluate(
            config = mandatoryV3,
            installedVersionCode = 2,
            installedVersionName = "1.4.0",
            dismissedVersionCode = 3,
            isAdmin = true
        )
        assertEquals(AppUpdateDecision.UpToDate, adminSkippedMandatory)

        // Verified post-download APK install silences prompts for that release even if mandatory
        val verifiedInstallCompleted = AppUpdateChecker.evaluate(
            config = mandatoryV3,
            installedVersionCode = 2,
            installedVersionName = "1.4.0",
            dismissedVersionCode = 0,
            isAdmin = false,
            completedVersionCode = 3
        )
        assertEquals(AppUpdateDecision.UpToDate, verifiedInstallCompleted)

        // Paused release or invalid URL stays silent
        assertEquals(
            AppUpdateDecision.UpToDate,
            AppUpdateChecker.evaluate(releaseV3.copy(isActive = false), 2, "1.4.0")
        )
        assertNull(AppUpdateChecker.normalizeUpdateUrl("ftp://invalid.example.com/app.apk"))
        assertNull(AppUpdateChecker.normalizeUpdateUrl("http://insecure.example.com/app.apk"))

        // Same versionName with strictly higher build code (e.g. re-run workflow under v1.6.4)
        // MUST prompt for update; strictly higher installed versionName stays UpToDate
        assertTrue(
            AppUpdateChecker.evaluate(
                config = releaseV3.copy(latestVersionCode = 19, latestVersionName = "1.6.4"),
                installedVersionCode = 18,
                installedVersionName = "1.6.4",
                ignoreDismissed = true
            ) is AppUpdateDecision.UpdateAvailable
        )
        assertEquals(
            AppUpdateDecision.UpToDate,
            AppUpdateChecker.evaluate(
                config = releaseV3.copy(latestVersionCode = 19, latestVersionName = "1.6.4"),
                installedVersionCode = 19,
                installedVersionName = "1.6.4",
                ignoreDismissed = true
            )
        )
        assertEquals(
            AppUpdateDecision.UpToDate,
            AppUpdateChecker.evaluate(
                config = releaseV3.copy(latestVersionCode = 99, latestVersionName = "v1.6.2"),
                installedVersionCode = 9,
                installedVersionName = "1.7.0"
            )
        )
        assertEquals(-1, AppUpdateChecker.compareVersionNames("1.6.1", "1.6.2"))
        assertEquals(0, AppUpdateChecker.compareVersionNames("v1.6.2", "1.6.2"))
        assertEquals(1, AppUpdateChecker.compareVersionNames("1.6.10", "1.6.2"))

        // Screenshot URL preserved in UpdateAvailable decision
        val withScreenshot = AppUpdateChecker.evaluate(
            config = releaseV3.copy(screenshotUrl = "https://lh3.googleusercontent.com/d/1AbCdEfGhIjKlMnOpQrStUv=w1000"),
            installedVersionCode = 2,
            installedVersionName = "1.4.0"
        )
        assertTrue(withScreenshot is AppUpdateDecision.UpdateAvailable)
        assertEquals(
            "https://lh3.googleusercontent.com/d/1AbCdEfGhIjKlMnOpQrStUv=w1000",
            (withScreenshot as AppUpdateDecision.UpdateAvailable).config.screenshotUrl
        )

        // Google Drive links rewrite to drive.usercontent.google.com direct download URLs
        val expectedDirect =
            "https://drive.usercontent.google.com/download?id=1AbCdEfGhIjKlMnOpQrStUv&export=download&authuser=0&confirm=t"
        assertEquals(
            expectedDirect,
            AppUpdateChecker.resolveDirectDownloadUrl("https://drive.google.com/file/d/1AbCdEfGhIjKlMnOpQrStUv/view?usp=sharing")
        )
        assertEquals(
            expectedDirect,
            AppUpdateChecker.resolveDirectDownloadUrl("https://drive.google.com/uc?export=download&id=1AbCdEfGhIjKlMnOpQrStUv")
        )
        assertEquals(
            "https://play.google.com/store/apps/details?id=com.aistudio.originalmusic.krmvqt",
            AppUpdateChecker.resolveDirectDownloadUrl("https://play.google.com/store/apps/details?id=com.aistudio.originalmusic.krmvqt")
        )
    }

    @Test
    fun playerVisualStyle_exposesTenUniqueStylesWithSafeFallbackAndCycle() {
        val styles = PlayerVisualStyle.entries
        assertTrue("Expected at least 10 visual backdrop styles", styles.size >= 10)
        assertEquals(styles.size, styles.map { it.label }.distinct().size)
        assertEquals(styles.size, styles.map { it.subtitle }.distinct().size)

        // Round-trip DataStore serialization + unknown fallback
        styles.forEach { style ->
            assertEquals(style, PlayerVisualStyle.fromRaw(style.name))
            assertEquals(style, PlayerVisualStyle.fromRaw(style.name.lowercase()))
        }
        assertEquals(PlayerVisualStyle.COLOR_BUBBLES, PlayerVisualStyle.fromRaw(null))
        assertEquals(PlayerVisualStyle.COLOR_BUBBLES, PlayerVisualStyle.fromRaw("UNKNOWN_STYLE"))

        // Cycling visits every style and wraps cleanly back to start
        var cursor = styles.first()
        val visited = mutableSetOf<PlayerVisualStyle>()
        repeat(styles.size) {
            visited += cursor
            cursor = cursor.next()
        }
        assertEquals(styles.size, visited.size)
        assertEquals(styles.first(), cursor)
    }

    @Test
    fun gitHubReleaseResolver_detectsNewerApkReleaseAndRespectsPausedConfig() {
        val repo = GitHubReleaseResolver.extractOwnerRepo(
            "https://github.com/Bharathkrishna-76/resonance-releases/releases/download/v1.6.2/resonance-release.apk"
        )
        assertEquals("Bharathkrishna-76" to "resonance-releases", repo)
        assertNull(GitHubReleaseResolver.extractOwnerRepo("https://drive.google.com/file/d/abc123456789/view"))

        val activeBase = AppReleaseConfig(
            latestVersionCode = 9,
            latestVersionName = "1.6.2",
            downloadUrl = "https://github.com/Bharathkrishna-76/resonance-releases/releases/download/v1.6.2/resonance-release.apk",
            screenshotUrl = "https://lh3.googleusercontent.com/d/1AbCdEfGhIjKlMnOpQrStUv=w1000",
            releaseNotes = "Old notes",
            isMandatory = false,
            isActive = true
        )
        val latestJson = """
            {
              "tag_name": "v1.6.3",
              "draft": false,
              "body": "New 10 live Now Playing backdrops!",
              "assets": [
                {
                  "name": "resonance-release.apk",
                  "browser_download_url": "https://github.com/Bharathkrishna-76/resonance-releases/releases/download/v1.6.3/resonance-release.apk"
                }
              ]
            }
        """.trimIndent()

        val upgraded = GitHubReleaseResolver.mergeGitHubReleaseJson(
            baseConfig = activeBase,
            jsonBody = latestJson,
            installedVersionCode = 9,
            installedVersionName = "1.6.2"
        )!!
        assertEquals(10, upgraded.latestVersionCode)
        assertEquals("1.6.3", upgraded.latestVersionName)
        assertEquals(
            "https://github.com/Bharathkrishna-76/resonance-releases/releases/download/v1.6.3/resonance-release.apk",
            upgraded.downloadUrl
        )
        assertEquals(activeBase.screenshotUrl, upgraded.screenshotUrl)
        assertTrue(
            AppUpdateChecker.evaluate(upgraded, installedVersionCode = 9, installedVersionName = "1.6.2")
                is AppUpdateDecision.UpdateAvailable
        )

        // Standalone zero-paste mode (no Firestore release doc yet) extracts repo slug, root URL & Build code
        assertEquals(
            "Bharathkrishna-76" to "resonance-releases",
            GitHubReleaseResolver.extractOwnerRepo("Bharathkrishna-76/resonance-releases")
        )
        assertEquals(
            "Bharathkrishna-76" to "resonance-releases",
            GitHubReleaseResolver.extractOwnerRepo("https://github.com/Bharathkrishna-76/resonance-releases/")
        )
        val standaloneJson = """
            {
              "tag_name": "v1.6.5",
              "name": "Resonance v1.6.5 (Build 15)",
              "draft": false,
              "body": null,
              "assets": [
                {
                  "name": "resonance-release.apk",
                  "browser_download_url": "https://github.com/Bharathkrishna-76/resonance-releases/releases/download/v1.6.5/resonance-release.apk"
                }
              ]
            }
        """.trimIndent()
        val standalone = GitHubReleaseResolver.mergeGitHubReleaseJson(
            baseConfig = null,
            jsonBody = standaloneJson,
            installedVersionCode = 11,
            installedVersionName = "1.6.4",
            preferGitHubOverBase = true
        )!!
        assertEquals(15, standalone.latestVersionCode)
        assertEquals("1.6.5", standalone.latestVersionName)
        assertTrue(
            AppUpdateChecker.evaluate(standalone, installedVersionCode = 11, installedVersionName = "1.6.4")
                is AppUpdateDecision.UpdateAvailable
        )
        assertEquals(
            AppUpdateDecision.UpToDate,
            AppUpdateChecker.evaluate(standalone, installedVersionCode = 15, installedVersionName = "1.6.5")
        )

        // When workflow repo is baked in (preferGitHubOverBase = true), a stale paused Firestore doc
        // must NOT block live GitHub workflow updates
        val paused = activeBase.copy(isActive = false)
        assertEquals(
            paused,
            GitHubReleaseResolver.mergeGitHubReleaseJson(paused, latestJson, installedVersionCode = 9, preferGitHubOverBase = false)
        )
        val workflowOverride = GitHubReleaseResolver.mergeGitHubReleaseJson(
            baseConfig = paused,
            jsonBody = standaloneJson,
            installedVersionCode = 11,
            installedVersionName = "1.6.4",
            preferGitHubOverBase = true
        )!!
        assertTrue(workflowOverride.isActive)
        assertEquals(15, workflowOverride.latestVersionCode)

        // /releases list fallback skips drafts/no-APK releases and picks the newest APK release
        val listJson = """
            [
              { "tag_name": "v1.6.6", "name": "Draft", "draft": true, "assets": [] },
              {
                "tag_name": "v1.6.4",
                "name": "Resonance v1.6.4 (Build 22)",
                "draft": false,
                "body": "• Upgraded streak flame animation",
                "assets": [
                  {
                    "name": "resonance-release.apk",
                    "browser_download_url": "https://github.com/Bharathkrishna-76/resonance-releases/releases/download/v1.6.4/resonance-release.apk"
                  }
                ]
              }
            ]
        """.trimIndent()
        val fromList = GitHubReleaseResolver.mergeGitHubReleaseListJson(
            baseConfig = paused,
            jsonBody = listJson,
            installedVersionCode = 21,
            installedVersionName = "1.6.4",
            preferGitHubOverBase = true
        )!!
        assertEquals(22, fromList.latestVersionCode)
        assertTrue(
            AppUpdateChecker.evaluate(fromList, installedVersionCode = 21, installedVersionName = "1.6.4")
                is AppUpdateDecision.UpdateAvailable
        )
    }

    @Test
    fun interactiveAudioMath_calculatesBpmClampsSpeedPitchAndValidatesLoops() {
        // 500ms interval -> 120 BPM
        val bpm120 = com.example.service.InteractiveAudioMath.calculateBpmFromTaps(
            listOf(1000L, 1500L, 2000L, 2500L)
        )
        assertEquals(120, bpm120)
        assertEquals("Pop / Indie Bounce", com.example.service.InteractiveAudioMath.tempoMoodLabel(120))
        assertNull(com.example.service.InteractiveAudioMath.calculateBpmFromTaps(listOf(1000L)))

        assertEquals(0.5f, com.example.service.InteractiveAudioMath.clampSpeed(0.1f), 0.001f)
        assertEquals(2.0f, com.example.service.InteractiveAudioMath.clampSpeed(3.5f), 0.001f)
        assertEquals(0.6f, com.example.service.InteractiveAudioMath.clampPitch(0.2f), 0.001f)
        assertEquals(1.5f, com.example.service.InteractiveAudioMath.clampPitch(2.4f), 0.001f)

        assertFalse(com.example.service.InteractiveAudioMath.isValidLoopRange(null, 5000L))
        assertFalse(com.example.service.InteractiveAudioMath.isValidLoopRange(5000L, 5500L))
        assertTrue(com.example.service.InteractiveAudioMath.isValidLoopRange(5000L, 12000L))
    }
}


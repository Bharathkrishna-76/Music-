package com.example.domain

import androidx.compose.ui.unit.dp
import com.example.domain.drive.DriveLinkParser
import com.example.domain.lyrics.LyricsParser
import com.example.domain.model.UserListeningStats
import com.example.domain.streak.StreakAchievementEngine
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
}


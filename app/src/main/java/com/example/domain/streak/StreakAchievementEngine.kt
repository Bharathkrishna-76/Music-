package com.example.domain.streak

import com.example.domain.model.UserListeningStats
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class AchievementTier(val label: String) {
    BRONZE("Bronze"),
    SILVER("Silver"),
    GOLD("Gold"),
    DIAMOND("Diamond")
}

data class AchievementDefinition(
    val id: String,
    val title: String,
    val description: String,
    val tier: AchievementTier,
    val targetValue: Int,
    val unitLabel: String
)

data class AchievementProgress(
    val definition: AchievementDefinition,
    val currentValue: Int,
    val isUnlocked: Boolean
) {
    val fraction: Float
        get() = if (definition.targetValue <= 0) 1f
        else (currentValue.toFloat() / definition.targetValue.toFloat()).coerceIn(0f, 1f)
}

data class DaySlot(
    val dayKey: String,
    val shortLabel: String,
    val isToday: Boolean,
    val isCompleted: Boolean
)

data class StreakCelebration(
    val title: String,
    val subtitle: String,
    val streakDays: Int,
    val badge: AchievementDefinition? = null
)

data class StreakUpdateResult(
    val updatedStats: UserListeningStats,
    val streakIncreasedToday: Boolean,
    val newlyUnlockedBadges: List<AchievementDefinition>
)

object StreakAchievementEngine {

    const val DAILY_GOAL_MINUTES = 15
    const val DAILY_GOAL_MS = DAILY_GOAL_MINUTES * 60_000L
    const val OFFLINE_UNLOCK_STREAK_DAYS = 30

    val ALL_ACHIEVEMENTS: List<AchievementDefinition> = listOf(
        AchievementDefinition(
            id = "first_note",
            title = "First Note",
            description = "Play your first original composition",
            tier = AchievementTier.BRONZE,
            targetValue = 1,
            unitLabel = "plays"
        ),
        AchievementDefinition(
            id = "streak_3",
            title = "Spark Ignited",
            description = "Maintain a 3-day listening streak",
            tier = AchievementTier.BRONZE,
            targetValue = 3,
            unitLabel = "days"
        ),
        AchievementDefinition(
            id = "listen_15m",
            title = "Daily Rhythm",
            description = "Reach 15 minutes of total listening time",
            tier = AchievementTier.BRONZE,
            targetValue = 15,
            unitLabel = "min"
        ),
        AchievementDefinition(
            id = "curator",
            title = "Playlist Curator",
            description = "Create your own personal playlist",
            tier = AchievementTier.BRONZE,
            targetValue = 1,
            unitLabel = "playlists"
        ),
        AchievementDefinition(
            id = "streak_7",
            title = "Week Warrior",
            description = "Keep your daily flame alive for 7 straight days",
            tier = AchievementTier.SILVER,
            targetValue = 7,
            unitLabel = "days"
        ),
        AchievementDefinition(
            id = "listen_60m",
            title = "Audiophile Hour",
            description = "Log 60 minutes of studio listening time",
            tier = AchievementTier.SILVER,
            targetValue = 60,
            unitLabel = "min"
        ),
        AchievementDefinition(
            id = "superfan",
            title = "True Superfan",
            description = "Heart 5 or more favourite tracks",
            tier = AchievementTier.SILVER,
            targetValue = 5,
            unitLabel = "favourites"
        ),
        AchievementDefinition(
            id = "streak_14",
            title = "Flame Keeper",
            description = "Achieve a 14-day uninterrupted listening streak",
            tier = AchievementTier.GOLD,
            targetValue = 14,
            unitLabel = "days"
        ),
        AchievementDefinition(
            id = "listen_300m",
            title = "Studio Devotee",
            description = "Accumulate 5 hours (300 min) of listening",
            tier = AchievementTier.GOLD,
            targetValue = 300,
            unitLabel = "min"
        ),
        AchievementDefinition(
            id = "streak_30",
            title = "Monthly Legend",
            description = "Complete a 30-day continuous streak to unlock private in-app offline downloads",
            tier = AchievementTier.DIAMOND,
            targetValue = 30,
            unitLabel = "days"
        )
    )

    fun dateKeyForMillis(epochMs: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date(epochMs))
    }

    fun yesterdayKeyForMillis(epochMs: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply {
            timeInMillis = epochMs
            add(Calendar.DAY_OF_YEAR, -1)
        }
        return dateKeyForMillis(cal.timeInMillis)
    }

    fun last7DaySlots(
        activeDays: List<String>,
        todayEpochMs: Long = System.currentTimeMillis()
    ): List<DaySlot> {
        val activeSet = activeDays.toSet()
        val dayFmt = SimpleDateFormat("EEE", Locale.US)
        val result = mutableListOf<DaySlot>()
        for (offset in 6 downTo 0) {
            val cal = Calendar.getInstance().apply {
                timeInMillis = todayEpochMs
                add(Calendar.DAY_OF_YEAR, -offset)
            }
            val key = dateKeyForMillis(cal.timeInMillis)
            val label = dayFmt.format(cal.time).take(1)
            result.add(
                DaySlot(
                    dayKey = key,
                    shortLabel = label,
                    isToday = offset == 0,
                    isCompleted = activeSet.contains(key)
                )
            )
        }
        return result
    }

    fun effectiveCurrentStreak(
        stats: UserListeningStats,
        todayKey: String = dateKeyForMillis(),
        yesterdayKey: String = yesterdayKeyForMillis()
    ): Int {
        return if (stats.lastActiveDate == todayKey || stats.lastActiveDate == yesterdayKey) {
            stats.currentStreak
        } else {
            0
        }
    }

    fun effectiveTodayListenMs(
        stats: UserListeningStats,
        todayKey: String = dateKeyForMillis()
    ): Long {
        return if (stats.todayDate == todayKey) stats.todayListenMs else 0L
    }

    /**
     * Unlocks private in-app offline downloads once a listener completes a 30-day continuous streak.
     */
    fun isOfflineDownloadUnlocked(stats: UserListeningStats): Boolean {
        return maxOf(stats.longestStreak, stats.currentStreak) >= OFFLINE_UNLOCK_STREAK_DAYS ||
            stats.unlockedBadges.contains("streak_30")
    }

    fun offlineUnlockProgressDays(
        stats: UserListeningStats,
        todayKey: String = dateKeyForMillis(),
        yesterdayKey: String = yesterdayKeyForMillis()
    ): Int {
        if (isOfflineDownloadUnlocked(stats)) return OFFLINE_UNLOCK_STREAK_DAYS
        return maxOf(effectiveCurrentStreak(stats, todayKey, yesterdayKey), stats.longestStreak)
            .coerceIn(0, OFFLINE_UNLOCK_STREAK_DAYS)
    }

    fun evaluateAchievements(
        stats: UserListeningStats,
        playlistsCount: Int = 0,
        favouritesCount: Int = 0
    ): List<AchievementProgress> {
        val persistedSet = stats.unlockedBadges.toSet()
        val totalMinutes = (stats.totalListenMs / 60_000L).toInt()
        val bestStreak = maxOf(stats.longestStreak, stats.currentStreak)

        return ALL_ACHIEVEMENTS.map { def ->
            val currentVal = when (def.id) {
                "first_note" -> stats.totalSongsPlayed
                "streak_3", "streak_7", "streak_14", "streak_30" -> bestStreak
                "listen_15m", "listen_60m", "listen_300m" -> totalMinutes
                "curator" -> playlistsCount
                "superfan" -> favouritesCount
                else -> 0
            }
            val unlocked = persistedSet.contains(def.id) || currentVal >= def.targetValue
            AchievementProgress(
                definition = def,
                currentValue = currentVal.coerceAtMost(def.targetValue),
                isUnlocked = unlocked
            )
        }
    }

    fun computeUpdate(
        existing: UserListeningStats,
        userId: String,
        displayName: String,
        addedListenMs: Long,
        isNewSongPlay: Boolean,
        todayKey: String = dateKeyForMillis(),
        yesterdayKey: String = yesterdayKeyForMillis(),
        playlistsCount: Int = 0,
        favouritesCount: Int = 0
    ): StreakUpdateResult {
        val safeAddedMs = addedListenMs.coerceIn(0L, 300_000L)
        val previousActiveDate = existing.lastActiveDate

        val (newCurrentStreak, streakIncreasedToday) = when {
            previousActiveDate == todayKey -> {
                existing.currentStreak.coerceAtLeast(1) to false
            }
            previousActiveDate == yesterdayKey -> {
                (existing.currentStreak + 1) to true
            }
            else -> {
                1 to true
            }
        }

        val newLongestStreak = maxOf(existing.longestStreak, newCurrentStreak)
        val newTodayListenMs = if (existing.todayDate == todayKey) {
            (existing.todayListenMs + safeAddedMs).coerceAtMost(86_400_000L)
        } else {
            safeAddedMs
        }
        val newTotalListenMs = (existing.totalListenMs + safeAddedMs).coerceAtMost(900_000_000_000L)
        val newTotalSongs = existing.totalSongsPlayed + if (isNewSongPlay) 1 else 0
        val mergedDays = (existing.activeDays + todayKey).distinct().sorted().takeLast(30)

        val candidate = existing.copy(
            userId = userId,
            displayName = displayName.ifBlank { existing.displayName }.ifBlank { "Listener" }.take(100),
            currentStreak = newCurrentStreak,
            longestStreak = newLongestStreak,
            lastActiveDate = todayKey,
            totalListenMs = newTotalListenMs,
            todayListenMs = newTodayListenMs,
            todayDate = todayKey,
            totalSongsPlayed = newTotalSongs,
            activeDays = mergedDays
        )

        val previouslyUnlocked = existing.unlockedBadges.toSet()
        val evaluated = evaluateAchievements(
            stats = candidate,
            playlistsCount = playlistsCount,
            favouritesCount = favouritesCount
        )
        val newlyUnlocked = evaluated
            .filter { it.isUnlocked && !previouslyUnlocked.contains(it.definition.id) }
            .map { it.definition }

        val allUnlockedIds = (previouslyUnlocked + evaluated.filter { it.isUnlocked }.map { it.definition.id })
            .distinct()
            .take(50)

        return StreakUpdateResult(
            updatedStats = candidate.copy(unlockedBadges = allUnlockedIds),
            streakIncreasedToday = streakIncreasedToday,
            newlyUnlockedBadges = newlyUnlocked
        )
    }

    fun formatWatchTime(ms: Long): String {
        val totalMinutes = (ms / 60_000L).coerceAtLeast(0L)
        val hours = totalMinutes / 60L
        val mins = totalMinutes % 60L
        return when {
            hours > 0L -> "${hours}h ${mins}m"
            totalMinutes > 0L -> "${totalMinutes}m"
            ms >= 1000L -> "${ms / 1000L}s"
            else -> "0m"
        }
    }
}

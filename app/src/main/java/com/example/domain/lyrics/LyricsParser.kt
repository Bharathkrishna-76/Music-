package com.example.domain.lyrics

import com.example.domain.model.LyricLine

object LyricsParser {

    private val lrcLineRegex = Regex("""^\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]\s*(.*)$""")

    fun parse(rawLyrics: String): List<LyricLine> {
        if (rawLyrics.isBlank()) return emptyList()
        return rawLyrics.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { line ->
                val match = lrcLineRegex.matchEntire(line)
                if (match != null) {
                    val mins = match.groupValues[1].toLongOrNull() ?: 0L
                    val secs = match.groupValues[2].toLongOrNull() ?: 0L
                    val fracStr = match.groupValues[3]
                    val millis = when (fracStr.length) {
                        1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                        2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                        3 -> fracStr.toLongOrNull() ?: 0L
                        else -> 0L
                    }
                    val totalMs = (mins * 60_000L) + (secs * 1000L) + millis
                    LyricLine(timestampMs = totalMs, text = match.groupValues[4].trim())
                } else {
                    LyricLine(timestampMs = null, text = line)
                }
            }
    }

    fun activeLineIndex(lines: List<LyricLine>, positionMs: Long): Int {
        var activeIdx = -1
        for (i in lines.indices) {
            val ts = lines[i].timestampMs ?: continue
            if (ts <= positionMs) {
                activeIdx = i
            } else {
                break
            }
        }
        return activeIdx
    }

    val DEMO_LRC_LYRICS = """
        [00:00.00] ♪ Instrumental Intro ♪
        [00:07.50] Floating through the obsidian sky
        [00:14.20] Chasing melodies where echoes lie
        [00:21.00] Resonance is waking in the air
        [00:28.40] Electric pulses moving everywhere
        [00:35.80] In harmony we find our peace
        [00:43.00] When the rhythms never cease
        [00:50.20] Violet lights begin to shine
        [00:57.60] Every chord is yours and mine
        [01:05.00] ♪ Instrumental Interlude ♪
        [01:18.00] Deep into the night we dream
        [01:25.50] Flowing like a crystal stream
        [01:33.00] In this sound we will remain
        [01:40.00] Free from sorrow, free from pain
        [01:48.00] ♪ Outro Fade ♪
    """.trimIndent()
}

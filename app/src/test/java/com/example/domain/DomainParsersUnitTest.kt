package com.example.domain

import com.example.domain.drive.DriveLinkParser
import com.example.domain.lyrics.LyricsParser
import org.junit.Assert.assertEquals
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
}

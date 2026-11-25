package com.example.domain.youtube

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Pure YouTube URL / Video ID parser, automatic thumbnail builder, and lightweight oEmbed metadata fetcher.
 */
object YouTubeLinkParser {

    sealed interface ParseResult {
        data class Valid(
            val videoId: String,
            val canonicalUrl: String,
            val thumbnailUrl: String
        ) : ParseResult

        data class Invalid(val reason: String) : ParseResult
    }

    data class OEmbedMetadata(
        val title: String?,
        val authorName: String?,
        val thumbnailUrl: String?
    )

    private val videoIdPattern = Regex("""^[A-Za-z0-9_-]{11}$""")
    private val watchParamPattern = Regex("""[?&]v=([A-Za-z0-9_-]{11})""")
    private val shortOrPathPattern = Regex(
        """(?:youtu\.be/|youtube\.com/(?:shorts/|embed/|live/|v/))([A-Za-z0-9_-]{11})""",
        RegexOption.IGNORE_CASE
    )

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    fun extractAndValidate(input: String): ParseResult {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) {
            return ParseResult.Invalid("Paste a YouTube video link or 11-character video ID.")
        }

        val id = extractVideoId(trimmed)
            ?: return ParseResult.Invalid("Could not recognize a valid YouTube video URL or ID.")

        return ParseResult.Valid(
            videoId = id,
            canonicalUrl = buildWatchUrl(id),
            thumbnailUrl = buildThumbnailUrl(id)
        )
    }

    fun extractVideoId(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        if (videoIdPattern.matches(trimmed)) return trimmed

        watchParamPattern.find(trimmed)?.groupValues?.getOrNull(1)?.let { return it }
        shortOrPathPattern.find(trimmed)?.groupValues?.getOrNull(1)?.let { return it }
        return null
    }

    fun buildWatchUrl(videoId: String): String =
        "https://www.youtube.com/watch?v=${videoId.trim()}"

    /**
     * `hqdefault.jpg` (480x360) is guaranteed to exist for every public YouTube video & Short.
     */
    fun buildThumbnailUrl(videoId: String): String =
        "https://img.youtube.com/vi/${videoId.trim()}/hqdefault.jpg"

    /**
     * Optional best-effort oEmbed lookup to auto-fill video title and channel name when pasting a link.
     */
    suspend fun fetchOEmbedMetadata(canonicalUrl: String): OEmbedMetadata? = withContext(Dispatchers.IO) {
        runCatching {
            val encoded = URLEncoder.encode(canonicalUrl, "UTF-8")
            val req = Request.Builder()
                .url("https://www.youtube.com/oembed?url=$encoded&format=json")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val raw = resp.body?.string().orEmpty()
                if (raw.isBlank()) return@use null
                val json = JSONObject(raw)
                OEmbedMetadata(
                    title = json.optString("title").takeIf { it.isNotBlank() },
                    authorName = json.optString("author_name").takeIf { it.isNotBlank() },
                    thumbnailUrl = json.optString("thumbnail_url").takeIf { it.isNotBlank() }
                )
            }
        }.getOrNull()
    }
}

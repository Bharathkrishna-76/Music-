package com.example.domain.drive

object DriveLinkParser {

    private val fileDRegex = Regex("""/file/d/([a-zA-Z0-9_-]{10,128})""")
    private val lh3DRegex = Regex("""lh3\.googleusercontent\.com/d/([a-zA-Z0-9_-]{10,128})""")
    private val queryIdRegex = Regex("""[?&]id=([a-zA-Z0-9_-]{10,128})""")
    private val rawIdRegex = Regex("""^[a-zA-Z0-9_-]{10,128}$""")

    sealed interface ParseResult {
        data class Valid(val fileId: String) : ParseResult
        data class Invalid(val reason: String) : ParseResult
    }

    fun extractAndValidate(input: String): ParseResult {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) {
            return ParseResult.Invalid("Please enter a Google Drive link or file ID.")
        }

        val extracted = when {
            rawIdRegex.matches(trimmed) -> trimmed
            else -> {
                fileDRegex.find(trimmed)?.groupValues?.getOrNull(1)
                    ?: lh3DRegex.find(trimmed)?.groupValues?.getOrNull(1)
                    ?: queryIdRegex.find(trimmed)?.groupValues?.getOrNull(1)
            }
        }

        return if (extracted != null && rawIdRegex.matches(extracted)) {
            ParseResult.Valid(extracted)
        } else {
            ParseResult.Invalid(
                "Could not extract a valid Google Drive file ID. Use a Drive sharing link (/file/d/ID/view) or file ID."
            )
        }
    }

    /**
     * Used ONLY in explicit prototype Public Drive-Link Testing Mode.
     * Never exposed to public listener UI.
     */
    fun buildPublicTestingStreamUrl(fileId: String): String =
        "https://drive.google.com/uc?export=download&id=$fileId"

    /**
     * Direct public HTTPS image URL served by Google's image CDN for publicly readable Drive files.
     * Works reliably across all Android devices in Coil without HTML preview interstitials.
     */
    fun buildPublicImageUrl(fileId: String, maxWidthPx: Int = 1000): String =
        "https://lh3.googleusercontent.com/d/${fileId.trim()}=w$maxWidthPx"

    /**
     * Secondary fallback URL for publicly readable Google Drive cover images.
     */
    fun buildFallbackDriveThumbnailUrl(fileId: String, maxWidthPx: Int = 1000): String =
        "https://drive.google.com/thumbnail?id=${fileId.trim()}&sz=w$maxWidthPx"

    fun isLocalDeviceUri(url: String?): Boolean {
        val trimmed = url?.trim().orEmpty()
        return trimmed.startsWith("file://", ignoreCase = true) ||
            trimmed.startsWith("content://", ignoreCase = true)
    }

    /**
     * Normalizes any cover image URL so Google Drive share links (/file/d/ID/view, uc?id=ID,
     * open?id=ID, thumbnail?id=ID, drive.usercontent.google.com, or raw Drive IDs) resolve to a
     * direct HTTPS image URL usable on every mobile.
     */
    fun normalizeImageUrl(rawUrl: String?): String? {
        val trimmed = rawUrl?.trim().orEmpty()
        if (trimmed.isEmpty()) return null

        // Already a direct Google image CDN URL
        if (trimmed.startsWith("https://lh3.googleusercontent.com/d/", ignoreCase = true)) {
            return trimmed
        }

        // Convert raw Drive file ID or any Google Drive share/view/download/thumbnail URL to direct CDN image URL
        if (rawIdRegex.matches(trimmed)) {
            return buildPublicImageUrl(trimmed)
        }
        if (trimmed.contains("drive.google.com", ignoreCase = true) ||
            trimmed.contains("docs.google.com", ignoreCase = true) ||
            trimmed.contains("drive.usercontent.google.com", ignoreCase = true) ||
            trimmed.contains("googleusercontent.com", ignoreCase = true)
        ) {
            val parsed = extractAndValidate(trimmed)
            if (parsed is ParseResult.Valid) {
                return buildPublicImageUrl(parsed.fileId)
            }
        }

        // Allow standard HTTPS/HTTP URLs
        if (trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true)
        ) {
            return trimmed
        }

        // Keep local URIs intact for caller-side existence checks (never publish to Firestore)
        if (isLocalDeviceUri(trimmed)) {
            return trimmed
        }

        return null
    }

    /**
     * Returns alternate CDN fallback URLs so Coil seamlessly retries across Drive & YouTube endpoints
     * when a mobile network blocks or rate-limits the primary image host.
     */
    fun fallbackImageUrlFor(normalizedUrl: String?): String? {
        val trimmed = normalizedUrl?.trim().orEmpty()
        if (trimmed.isEmpty()) return null

        val lh3Match = lh3DRegex.find(trimmed)?.groupValues?.getOrNull(1)
        if (lh3Match != null) {
            return buildFallbackDriveThumbnailUrl(lh3Match)
        }
        if (trimmed.contains("drive.google.com/thumbnail", ignoreCase = true)) {
            val idMatch = queryIdRegex.find(trimmed)?.groupValues?.getOrNull(1)
            if (idMatch != null) {
                return "https://drive.google.com/uc?export=view&id=$idMatch"
            }
        }
        if (trimmed.contains("drive.google.com/uc", ignoreCase = true)) {
            val idMatch = queryIdRegex.find(trimmed)?.groupValues?.getOrNull(1)
            if (idMatch != null) {
                return "https://drive.usercontent.google.com/download?id=$idMatch&export=view"
            }
        }
        if (trimmed.contains("i.ytimg.com/vi/", ignoreCase = true) && trimmed.endsWith("/maxresdefault.jpg", ignoreCase = true)) {
            return trimmed.substringBeforeLast("/") + "/hqdefault.jpg"
        }
        return null
    }
}

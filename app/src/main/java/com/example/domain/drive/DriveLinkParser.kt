package com.example.domain.drive

object DriveLinkParser {

    private val fileDRegex = Regex("""/file/d/([a-zA-Z0-9_-]{10,128})""")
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
}

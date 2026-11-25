package com.example.data.remote

import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.util.Log
import androidx.exifinterface.media.ExifInterface
import com.example.domain.drive.DriveLinkParser
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.FileInputStream
import java.io.IOException
import java.net.URLEncoder
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Result of requesting Google Drive OAuth2 authorization via Play Services Identity AuthorizationClient.
 */
sealed interface DriveAuthResult {
    data class Authorized(val accessToken: String) : DriveAuthResult
    data class NeedsUserConsent(val intentSender: IntentSender) : DriveAuthResult
    data class Failed(val message: String) : DriveAuthResult
}

data class CompressedImageResult(
    val bytes: ByteArray,
    val width: Int,
    val height: Int,
    val originalBytes: Long,
    val compressedBytes: Long,
    val mimeType: String = "image/jpeg"
) {
    fun formatSavingsLabel(): String {
        val origKb = (originalBytes / 1024L).coerceAtLeast(1L)
        val compKb = (compressedBytes / 1024L).coerceAtLeast(1L)
        val origLabel = if (origKb >= 1024L) {
            String.format(Locale.US, "%.1f MB", origKb / 1024f)
        } else {
            "${origKb} KB"
        }
        return if (originalBytes > compressedBytes) {
            "Compressed $origLabel -> ${compKb} KB • Stored on Drive"
        } else {
            "Optimized ${compKb} KB • Stored on Drive"
        }
    }
}

data class LocalAudioMetadata(
    val uri: Uri,
    val displayName: String,
    val suggestedTitle: String,
    val durationSeconds: Long,
    val sizeBytes: Long,
    val mimeType: String
)

data class DriveCoverUploadResult(
    val fileId: String,
    val publicImageUrl: String,
    val savingsLabel: String
)

data class DriveAudioUploadResult(
    val fileId: String,
    val fileName: String,
    val suggestedTitle: String,
    val durationSeconds: Long,
    val sizeBytes: Long
)

data class DriveApkUploadResult(
    val fileId: String,
    val fileName: String,
    val sizeBytes: Long,
    val downloadUrl: String,
    val apkVersionCode: Int? = null,
    val apkVersionName: String? = null
)

object GoogleDriveAuthManager {

    private const val TAG = "DriveAuthManager"
    const val DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"

    suspend fun requestAccessToken(context: Context): DriveAuthResult {
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(DRIVE_FILE_SCOPE)))
            .build()

        return suspendCancellableCoroutine { cont ->
            Identity.getAuthorizationClient(context)
                .authorize(request)
                .addOnSuccessListener { result ->
                    if (!cont.isActive) return@addOnSuccessListener
                    val pendingIntent = result.pendingIntent
                    val token = result.accessToken
                    when {
                        result.hasResolution() && pendingIntent != null -> {
                            cont.resume(DriveAuthResult.NeedsUserConsent(pendingIntent.intentSender))
                        }
                        !token.isNullOrBlank() -> {
                            cont.resume(DriveAuthResult.Authorized(token))
                        }
                        else -> {
                            cont.resume(
                                DriveAuthResult.Failed(
                                    "Google Drive authorization did not return an access token. Please try again."
                                )
                            )
                        }
                    }
                }
                .addOnFailureListener { err ->
                    if (!cont.isActive) return@addOnFailureListener
                    Log.w(TAG, "Drive authorization failed", err)
                    cont.resume(
                        DriveAuthResult.Failed(
                            err.localizedMessage ?: "Unable to connect to Google Drive. Check Google Play Services."
                        )
                    )
                }
        }
    }

    fun extractTokenFromConsentResult(context: Context, data: Intent?): DriveAuthResult {
        if (data == null) {
            return DriveAuthResult.Failed("Google Drive permission was cancelled.")
        }
        return runCatching {
            val authResult = Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(data)
            val token = authResult.accessToken
            if (!token.isNullOrBlank()) {
                DriveAuthResult.Authorized(token)
            } else {
                DriveAuthResult.Failed("Google Drive did not grant an access token.")
            }
        }.getOrElse { err ->
            Log.w(TAG, "Failed extracting Drive token from consent result", err)
            DriveAuthResult.Failed(err.localizedMessage ?: "Google Drive authorization failed.")
        }
    }
}

object ImageCompressionUtil {

    private const val MAX_DIMENSION_PX = 1024
    private const val TARGET_MAX_BYTES = 260 * 1024 // ~260 KB fast-loading cover art
    private const val MAX_RAW_READ_BYTES = 40 * 1024 * 1024 // 40 MB safety cap

    /**
     * Reads and decodes a picked image URI cleanly in a single pass so temporary Android Photo Picker
     * / MIUI / HyperOS URI permissions never fail on repeated stream opens.
     */
    suspend fun loadOrientedBitmap(
        context: Context,
        uri: Uri,
        maxEdgePx: Int = 2048
    ): Pair<Bitmap, Long> = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver

        // Single-pass byte read with ParcelFileDescriptor fallback
        val rawBytes: ByteArray? = runCatching {
            resolver.openInputStream(uri)?.use { input -> readBoundedBytes(input) }
        }.getOrNull() ?: runCatching {
            resolver.openFileDescriptor(uri, "r")?.use { pfd ->
                FileInputStream(pfd.fileDescriptor).use { input -> readBoundedBytes(input) }
            }
        }.getOrNull()

        if (rawBytes != null && rawBytes.isNotEmpty()) {
            val decoded = decodeSampledFromBytes(rawBytes, maxEdgePx)
            if (decoded != null) {
                val orientation = runCatching {
                    ByteArrayInputStream(rawBytes).use { stream ->
                        ExifInterface(stream).getAttributeInt(
                            ExifInterface.TAG_ORIENTATION,
                            ExifInterface.ORIENTATION_NORMAL
                        )
                    }
                }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

                val oriented = applyExifOrientation(decoded, orientation)
                if (oriented !== decoded) decoded.recycle()
                return@withContext oriented to rawBytes.size.toLong()
            }
        }

        // Fallback for HEIC / AVIF / HDR / OEM gallery URIs via ImageDecoder (API 28+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val decoded = runCatching {
                val source = if (rawBytes != null && rawBytes.isNotEmpty()) {
                    ImageDecoder.createSource(java.nio.ByteBuffer.wrap(rawBytes))
                } else {
                    ImageDecoder.createSource(resolver, uri)
                }
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val w = info.size.width
                    val h = info.size.height
                    val largest = max(w, h)
                    if (largest > maxEdgePx && largest > 0) {
                        val scale = maxEdgePx.toFloat() / largest.toFloat()
                        decoder.setTargetSize(
                            (w * scale).roundToInt().coerceAtLeast(1),
                            (h * scale).roundToInt().coerceAtLeast(1)
                        )
                    }
                }
            }.getOrNull()

            if (decoded != null) {
                val origSize = rawBytes?.size?.toLong()?.takeIf { it > 0L }
                    ?: runCatching {
                        resolver.openAssetFileDescriptor(uri, "r")?.use { it.length.takeIf { l -> l > 0L } }
                    }.getOrNull()
                    ?: 0L
                return@withContext decoded to origSize
            }
        }

        throw IOException("Unable to read selected image. Please choose a JPG, PNG, or WebP photo from your gallery.")
    }

    private fun readBoundedBytes(input: java.io.InputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        var total = 0
        while (true) {
            val read = input.read(buf)
            if (read == -1) break
            total += read
            if (total > MAX_RAW_READ_BYTES) {
                throw IOException("Selected image is too large (over 40 MB).")
            }
            out.write(buf, 0, read)
        }
        return out.toByteArray()
    }

    private fun decodeSampledFromBytes(rawBytes: ByteArray, maxEdgePx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        val srcW = bounds.outWidth
        val srcH = bounds.outHeight
        if (srcW <= 0 || srcH <= 0) return null

        var sampleSize = 1
        while ((srcW / sampleSize) > maxEdgePx * 2 || (srcH / sampleSize) > maxEdgePx * 2) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, opts)
    }

    /**
     * Downscales [bitmap] to <= 1024px and adaptively compresses to JPEG (< 260 KB).
     * Does NOT recycle the caller's [bitmap].
     */
    suspend fun compressBitmapToJpeg(
        bitmap: Bitmap,
        originalBytes: Long = 0L
    ): CompressedImageResult = withContext(Dispatchers.IO) {
        val largestSide = max(bitmap.width, bitmap.height)
        val scaledBitmap = if (largestSide > MAX_DIMENSION_PX) {
            val scale = MAX_DIMENSION_PX.toFloat() / largestSide.toFloat()
            val targetW = (bitmap.width * scale).roundToInt().coerceAtLeast(1)
            val targetH = (bitmap.height * scale).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
        } else {
            bitmap
        }

        val qualities = intArrayOf(82, 72, 62, 52)
        var finalBytes = ByteArray(0)
        val outWidth = scaledBitmap.width
        val outHeight = scaledBitmap.height

        try {
            for (q in qualities) {
                val baos = ByteArrayOutputStream()
                scaledBitmap.compress(Bitmap.CompressFormat.JPEG, q, baos)
                finalBytes = baos.toByteArray()
                if (finalBytes.size <= TARGET_MAX_BYTES) break
            }
        } finally {
            if (scaledBitmap !== bitmap) {
                scaledBitmap.recycle()
            }
        }

        CompressedImageResult(
            bytes = finalBytes,
            width = outWidth,
            height = outHeight,
            originalBytes = if (originalBytes > 0L) originalBytes else finalBytes.size.toLong(),
            compressedBytes = finalBytes.size.toLong()
        )
    }

    suspend fun compressUriToJpeg(context: Context, uri: Uri): CompressedImageResult = withContext(Dispatchers.IO) {
        val (bitmap, originalBytes) = loadOrientedBitmap(context, uri, maxEdgePx = MAX_DIMENSION_PX * 2)
        try {
            compressBitmapToJpeg(bitmap, originalBytes)
        } finally {
            bitmap.recycle()
        }
    }

    fun rotateBitmap90(bitmap: Bitmap): Bitmap {
        val matrix = Matrix().apply { postRotate(90f) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}

object AudioMetadataUtil {

    private const val MAX_AUDIO_FILE_BYTES = 250L * 1024L * 1024L // 250 MB guard
    private val audioExtensions = setOf("mp3", "m4a", "wav", "flac", "ogg", "aac", "opus", "mp4", "webm")

    suspend fun inspectAudioUri(context: Context, uri: Uri): LocalAudioMetadata = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        var displayName = "track_${System.currentTimeMillis()}.mp3"
        var sizeBytes = -1L

        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) {
                    cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { displayName = it }
                }
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                    sizeBytes = cursor.getLong(sizeIdx)
                }
            }
        }

        if (sizeBytes <= 0L) {
            sizeBytes = resolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
        }

        if (sizeBytes > MAX_AUDIO_FILE_BYTES) {
            throw IOException("Audio file exceeds the 250 MB upload limit.")
        }

        val detectedMime = resolver.getType(uri)?.lowercase(Locale.US).orEmpty()
        val ext = displayName.substringAfterLast('.', "").lowercase(Locale.US)
        val isAudio = detectedMime.startsWith("audio/") || ext in audioExtensions
        if (!isAudio) {
            throw IOException("Selected file \"$displayName\" is not a supported audio track.")
        }

        val resolvedMime = when {
            detectedMime.startsWith("audio/") -> detectedMime
            ext == "mp3" -> "audio/mpeg"
            ext == "m4a" || ext == "aac" -> "audio/mp4"
            ext == "wav" -> "audio/wav"
            ext == "flac" -> "audio/flac"
            ext == "ogg" || ext == "opus" -> "audio/ogg"
            else -> "audio/mpeg"
        }

        val cleanedFileNameTitle = displayName
            .substringBeforeLast('.')
            .replace('_', ' ')
            .replace(Regex("""\s+"""), " ")
            .trim()
            .ifBlank { "Untitled Track" }

        var durationSec = 180L
        var embeddedTitle: String? = null
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
            if (durMs != null && durMs > 0L) {
                durationSec = (durMs / 1000L).coerceAtLeast(1L)
            }
            embeddedTitle = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.trim()
                ?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            // Fall back to filename and default duration if metadata tags aren't readable
        } finally {
            runCatching { retriever.release() }
        }

        LocalAudioMetadata(
            uri = uri,
            displayName = displayName,
            suggestedTitle = embeddedTitle ?: cleanedFileNameTitle,
            durationSeconds = durationSec,
            sizeBytes = sizeBytes,
            mimeType = resolvedMime
        )
    }
}

class GoogleDriveUploadService {

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    @Volatile
    private var cachedAccessToken: String? = null

    @Volatile
    private var tokenCachedAtMs: Long = 0L

    @Volatile
    private var cachedStudioFolderId: String? = null

    @Volatile
    private var cachedCoversFolderId: String? = null

    @Volatile
    private var cachedAudioFolderId: String? = null

    @Volatile
    private var cachedReleasesFolderId: String? = null

    fun cacheAccessToken(token: String) {
        cachedAccessToken = token
        tokenCachedAtMs = System.currentTimeMillis()
    }

    fun getValidCachedToken(): String? {
        val token = cachedAccessToken ?: return null
        val ageMs = System.currentTimeMillis() - tokenCachedAtMs
        return if (ageMs < TOKEN_TTL_MS) token else null
    }

    fun clearCachedToken() {
        cachedAccessToken = null
        tokenCachedAtMs = 0L
    }

    suspend fun uploadCompressedCoverImage(
        context: Context,
        accessToken: String,
        imageUri: Uri,
        labelPrefix: String = "cover"
    ): DriveCoverUploadResult = withContext(Dispatchers.IO) {
        val compressed = ImageCompressionUtil.compressUriToJpeg(context, imageUri)
        uploadCompressedCoverBytes(accessToken, compressed, labelPrefix)
    }

    /**
     * Uploads pre-cropped and compressed JPEG bytes directly to Google Drive so temporary
     * Android Photo Picker URI permissions are never re-opened after OAuth consent.
     */
    suspend fun uploadCompressedCoverBytes(
        accessToken: String,
        compressed: CompressedImageResult,
        labelPrefix: String = "cover"
    ): DriveCoverUploadResult = withContext(Dispatchers.IO) {
        val coversFolderId = ensureSubfolder(accessToken, SUBFOLDER_COVERS)

        val safePrefix = labelPrefix
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9_-]"), "_")
            .take(32)
            .ifBlank { "cover" }
        val fileName = "${safePrefix}_${System.currentTimeMillis()}.jpg"

        val metadataJson = JSONObject().apply {
            put("name", fileName)
            put("mimeType", compressed.mimeType)
            put("parents", JSONArray().put(coversFolderId))
        }.toString()

        val boundary = "resonance_boundary_${UUID.randomUUID().toString().replace("-", "")}"
        val bodyBytes = ByteArrayOutputStream().apply {
            write("--$boundary\r\n".toByteArray(Charsets.UTF_8))
            write("Content-Type: application/json; charset=UTF-8\r\n\r\n".toByteArray(Charsets.UTF_8))
            write(metadataJson.toByteArray(Charsets.UTF_8))
            write("\r\n--$boundary\r\n".toByteArray(Charsets.UTF_8))
            write("Content-Type: ${compressed.mimeType}\r\n\r\n".toByteArray(Charsets.UTF_8))
            write(compressed.bytes)
            write("\r\n--$boundary--\r\n".toByteArray(Charsets.UTF_8))
        }.toByteArray()

        val request = Request.Builder()
            .url("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id,name")
            .header("Authorization", "Bearer $accessToken")
            .post(bodyBytes.toRequestBody("multipart/related; boundary=$boundary".toMediaType()))
            .build()

        val fileId = executeJsonRequest(request).optString("id")
        if (fileId.isBlank()) {
            throw IOException("Google Drive upload succeeded without returning a file ID.")
        }

        // Make cover image publicly readable so every listener mobile loads it without Drive login
        makeFilePublicReadable(accessToken, fileId)

        DriveCoverUploadResult(
            fileId = fileId,
            publicImageUrl = DriveLinkParser.buildPublicImageUrl(fileId),
            savingsLabel = compressed.formatSavingsLabel()
        )
    }

    suspend fun uploadAudioFile(
        context: Context,
        accessToken: String,
        audioUri: Uri,
        onProgress: (Float) -> Unit = {}
    ): DriveAudioUploadResult = withContext(Dispatchers.IO) {
        val metadata = AudioMetadataUtil.inspectAudioUri(context, audioUri)
        val audioFolderId = ensureSubfolder(accessToken, SUBFOLDER_AUDIO)

        val initBodyJson = JSONObject().apply {
            put("name", metadata.displayName)
            put("mimeType", metadata.mimeType)
            put("parents", JSONArray().put(audioFolderId))
        }.toString()

        val initReqBuilder = Request.Builder()
            .url("https://www.googleapis.com/upload/drive/v3/files?uploadType=resumable&fields=id,name,size")
            .header("Authorization", "Bearer $accessToken")
            .header("X-Upload-Content-Type", metadata.mimeType)
            .post(initBodyJson.toRequestBody("application/json; charset=UTF-8".toMediaType()))

        if (metadata.sizeBytes > 0L) {
            initReqBuilder.header("X-Upload-Content-Length", metadata.sizeBytes.toString())
        }

        val uploadSessionUrl: String = httpClient.newCall(initReqBuilder.build()).execute().use { resp ->
            if (!resp.isSuccessful) {
                if (resp.code == 401) clearCachedToken()
                throw IOException(parseDriveError(resp.code, resp.body?.string()))
            }
            resp.header("Location")
                ?: throw IOException("Google Drive did not return a resumable upload session URL.")
        }

        onProgress(0.02f)

        val fileId: String = if (metadata.sizeBytes > 0L) {
            uploadAudioInChunks(
                context = context,
                audioUri = audioUri,
                sessionUrl = uploadSessionUrl,
                totalBytes = metadata.sizeBytes,
                mimeType = metadata.mimeType,
                onProgress = onProgress
            )
        } else {
            uploadAudioSinglePut(
                context = context,
                audioUri = audioUri,
                sessionUrl = uploadSessionUrl,
                mimeType = metadata.mimeType,
                onProgress = onProgress
            )
        }

        if (fileId.isBlank()) {
            throw IOException("Audio upload finished without a Google Drive file ID.")
        }

        // Automatically enable "anyone with link can view" so every listener phone can stream the track
        makeFilePublicReadable(accessToken, fileId)
        onProgress(1f)

        DriveAudioUploadResult(
            fileId = fileId,
            fileName = metadata.displayName,
            suggestedTitle = metadata.suggestedTitle,
            durationSeconds = metadata.durationSeconds,
            sizeBytes = metadata.sizeBytes
        )
    }

    /**
     * Uploads an Android APK release build to "Resonance Studio/App Releases" on the admin's
     * Google Drive via resumable chunked upload, enables public link sharing, and returns
     * the public download link ready to publish to all users.
     */
    suspend fun uploadApkReleaseFile(
        context: Context,
        accessToken: String,
        apkUri: Uri,
        onProgress: (Float) -> Unit = {}
    ): DriveApkUploadResult = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        var displayName = "resonance_update_${System.currentTimeMillis()}.apk"
        var sizeBytes = -1L

        resolver.query(apkUri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) {
                    cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { displayName = it }
                }
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                    sizeBytes = cursor.getLong(sizeIdx)
                }
            }
        }
        if (sizeBytes <= 0L) {
            sizeBytes = resolver.openAssetFileDescriptor(apkUri, "r")?.use { it.length } ?: -1L
        }
        if (sizeBytes > MAX_APK_FILE_BYTES) {
            throw IOException("APK file exceeds the 300 MB upload limit.")
        }

        val mime = resolver.getType(apkUri)?.lowercase(Locale.US).orEmpty()
        val isApk = displayName.lowercase(Locale.US).endsWith(".apk") ||
            mime == "application/vnd.android.package-archive"
        if (!isApk) {
            throw IOException("Please select a valid Android .apk file.")
        }

        val apkMime = "application/vnd.android.package-archive"
        // Inspect the APK archive briefly in cache so we never upload a wrong-app APK or publish
        // a mismatched build number that would cause an infinite update loop on users' devices.
        val inspectedArchive = inspectApkArchiveMetadata(context, apkUri)
        if (inspectedArchive.packageName != null && inspectedArchive.packageName != context.packageName) {
            throw IOException(
                "Selected APK belongs to \"${inspectedArchive.packageName}\" instead of Resonance (${context.packageName})."
            )
        }

        val releasesFolderId = ensureSubfolder(accessToken, SUBFOLDER_RELEASES)

        val initBodyJson = JSONObject().apply {
            put("name", displayName)
            put("mimeType", apkMime)
            put("parents", JSONArray().put(releasesFolderId))
        }.toString()

        val initReqBuilder = Request.Builder()
            .url("https://www.googleapis.com/upload/drive/v3/files?uploadType=resumable&fields=id,name,size")
            .header("Authorization", "Bearer $accessToken")
            .header("X-Upload-Content-Type", apkMime)
            .post(initBodyJson.toRequestBody("application/json; charset=UTF-8".toMediaType()))

        if (sizeBytes > 0L) {
            initReqBuilder.header("X-Upload-Content-Length", sizeBytes.toString())
        }

        val uploadSessionUrl: String = httpClient.newCall(initReqBuilder.build()).execute().use { resp ->
            if (!resp.isSuccessful) {
                if (resp.code == 401) clearCachedToken()
                throw IOException(parseDriveError(resp.code, resp.body?.string()))
            }
            resp.header("Location")
                ?: throw IOException("Google Drive did not return an upload session URL for the APK.")
        }

        onProgress(0.02f)

        val fileId: String = if (sizeBytes > 0L) {
            uploadAudioInChunks(
                context = context,
                audioUri = apkUri,
                sessionUrl = uploadSessionUrl,
                totalBytes = sizeBytes,
                mimeType = apkMime,
                onProgress = onProgress
            )
        } else {
            uploadAudioSinglePut(
                context = context,
                audioUri = apkUri,
                sessionUrl = uploadSessionUrl,
                mimeType = apkMime,
                onProgress = onProgress
            )
        }

        if (fileId.isBlank()) {
            throw IOException("APK upload finished without a Google Drive file ID.")
        }

        makeFilePublicReadable(accessToken, fileId)
        onProgress(1f)

        DriveApkUploadResult(
            fileId = fileId,
            fileName = displayName,
            sizeBytes = sizeBytes.coerceAtLeast(0L),
            downloadUrl = com.example.domain.update.AppUpdateChecker.buildDirectDriveApkUrl(fileId),
            apkVersionCode = inspectedArchive.versionCode,
            apkVersionName = inspectedArchive.versionName
        )
    }

    private data class ApkArchiveMetadata(
        val packageName: String? = null,
        val versionCode: Int? = null,
        val versionName: String? = null
    )

    @Suppress("DEPRECATION")
    private fun inspectApkArchiveMetadata(context: Context, apkUri: Uri): ApkArchiveMetadata {
        val tempFile = java.io.File(context.cacheDir, "inspect_release_${System.currentTimeMillis()}.apk")
        return try {
            context.contentResolver.openInputStream(apkUri)?.use { input ->
                tempFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return ApkArchiveMetadata()

            val pm = context.packageManager
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(
                    tempFile.absolutePath,
                    android.content.pm.PackageManager.PackageInfoFlags.of(0L)
                )
            } else {
                pm.getPackageArchiveInfo(tempFile.absolutePath, 0)
            } ?: return ApkArchiveMetadata()

            val code = androidx.core.content.pm.PackageInfoCompat.getLongVersionCode(info)
                .takeIf { it in 1L..Int.MAX_VALUE.toLong() }
                ?.toInt()
            ApkArchiveMetadata(
                packageName = info.packageName,
                versionCode = code,
                versionName = info.versionName?.takeIf { it.isNotBlank() }
            )
        } catch (err: Exception) {
            Log.w(TAG, "Unable to inspect APK metadata before upload", err)
            ApkArchiveMetadata()
        } finally {
            runCatching { tempFile.delete() }
        }
    }

    private fun uploadAudioInChunks(
        context: Context,
        audioUri: Uri,
        sessionUrl: String,
        totalBytes: Long,
        mimeType: String,
        onProgress: (Float) -> Unit
    ): String {
        val buffer = ByteArray(RESUMABLE_CHUNK_BYTES)
        var offset = 0L
        var resolvedFileId = ""

        context.contentResolver.openInputStream(audioUri)?.use { input ->
            while (offset < totalBytes) {
                var chunkLen = 0
                while (chunkLen < buffer.size && offset + chunkLen < totalBytes) {
                    val read = input.read(buffer, chunkLen, buffer.size - chunkLen)
                    if (read == -1) break
                    chunkLen += read
                }
                if (chunkLen <= 0) break

                val start = offset
                val end = offset + chunkLen - 1L
                val chunkBody = buffer.toRequestBody(mimeType.toMediaType(), 0, chunkLen)

                val chunkRequest = Request.Builder()
                    .url(sessionUrl)
                    .header("Content-Range", "bytes $start-$end/$totalBytes")
                    .put(chunkBody)
                    .build()

                httpClient.newCall(chunkRequest).execute().use { resp ->
                    val code = resp.code
                    val rawBody = resp.body?.string().orEmpty()
                    when (code) {
                        308 -> {
                            // Resume Incomplete — chunk accepted
                            offset += chunkLen
                            val fraction = (offset.toFloat() / totalBytes.toFloat()).coerceIn(0.05f, 0.96f)
                            onProgress(fraction)
                        }
                        200, 201 -> {
                            offset += chunkLen
                            onProgress(0.98f)
                            resolvedFileId = runCatching { JSONObject(rawBody).optString("id") }.getOrDefault("")
                        }
                        else -> {
                            if (code == 401) clearCachedToken()
                            throw IOException(parseDriveError(code, rawBody))
                        }
                    }
                }
            }
        } ?: throw IOException("Unable to open selected audio file for upload.")

        return resolvedFileId
    }

    private fun uploadAudioSinglePut(
        context: Context,
        audioUri: Uri,
        sessionUrl: String,
        mimeType: String,
        onProgress: (Float) -> Unit
    ): String {
        val bytes = context.contentResolver.openInputStream(audioUri)?.use { it.readBytes() }
            ?: throw IOException("Unable to read selected audio file.")
        onProgress(0.45f)
        val req = Request.Builder()
            .url(sessionUrl)
            .put(bytes.toRequestBody(mimeType.toMediaType()))
            .build()
        val json = executeJsonRequest(req)
        onProgress(0.96f)
        return json.optString("id")
    }

    private fun makeFilePublicReadable(accessToken: String, fileId: String) {
        val permBody = JSONObject().apply {
            put("role", "reader")
            put("type", "anyone")
        }.toString()

        val request = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files/$fileId/permissions")
            .header("Authorization", "Bearer $accessToken")
            .post(permBody.toRequestBody("application/json; charset=UTF-8".toMediaType()))
            .build()

        httpClient.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) {
                val body = resp.body?.string()
                Log.w(TAG, "Failed setting public permission on $fileId: ${resp.code} $body")
                throw IOException("Uploaded to Drive, but failed to set public link sharing (${resp.code}).")
            }
        }
    }

    private fun ensureSubfolder(accessToken: String, subFolderName: String): String {
        val cachedSub = when (subFolderName) {
            SUBFOLDER_COVERS -> cachedCoversFolderId
            SUBFOLDER_AUDIO -> cachedAudioFolderId
            SUBFOLDER_RELEASES -> cachedReleasesFolderId
            else -> null
        }
        if (!cachedSub.isNullOrBlank()) return cachedSub

        val rootFolderId = cachedStudioFolderId
            ?: findOrCreateFolder(accessToken, ROOT_FOLDER_NAME, parentId = null).also {
                cachedStudioFolderId = it
            }

        val subId = findOrCreateFolder(accessToken, subFolderName, parentId = rootFolderId)
        when (subFolderName) {
            SUBFOLDER_COVERS -> cachedCoversFolderId = subId
            SUBFOLDER_AUDIO -> cachedAudioFolderId = subId
            SUBFOLDER_RELEASES -> cachedReleasesFolderId = subId
        }
        return subId
    }

    private fun findOrCreateFolder(accessToken: String, name: String, parentId: String?): String {
        val escapedName = name.replace("'", "\\'")
        val query = buildString {
            append("mimeType = 'application/vnd.google-apps.folder' ")
            append("and name = '$escapedName' and trashed = false")
            if (!parentId.isNullOrBlank()) {
                append(" and '$parentId' in parents")
            }
        }
        val encodedQuery = URLEncoder.encode(query, "UTF-8")
        val searchRequest = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files?q=$encodedQuery&fields=files(id,name)&pageSize=1")
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()

        val searchJson = executeJsonRequest(searchRequest)
        val existingId = searchJson.optJSONArray("files")
            ?.optJSONObject(0)
            ?.optString("id")
        if (!existingId.isNullOrBlank()) {
            return existingId
        }

        val createBody = JSONObject().apply {
            put("name", name)
            put("mimeType", "application/vnd.google-apps.folder")
            if (!parentId.isNullOrBlank()) {
                put("parents", JSONArray().put(parentId))
            }
        }.toString()

        val createRequest = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files?fields=id")
            .header("Authorization", "Bearer $accessToken")
            .post(createBody.toRequestBody("application/json; charset=UTF-8".toMediaType()))
            .build()

        val createdId = executeJsonRequest(createRequest).optString("id")
        if (createdId.isBlank()) {
            throw IOException("Failed to create \"$name\" folder in Google Drive.")
        }
        return createdId
    }

    private fun executeJsonRequest(request: Request): JSONObject {
        httpClient.newCall(request).execute().use { resp ->
            val rawBody = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                if (resp.code == 401) clearCachedToken()
                throw IOException(parseDriveError(resp.code, rawBody))
            }
            return if (rawBody.isBlank()) JSONObject() else JSONObject(rawBody)
        }
    }

    private fun parseDriveError(statusCode: Int, rawBody: String?): String {
        val apiMessage = runCatching {
            JSONObject(rawBody.orEmpty()).optJSONObject("error")?.optString("message")
        }.getOrNull()
        return when {
            statusCode == 401 -> "Google Drive session expired. Tap again to re-authorize Google Drive."
            statusCode == 403 && !apiMessage.isNullOrBlank() -> "Google Drive access error: $apiMessage"
            statusCode == 403 -> "Google Drive permission denied. Make sure Drive access is granted for your admin account."
            !apiMessage.isNullOrBlank() -> "Google Drive error ($statusCode): $apiMessage"
            else -> "Google Drive request failed (HTTP $statusCode)."
        }
    }

    private companion object {
        const val TAG = "DriveUploadService"
        const val ROOT_FOLDER_NAME = "Resonance Studio"
        const val SUBFOLDER_COVERS = "Covers"
        const val SUBFOLDER_AUDIO = "Audio"
        const val SUBFOLDER_RELEASES = "App Releases"
        const val MAX_APK_FILE_BYTES = 300L * 1024L * 1024L
        const val RESUMABLE_CHUNK_BYTES = 1024 * 1024 // 1 MB (exact multiple of 256 KB per Drive spec)
        const val TOKEN_TTL_MS = 45L * 60L * 1000L // 45 min in-memory access token cache
    }
}

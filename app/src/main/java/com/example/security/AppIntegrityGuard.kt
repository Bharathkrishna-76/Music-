package com.example.security

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.components.NeumorphicCard
import com.example.ui.theme.LocalNeumorphicColors
import com.example.ui.theme.ResonanceGradients
import com.example.ui.theme.RoseFavourite
import java.security.MessageDigest

sealed class IntegrityResult {
    data object Verified : IntegrityResult()
    data class Blocked(val reason: String) : IntegrityResult()
}

/**
 * Verifies that this APK has not been cloned, renamed to a different package ID,
 * or re-signed with an unauthorized certificate before allowing access to Firebase.
 */
object AppIntegrityGuard {

    private const val EXPECTED_PACKAGE = "com.aistudio.originalmusic.krmvqt"
    private val ALLOWED_CERT_SHA1S = setOf(
        "562650568492fbd8f687905e12cef138b67c0c91",
        "ed1628c78689e5a02a9ef0bf1f797d76c377ef35"
    )

    fun verify(context: Context): IntegrityResult {
        // Allow local JVM unit/Robolectric tests without a real Android package signature
        if (Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) {
            return IntegrityResult.Verified
        }

        if (context.packageName != EXPECTED_PACKAGE) {
            return IntegrityResult.Blocked(
                "Unauthorized app package detected. Please install the official Resonance app."
            )
        }

        val sha1Fingerprints = getSigningCertificateSha1s(context)
        if (sha1Fingerprints.isEmpty()) {
            return IntegrityResult.Blocked(
                "App signature could not be verified. Please reinstall the official Resonance app."
            )
        }

        val matched = sha1Fingerprints.any { fp ->
            ALLOWED_CERT_SHA1S.any { allowed -> fp.equals(allowed, ignoreCase = true) }
        }
        return if (matched) {
            IntegrityResult.Verified
        } else {
            IntegrityResult.Blocked(
                "Modified or cloned APK detected. This build is not authorized to access Resonance."
            )
        }
    }

    @Suppress("DEPRECATION")
    private fun getSigningCertificateSha1s(context: Context): List<String> {
        return try {
            val pm = context.packageManager
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES
                )
                val signingInfo = info.signingInfo ?: return emptyList()
                if (signingInfo.hasMultipleSigners()) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo.signingCertificateHistory
                }
            } else {
                val info = pm.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNATURES
                )
                info.signatures
            } ?: return emptyList()

            val digest = MessageDigest.getInstance("SHA-1")
            signatures.map { sig ->
                digest.reset()
                digest.digest(sig.toByteArray()).joinToString("") { byte ->
                    "%02x".format(byte)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}

@Composable
fun IntegrityBlockedScreen(reason: String) {
    val neu = LocalNeumorphicColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ResonanceGradients.adaptiveBackdrop())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp)
            .testTag("integrity_blocked_screen"),
        contentAlignment = Alignment.Center
    ) {
        NeumorphicCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp),
            cornerRadius = 28.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(RoseFavourite.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.GppBad,
                        contentDescription = "Security blocked",
                        tint = RoseFavourite,
                        modifier = Modifier.size(38.dp)
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = "Verification Required",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = neu.textPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = reason,
                    style = MaterialTheme.typography.bodyMedium,
                    color = neu.textSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

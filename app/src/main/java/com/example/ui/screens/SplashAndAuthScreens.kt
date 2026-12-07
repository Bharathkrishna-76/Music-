package com.example.ui.screens

import android.app.Activity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.R
import com.example.ui.components.LocalResponsiveWindowInfo
import com.example.ui.components.NeumorphicButton
import com.example.ui.components.NeumorphicCard
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalNeumorphicColors
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.ResonanceGradients
import com.example.ui.theme.RoseFavourite
import kotlinx.coroutines.launch

@Composable
fun AnimatedSplashScreen() {
    val neu = LocalNeumorphicColors.current
    val reduceMotion = LocalReduceMotion.current
    val responsive = LocalResponsiveWindowInfo.current
    val transition = rememberInfiniteTransition(label = "splash_glow")
    val pulse by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val glowSize = if (responsive.isShortHeight) 128.dp else 164.dp
    val logoSize = if (responsive.isShortHeight) 84.dp else 108.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ResonanceGradients.adaptiveBackdrop()),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = responsive.horizontalPadding, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (responsive.isShortHeight) 12.dp else 20.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(glowSize)
                        .scale(if (reduceMotion) 1f else pulse)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    neu.accent.copy(alpha = 0.35f),
                                    ElectricBlue.copy(alpha = 0.14f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                NeumorphicCard(cornerRadius = 28.dp) {
                    Image(
                        painter = painterResource(id = R.drawable.app_icon_resonance),
                        contentDescription = "Resonance logo",
                        modifier = Modifier
                            .size(logoSize)
                            .clip(RoundedCornerShape(28.dp))
                    )
                }
            }
            Text(
                text = "RESONANCE",
                style = MaterialTheme.typography.headlineLarge,
                color = neu.textPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Original Compositions",
                style = MaterialTheme.typography.bodyMedium,
                color = neu.textSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

private data class OnboardingPage(
    val title: String,
    val description: String,
    val icon: ImageVector
)

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit
) {
    val neu = LocalNeumorphicColors.current
    val responsive = LocalResponsiveWindowInfo.current
    val pages = listOf(
        OnboardingPage(
            title = "Original Studio Works",
            description = "Stream curated original compositions directly from a dedicated private catalog crafted for deep listening.",
            icon = Icons.Filled.Headphones
        ),
        OnboardingPage(
            title = "Lossless Flow & Background Play",
            description = "Seamless Media3 playback with lock-screen controls, tactile soft-UI controls, and offline listening.",
            icon = Icons.Filled.GraphicEq
        ),
        OnboardingPage(
            title = "Karaoke Lyrics & Precision EQ",
            description = "Follow timestamped synchronized lyrics, sculpt sound with a 5-band equalizer, and set sleep timers.",
            icon = Icons.Filled.Lyrics
        )
    )
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val outerPadding = if (responsive.isShortHeight || responsive.isSmallWidth) 16.dp else 24.dp
    val iconCardSize = if (responsive.isShortHeight) 74.dp else 98.dp
    val iconSize = if (responsive.isShortHeight) 34.dp else 44.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ResonanceGradients.adaptiveBackdrop())
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_hero_featured),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(if (neu.isDark) 0.22f else 0.08f)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .padding(outerPadding),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onFinished,
                    modifier = Modifier.testTag("onboarding_skip_button")
                ) {
                    Text("Skip", color = neu.textSecondary)
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f)
            ) { idx ->
                val page = pages[idx]
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    NeumorphicCard(
                        cornerRadius = 48.dp,
                        accentBorder = neu.accent.copy(alpha = 0.4f),
                        modifier = Modifier.size(iconCardSize)
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = page.icon,
                                contentDescription = page.title,
                                tint = neu.accent,
                                modifier = Modifier.size(iconSize)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(if (responsive.isShortHeight) 16.dp else 32.dp))
                    Text(
                        text = page.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = neu.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(if (responsive.isShortHeight) 8.dp else 14.dp))
                    Text(
                        text = page.description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = neu.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (responsive.isShortHeight) 12.dp else 20.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(pages.size) { index ->
                        val active = pagerState.currentPage == index
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(if (active) 28.dp else 8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (active) neu.accent else neu.textSecondary.copy(alpha = 0.35f))
                        )
                    }
                }
                NeumorphicButton(
                    onClick = {
                        if (pagerState.currentPage < pages.lastIndex) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        } else {
                            onFinished()
                        }
                    },
                    isAccent = true,
                    cornerRadius = 18.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_next_button")
                ) {
                    AnimatedContent(targetState = pagerState.currentPage == pages.lastIndex, label = "cta") { isLast ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(if (isLast) "Enter Resonance" else "Continue", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GoogleSignInScreen(
    isSigningIn: Boolean,
    authError: String?,
    initialTermsAccepted: Boolean,
    onTermsAcceptedChange: (Boolean) -> Unit,
    onSignInClick: (Activity) -> Unit,
    onDismissError: () -> Unit
) {
    val context = LocalContext.current
    val neu = LocalNeumorphicColors.current
    val responsive = LocalResponsiveWindowInfo.current
    val outerPadding = if (responsive.isShortHeight || responsive.isSmallWidth) 16.dp else 24.dp
    val logoSize = if (responsive.isShortHeight) 68.dp else 92.dp
    var termsAccepted by rememberSaveable(initialTermsAccepted) { mutableStateOf(initialTermsAccepted) }
    var showTermsDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ResonanceGradients.adaptiveBackdrop())
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_hero_featured),
            contentDescription = "Studio soundwave backdrop",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(if (neu.isDark) 0.32f else 0.10f)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
                .padding(outerPadding),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (!responsive.isShortHeight) {
                Spacer(modifier = Modifier.height(24.dp))
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                NeumorphicCard(cornerRadius = 26.dp) {
                    Image(
                        painter = painterResource(id = R.drawable.app_icon_resonance),
                        contentDescription = "Resonance emblem",
                        modifier = Modifier
                            .size(logoSize)
                            .clip(RoundedCornerShape(26.dp))
                    )
                }
                Spacer(modifier = Modifier.height(if (responsive.isShortHeight) 12.dp else 20.dp))
                Text(
                    text = "Resonance",
                    style = if (responsive.isShortHeight) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.displayLarge,
                    color = neu.textPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Private studio catalog & original music streaming",
                    style = MaterialTheme.typography.bodyLarge,
                    color = neu.textSecondary,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(if (responsive.isShortHeight) 16.dp else 24.dp))

            NeumorphicCard(
                cornerRadius = 24.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(if (responsive.isSmallWidth) 16.dp else 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Sign in with Google",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = neu.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "A verified Google account is required to stream original compositions, sync playlists, and track listening streaks.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = neu.textSecondary,
                        textAlign = TextAlign.Center
                    )

                    if (!authError.isNullOrBlank()) {
                        Surface(
                            color = RoseFavourite.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, RoseFavourite.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = authError,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = neu.textPrimary
                                )
                                TextButton(onClick = onDismissError) {
                                    Text("Dismiss", color = neu.accentCyan)
                                }
                            }
                        }
                    }

                    // Mandatory Terms & Conditions Acceptance Card
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (termsAccepted) neu.accent.copy(alpha = 0.55f) else neu.borderHighlight
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                val next = !termsAccepted
                                termsAccepted = next
                                onTermsAcceptedChange(next)
                            }
                            .testTag("terms_acceptance_row")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Checkbox(
                                    checked = termsAccepted,
                                    onCheckedChange = { checked ->
                                        termsAccepted = checked
                                        onTermsAcceptedChange(checked)
                                    },
                                    colors = CheckboxDefaults.colors(checkedColor = neu.accent),
                                    modifier = Modifier.testTag("terms_accept_checkbox")
                                )
                                Text(
                                    text = "I have read and accept the Terms & Conditions and Privacy Policy.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = neu.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 42.dp),
                                horizontalArrangement = Arrangement.Start
                            ) {
                                TextButton(
                                    onClick = { showTermsDialog = true },
                                    modifier = Modifier.testTag("read_terms_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Description,
                                        contentDescription = null,
                                        tint = neu.accentCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Read Terms & Conditions",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = neu.accentCyan,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    NeumorphicButton(
                        onClick = {
                            val activity = context as? Activity
                            if (activity != null && termsAccepted) {
                                onTermsAcceptedChange(true)
                                onSignInClick(activity)
                            }
                        },
                        enabled = !isSigningIn && termsAccepted,
                        isAccent = true,
                        cornerRadius = 16.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("google_sign_in_button")
                    ) {
                        if (isSigningIn) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            Text(
                                text = "Accept & Sign in with Google",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (!termsAccepted) {
                        Text(
                            text = "Please accept the Terms & Conditions above to sign in and proceed.",
                            style = MaterialTheme.typography.labelSmall,
                            color = neu.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }

    if (showTermsDialog) {
        TermsAndConditionsDialog(
            onDismiss = { showTermsDialog = false },
            onAcceptAndClose = {
                termsAccepted = true
                onTermsAcceptedChange(true)
                showTermsDialog = false
            }
        )
    }
}

/**
 * Mandatory Terms & Conditions gate shown to existing signed-in users who have not yet
 * accepted the current Terms & Conditions.
 */
@Composable
fun TermsAcceptanceGateScreen(
    userEmail: String?,
    onAcceptAndProceed: () -> Unit,
    onSignOut: () -> Unit
) {
    val neu = LocalNeumorphicColors.current
    val responsive = LocalResponsiveWindowInfo.current
    var checked by rememberSaveable { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ResonanceGradients.adaptiveBackdrop())
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 540.dp)
                .align(Alignment.Center)
                .padding(if (responsive.isSmallWidth) 16.dp else 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(neu.accent.copy(alpha = 0.2f))
                ) {
                    Icon(
                        imageVector = Icons.Filled.VerifiedUser,
                        contentDescription = null,
                        tint = neu.accent,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Terms & Conditions",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = neu.textPrimary
                    )
                    if (!userEmail.isNullOrBlank()) {
                        Text(
                            text = "Signed in as $userEmail",
                            style = MaterialTheme.typography.bodySmall,
                            color = neu.textSecondary
                        )
                    }
                }
            }

            NeumorphicCard(
                cornerRadius = 22.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TermsAndConditionsBodyText()
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { checked = !checked }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { checked = it },
                        colors = CheckboxDefaults.colors(checkedColor = neu.accent),
                        modifier = Modifier.testTag("terms_gate_checkbox")
                    )
                    Text(
                        text = "I accept the Resonance Terms & Conditions and Privacy Policy.",
                        style = MaterialTheme.typography.bodySmall,
                        color = neu.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            NeumorphicButton(
                onClick = onAcceptAndProceed,
                enabled = checked,
                isAccent = true,
                cornerRadius = 16.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("terms_gate_proceed_button")
            ) {
                Text(
                    text = "Accept & Proceed",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }

            TextButton(
                onClick = onSignOut,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text("Sign out & switch account", color = neu.textSecondary)
            }
        }
    }
}

@Composable
fun TermsAndConditionsDialog(
    onDismiss: () -> Unit,
    onAcceptAndClose: (() -> Unit)? = null
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Terms & Conditions",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TermsAndConditionsBodyText()
            }
        },
        confirmButton = {
            if (onAcceptAndClose != null) {
                Button(
                    onClick = onAcceptAndClose,
                    modifier = Modifier.testTag("terms_dialog_accept_button")
                ) {
                    Text("Accept & Continue")
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text("Close")
                }
            }
        },
        dismissButton = {
            if (onAcceptAndClose != null) {
                TextButton(onClick = onDismiss) {
                    Text("Close")
                }
            }
        }
    )
}

@Composable
private fun TermsAndConditionsBodyText() {
    val neu = LocalNeumorphicColors.current
    val sections = listOf(
        "1. Account & Google Sign-In" to
            "Resonance requires an active Google account to access the music catalog, sync personal playlists, save favourites, and track listening streaks. Guest browsing is not permitted.",
        "2. Original Music & Copyright" to
            "All audio compositions, artwork, lyrics, and video songs streamed inside Resonance are original studio works for personal, non-commercial listening only. Re-uploading, redistributing, or commercial use without written creator consent is strictly prohibited.",
        "3. Listening Data & Privacy" to
            "We store your Google display name, email address, profile photo, playlists, listening history, and activity timestamps securely in Firebase so your library syncs across devices and studio administrators can monitor active users and catalog health.",
        "4. Offline Downloads & Updates" to
            "Offline tracks are encrypted or scoped for in-app playback only. App updates distributed through Resonance keep playback, security, and catalog compatibility up to date.",
        "5. Responsible Use" to
            "You agree not to attempt unauthorized scraping, reverse engineering, or bypassing access controls. Violating accounts may be removed by studio administrators."
    )
    sections.forEach { (heading, body) ->
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = heading,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = neu.textPrimary
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = neu.textSecondary
            )
        }
    }
}


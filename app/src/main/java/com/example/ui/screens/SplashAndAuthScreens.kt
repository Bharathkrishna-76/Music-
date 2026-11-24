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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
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
    onSignInClick: (Activity) -> Unit,
    onSkip: () -> Unit,
    onDismissError: () -> Unit
) {
    val context = LocalContext.current
    val neu = LocalNeumorphicColors.current
    val responsive = LocalResponsiveWindowInfo.current
    val outerPadding = if (responsive.isShortHeight || responsive.isSmallWidth) 16.dp else 24.dp
    val logoSize = if (responsive.isShortHeight) 68.dp else 92.dp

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
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Sign in or explore as guest",
                        style = MaterialTheme.typography.titleLarge,
                        color = neu.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Access published compositions and stream instantly. You can sign in with Google anytime from Profile.",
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

                    NeumorphicButton(
                        onClick = {
                            val activity = context as? Activity
                            if (activity != null) {
                                onSignInClick(activity)
                            }
                        },
                        enabled = !isSigningIn,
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
                                text = "Sign in with Google",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    NeumorphicButton(
                        onClick = onSkip,
                        isAccent = false,
                        cornerRadius = 16.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("skip_sign_in_button")
                    ) {
                        Text(
                            text = "Skip for Now (Browse as Guest)",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

package com.arijeet.cleanscan.feature.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arijeet.cleanscan.core.designsystem.adaptive.CleanScanWidthClass
import com.arijeet.cleanscan.core.designsystem.adaptive.horizontalPageMargin
import com.arijeet.cleanscan.core.designsystem.adaptive.rememberCleanScanWidthClass
import com.arijeet.cleanscan.core.designsystem.components.CleanScanAppIcon
import com.arijeet.cleanscan.core.designsystem.components.CleanScanPdfAppIcon
import com.arijeet.cleanscan.core.designsystem.components.ExpressivePrimaryButton
import com.arijeet.cleanscan.core.designsystem.components.ExpressiveSwitch
import com.arijeet.cleanscan.core.designsystem.components.PrivacyTrustBadge
import com.arijeet.cleanscan.core.designsystem.theme.LocalCleanScanColors
import com.arijeet.cleanscan.core.designsystem.theme.LocalReducedMotion
import com.arijeet.cleanscan.core.designsystem.theme.expressiveSpatialSpec
import kotlinx.coroutines.delay

private enum class OnboardingStep {
    WELCOME,
    PERMISSIONS,
}

private data class WelcomeHighlight(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
)

private val WelcomeHighlights = listOf(
    WelcomeHighlight(
        icon = Icons.Outlined.DocumentScanner,
        title = "Offline Scanning & ID A4 Mode",
        subtitle = "Auto edge detection, crisp document filters, and Front + Back ID cards combined onto one printable A4 sheet.",
    ),
    WelcomeHighlight(
        icon = Icons.Outlined.Shield,
        title = "Irreversible Redaction — No Blur",
        subtitle = "Solid Mask & Mosaic pixel baking with diagonal purpose watermarks and 0 hidden characters verified before sharing.",
    ),
    WelcomeHighlight(
        icon = Icons.Outlined.PictureAsPdf,
        title = "CleanScan PDF Studio",
        subtitle = "View, zoom, split, compress to target KB, and flatten PDFs completely offline—plus an optional dedicated launcher icon.",
    ),
)

@Composable
fun OnboardingRoute(
    onFinished: () -> Unit,
    onApplyPdfLauncherToggle: (Boolean) -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val reducedMotion = LocalReducedMotion.current
    var step by rememberSaveable { mutableStateOf(OnboardingStep.WELCOME) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                if (reducedMotion) {
                    fadeIn(tween(150)) togetherWith fadeOut(tween(120))
                } else {
                    (slideInHorizontally(tween(380, easing = FastOutSlowInEasing)) { it / 3 } +
                        fadeIn(tween(320)) +
                        scaleIn(initialScale = 0.96f, animationSpec = tween(380))) togetherWith
                        (slideOutHorizontally(tween(300, easing = FastOutSlowInEasing)) { -it / 4 } +
                            fadeOut(tween(220)) +
                            scaleOut(targetScale = 0.94f, animationSpec = tween(260)))
                }
            },
            label = "onboarding_step_transition",
        ) { currentStep ->
            when (currentStep) {
                OnboardingStep.WELCOME -> WelcomeStep(
                    onGetStarted = { step = OnboardingStep.PERMISSIONS },
                )
                OnboardingStep.PERMISSIONS -> PermissionsStep(
                    biometricVaultEnabled = prefs.biometricVaultEnabled,
                    pdfLauncherEnabled = prefs.pdfLauncherEnabled,
                    onToggleBiometricVault = { viewModel.setBiometricVaultEnabled(it) },
                    onTogglePdfLauncher = { enabled ->
                        viewModel.setPdfLauncherEnabled(enabled)
                        onApplyPdfLauncherToggle(enabled)
                    },
                    onContinue = { viewModel.completeOnboarding(onFinished) },
                )
            }
        }
    }
}

@Composable
private fun WelcomeStep(
    onGetStarted: () -> Unit,
) {
    val widthClass = rememberCleanScanWidthClass()
    val margin = widthClass.horizontalPageMargin()
    val pagerState = rememberPagerState(pageCount = { WelcomeHighlights.size })
    val reducedMotion = LocalReducedMotion.current

    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }

    // Lively gentle floating & breathing animation on the drawn CleanScan app icon
    val infiniteTransition = rememberInfiniteTransition(label = "welcome_hero_motion")
    val floatY by infiniteTransition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "hero_float_y",
    )
    val glowScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "hero_glow_scale",
    )

    val heroContent: @Composable () -> Unit = {
        AnimatedVisibility(
            visible = entered,
            enter = fadeIn(tween(420)) + slideInVertically(tween(420)) { -it / 5 },
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                PrivacyTrustBadge(text = "0 INTERNET Permission")

                Box(contentAlignment = Alignment.Center) {
                    // Subtle pulsing aura behind the CleanScan icon
                    Box(
                        modifier = Modifier
                            .size(144.dp)
                            .graphicsLayer {
                                if (!reducedMotion) {
                                    scaleX = glowScale
                                    scaleY = glowScale
                                }
                            }
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                    )
                    CleanScanAppIcon(
                        size = 108.dp,
                        modifier = Modifier.graphicsLayer {
                            if (!reducedMotion) {
                                translationY = floatY
                            }
                        },
                    )
                }

                Text(
                    text = "CleanScan",
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )

                Text(
                    text = "Scan Offline. Redact Irreversibly. Edit PDFs Without Uploading a Single Byte.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 420.dp),
                )
            }
        }
    }

    val carouselAndCta: @Composable () -> Unit = {
        AnimatedVisibility(
            visible = entered,
            enter = fadeIn(tween(520, delayMillis = 120)) + slideInVertically(tween(460, delayMillis = 120)) { it / 4 },
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.widthIn(max = 480.dp),
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxWidth(),
                ) { index ->
                    val item = WelcomeHighlights[index]
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp),
                            )
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = item.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(WelcomeHighlights.size) { index ->
                        val selected = pagerState.currentPage == index
                        val width by animateDpAsState(
                            targetValue = if (selected) 28.dp else 8.dp,
                            animationSpec = expressiveSpatialSpec(reducedMotion),
                            label = "pager_indicator_width",
                        )
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(width)
                                .clip(CircleShape)
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant,
                                ),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                ExpressivePrimaryButton(
                    text = "Get Started",
                    onClick = onGetStarted,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (widthClass == CleanScanWidthClass.COMPACT) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = margin, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            heroContent()
            carouselAndCta()
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 48.dp, vertical = 32.dp),
            horizontalArrangement = Arrangement.spacedBy(48.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                heroContent()
            }
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                carouselAndCta()
            }
        }
    }
}

@Composable
private fun PermissionsStep(
    biometricVaultEnabled: Boolean,
    pdfLauncherEnabled: Boolean,
    onToggleBiometricVault: (Boolean) -> Unit,
    onTogglePdfLauncher: (Boolean) -> Unit,
    onContinue: () -> Unit,
) {
    val widthClass = rememberCleanScanWidthClass()
    val reducedMotion = LocalReducedMotion.current
    val semantic = LocalCleanScanColors.current
    val margin = widthClass.horizontalPageMargin()

    var heroVisible by remember { mutableStateOf(false) }
    var card1Visible by remember { mutableStateOf(false) }
    var card2Visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(40); heroVisible = true
        delay(90); card1Visible = true
        delay(80); card2Visible = true
    }

    val topShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
    val bottomShape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 24.dp, bottomEnd = 24.dp)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = margin),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 720.dp)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                CleanScanAppIcon(size = 32.dp)
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ) {
                    Text(
                        text = "Step 2 of 2",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                PrivacyTrustBadge(text = "0 Permissions")
            }

            // Custom Animated M3 Expressive Vector Art Illustration
            AnimatedVisibility(
                visible = heroVisible,
                enter = fadeIn(tween(380)) + scaleIn(initialScale = 0.92f, animationSpec = tween(400)),
            ) {
                StudioSetupIllustration(reducedMotion = reducedMotion)
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            ) {
                Text(
                    text = "Tailor Your Offline Studio",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "CleanScan requires zero runtime permissions. Toggle these optional features now or anytime in Settings.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }

            // Grouped M3 Expressive Cards (Vault + PDF Studio Shortcut)
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                AnimatedVisibility(
                    visible = card1Visible,
                    enter = fadeIn(tween(300)) + slideInVertically(tween(320)) { it / 3 },
                ) {
                    Surface(
                        shape = topShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = semantic.verifiedPrivacyContainer,
                                contentColor = semantic.onVerifiedPrivacyContainer,
                                modifier = Modifier.size(46.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Fingerprint,
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text("Secure Biometric Vault", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Encrypt private PDFs locally with Android Keystore & fingerprint/PIN.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            ExpressiveSwitch(
                                checked = biometricVaultEnabled,
                                onCheckedChange = onToggleBiometricVault,
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = card2Visible,
                    enter = fadeIn(tween(300)) + slideInVertically(tween(320)) { it / 3 },
                ) {
                    Surface(
                        shape = bottomShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                                modifier = Modifier.size(46.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    CleanScanPdfAppIcon(size = 32.dp)
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text("CleanScan PDF Shortcut", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Add an optional second home-screen icon for direct PDF viewing & editing.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            ExpressiveSwitch(
                                checked = pdfLauncherEnabled,
                                onCheckedChange = onTogglePdfLauncher,
                            )
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp)
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            ExpressivePrimaryButton(
                text = "Continue to Home",
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(
                onClick = onContinue,
                modifier = Modifier.defaultMinSize(minHeight = 44.dp),
            ) {
                Text("Skip optional")
            }
        }
    }
}

@Composable
private fun StudioSetupIllustration(reducedMotion: Boolean) {
    val semantic = LocalCleanScanColors.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary

    val transition = rememberInfiniteTransition(label = "setup_art_float")
    val floatLeft by transition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "art_left",
    )
    val floatRight by transition.animateFloat(
        initialValue = 6f,
        targetValue = -6f,
        animationSpec = infiniteRepeatable(tween(2800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "art_right",
    )
    val pulse by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(3000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "art_pulse",
    )

    Surface(
        shape = RoundedCornerShape(30.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .height(196.dp),
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            // Soft orbital rings & radial ambient glow
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(primary.copy(alpha = 0.22f), primary.copy(alpha = 0f)),
                        center = center,
                        radius = size.minDimension * 0.62f,
                    ),
                    radius = size.minDimension * 0.62f,
                    center = center,
                )
                drawCircle(
                    color = primary.copy(alpha = 0.14f),
                    radius = size.minDimension * 0.34f * (if (reducedMotion) 1f else pulse),
                    center = center,
                    style = Stroke(width = 2.dp.toPx()),
                )
                drawCircle(
                    color = secondary.copy(alpha = 0.12f),
                    radius = size.minDimension * 0.48f,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx()),
                )
                drawCircle(
                    color = tertiary.copy(alpha = 0.25f),
                    radius = 5.dp.toPx(),
                    center = Offset(center.x - size.width * 0.26f, center.y - size.height * 0.28f),
                )
                drawCircle(
                    color = primary.copy(alpha = 0.30f),
                    radius = 6.dp.toPx(),
                    center = Offset(center.x + size.width * 0.28f, center.y + size.height * 0.26f),
                )
            }

            // Left floating Biometric Vault badge card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = semantic.verifiedPrivacyContainer,
                contentColor = semantic.onVerifiedPrivacyContainer,
                shadowElevation = 4.dp,
                modifier = Modifier
                    .offset(x = (-84).dp, y = if (reducedMotion) 14.dp else (14 + floatLeft).dp)
                    .size(64.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }

            // Right floating CleanScan PDF Studio badge card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shadowElevation = 4.dp,
                modifier = Modifier
                    .offset(x = 84.dp, y = if (reducedMotion) (-12).dp else (-12 + floatRight).dp)
                    .size(64.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    CleanScanPdfAppIcon(size = 42.dp)
                }
            }

            // Center focal CleanScan Shield Icon
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                shadowElevation = 6.dp,
                modifier = Modifier.size(88.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    CleanScanAppIcon(size = 64.dp)
                }
            }
        }
    }
}

package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.audio.audio_player.LocalSalingoSfx
import com.example.data.remote.GoogleAuthHelper
import com.example.ui.components.LumiMascot
import com.example.ui.components.LumiMood
import com.example.ui.components.LumiSpeechBubble
import com.example.ui.components.SalingoPrimaryButton
import com.example.ui.components.SalingoSecondaryButton
import com.example.ui.components.SalingoWordmark
import com.example.ui.components.SectionHeaderTag
import com.example.ui.components.TenunMotifStrip
import com.example.ui.theme.DarkBurgundy
import com.example.ui.theme.DarkText
import com.example.ui.theme.DustyRose
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SageGreenDark
import com.example.ui.theme.SageGreenSoft
import com.example.ui.theme.SoftBurgundy
import com.example.ui.theme.TenunGold
import com.example.ui.theme.TenunGoldDark
import com.example.ui.theme.TenunGoldSoft
import com.example.ui.theme.WarmIvory
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.delay

/**
 * 1. First Splash Screen:
 * Full-screen Dark Burgundy (#400016) with playful 2-beat reveal:
 * LUMI pops in cheerfully, then transitions cleanly into the bold SALINGO wordmark.
 */
@Composable
fun SplashScreenOne(
    isReturningUser: Boolean,
    onFinished: () -> Unit
) {
    var phase by remember { mutableIntStateOf(0) } // 0 = initial, 1 = LUMI mark, 2 = SALINGO wordmark

    LaunchedEffect(isReturningUser) {
        phase = 1
        delay(if (isReturningUser) 550L else 780L)
        phase = 2
        delay(if (isReturningUser) 700L else 950L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DarkBurgundy, Color(0xFF4F0720), DarkBurgundy)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("splash_screen_1"),
        contentAlignment = Alignment.Center
    ) {
        TenunMotifStrip(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 24.dp),
            color = TenunGold.copy(alpha = 0.34f),
            height = 16.dp
        )

        AnimatedContent(
            targetState = phase,
            transitionSpec = {
                (scaleIn(
                    initialScale = 0.82f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                ) + fadeIn(tween(340))) togetherWith (scaleOut(targetScale = 0.92f) + fadeOut(tween(220)))
            },
            label = "splash1_phase"
        ) { currentPhase ->
            when (currentPhase) {
                1 -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 32.dp)
                    ) {
                        LumiMascot(
                            size = 172.dp,
                            mood = LumiMood.WELCOMING,
                            animatePopIn = true,
                            contentDescription = "LUMI — Maskot SALINGO"
                        )
                    }
                }
                2 -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 32.dp)
                    ) {
                        SalingoWordmark(lightOnDark = true)
                        if (isReturningUser) {
                            Spacer(Modifier.height(22.dp))
                            Text(
                                text = "Memuat jalur belajarmu…",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmIvory.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
                else -> {
                    Spacer(Modifier.size(1.dp))
                }
            }
        }

        TenunMotifStrip(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 26.dp),
            color = TenunGold.copy(alpha = 0.34f),
            height = 16.dp
        )
    }
}

/**
 * 2. Second Splash Screen with LUMI:
 * Warm Ivory canvas, clean speech bubble above transparent floating LUMI with subtle shadow,
 * and pinned bottom CTA button. Fully scrollable middle content for small screens.
 */
@Composable
fun SplashScreenTwo(
    onContinue: () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmIvory)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("splash_screen_2"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TenunMotifStrip(
            modifier = Modifier.padding(top = 12.dp),
            color = SoftBurgundy.copy(alpha = 0.22f),
            height = 12.dp
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = slideInVertically(initialOffsetY = { -24 }) + fadeIn(tween(420))
            ) {
                LumiSpeechBubble(
                    badgeLabel = "LUMI • Penjaga Lumbung Kata",
                    text = stringResource(R.string.splash_lumi_greeting),
                    modifier = Modifier.widthIn(max = 360.dp)
                )
            }

            Spacer(Modifier.height(10.dp))

            AnimatedVisibility(
                visible = visible,
                enter = scaleIn(
                    initialScale = 0.78f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                ) + fadeIn(tween(450))
            ) {
                LumiMascot(
                    size = 224.dp,
                    mood = LumiMood.WELCOMING,
                    animateFloat = true,
                    showGroundShadow = true,
                    contentDescription = "LUMI menyambut pembelajar Bahasa Sasak"
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            SalingoPrimaryButton(
                text = "Lanjutkan",
                onClick = onContinue,
                testTag = "splash2_continue_button",
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * 3. Welcome Screen:
 * Clean Duolingo-inspired opening composition featuring floating transparent LUMI,
 * SALINGO identity, primary "Mulai Belajar" CTA (→ Onboarding 1),
 * and secondary "Sudah Punya Akun" CTA (→ Login / Register screen).
 */
@Composable
fun WelcomeScreen(
    onStartOnboarding: () -> Unit,
    onExistingAccount: () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmIvory)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("welcome_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = scaleIn(
                    initialScale = 0.84f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                ) + fadeIn(tween(400))
            ) {
                LumiMascot(
                    size = 204.dp,
                    mood = LumiMood.WELCOMING,
                    animateFloat = true,
                    showGroundShadow = true,
                    contentDescription = "LUMI — Maskot SALINGO"
                )
            }

            Spacer(Modifier.height(18.dp))

            SalingoWordmark(lightOnDark = false)

            Spacer(Modifier.height(14.dp))

            Text(
                text = stringResource(R.string.welcome_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = DarkText.copy(alpha = 0.82f),
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 400.dp)
            )

            Spacer(Modifier.height(18.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeaderTag(
                    label = "5 Dialek Sasak",
                    backgroundColor = TenunGoldSoft,
                    contentColor = DarkBurgundy
                )
                SectionHeaderTag(
                    label = "Basa Alus",
                    backgroundColor = DustyRose,
                    contentColor = DarkBurgundy
                )
                SectionHeaderTag(
                    label = "Kamus Resmi",
                    backgroundColor = SageGreenSoft,
                    contentColor = SageGreenDark
                )
            }
        }

        // Fixed bottom CTA stack
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SalingoPrimaryButton(
                text = stringResource(R.string.btn_start_learning),
                onClick = onStartOnboarding,
                testTag = "welcome_start_button",
                modifier = Modifier.fillMaxWidth()
            )
            SalingoSecondaryButton(
                text = stringResource(R.string.btn_already_have_account),
                onClick = onExistingAccount,
                testTag = "welcome_existing_account_button",
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * 4 & 5. Onboarding Screens 1 & 2:
 * Top back button + smooth animated progress bar + "Lewati",
 * scrollable center storytelling featuring transparent LUMI as main supporting illustration,
 * and fixed bottom "Lanjutkan" CTA.
 */
@Composable
fun OnboardingFlowScreen(
    onBackToWelcome: () -> Unit,
    onContinueToAuth: () -> Unit
) {
    var step by rememberSaveable { mutableIntStateOf(0) } // 0 = Screen 1, 1 = Screen 2

    BackHandler {
        if (step > 0) step -= 1 else onBackToWelcome()
    }

    val progressTarget = if (step == 0) 0.38f else 0.72f
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "onboarding_progress"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmIvory)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("onboarding_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top navigation & progress bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { if (step > 0) step -= 1 else onBackToWelcome() },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("onboarding_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Kembali",
                    tint = DarkBurgundy
                )
            }

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .weight(1f)
                    .height(10.dp)
                    .clip(RoundedCornerShape(50)),
                color = DarkBurgundy,
                trackColor = DustyRose
            )

            Spacer(Modifier.width(8.dp))

            TextButton(
                onClick = onContinueToAuth,
                modifier = Modifier.testTag("onboarding_skip_button")
            ) {
                Text(
                    text = "Lewati",
                    color = SoftBurgundy,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Scrollable storytelling content with smooth horizontal transition
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                val forward = targetState > initialState
                (slideInHorizontally(tween(300)) { if (forward) it / 3 else -it / 3 } + fadeIn(tween(260))) togetherWith
                    (slideOutHorizontally(tween(220)) { if (forward) -it / 3 else it / 3 } + fadeOut(tween(180)))
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 580.dp),
            label = "onboarding_page_transition"
        ) { currentStep ->
            when (currentStep) {
                0 -> OnboardingStepOneContent()
                else -> OnboardingStepTwoContent()
            }
        }

        // Fixed bottom CTA
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 580.dp)
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            SalingoPrimaryButton(
                text = stringResource(R.string.btn_next),
                onClick = {
                    if (step == 0) step = 1 else onContinueToAuth()
                },
                testTag = "onboarding_next_button",
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun OnboardingStepOneContent() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        LumiSpeechBubble(
            text = "Setiap daerah di Lombok menyimpan kekayaan tutur Sasak yang unik!",
            modifier = Modifier.widthIn(max = 360.dp)
        )
        Spacer(Modifier.height(8.dp))
        LumiMascot(
            size = 196.dp,
            mood = LumiMood.ENCOURAGING,
            animateFloat = true,
            showGroundShadow = true,
            contentDescription = "LUMI memperkenalkan keragaman cerita Bahasa Sasak"
        )
        Spacer(Modifier.height(22.dp))
        Text(
            text = stringResource(R.string.onboarding_1_title),
            style = MaterialTheme.typography.displayMedium,
            color = DarkBurgundy,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.onboarding_1_desc),
            style = MaterialTheme.typography.bodyLarge,
            color = DarkText.copy(alpha = 0.85f),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OnboardingHighlightPill(
                icon = Icons.Rounded.Public,
                title = "Dialek Wilayah",
                subtitle = "Ngeno-Ngene hingga Kuto-Kute",
                accent = TenunGold,
                modifier = Modifier.weight(1f)
            )
            OnboardingHighlightPill(
                icon = Icons.Rounded.AutoStories,
                title = "Basa Sasak Alus",
                subtitle = "Ragam santun lintas wilayah",
                accent = SageGreen,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun OnboardingStepTwoContent() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        LumiSpeechBubble(
            text = "Cukup 5–7 menit sehari, kosakata Sasakmu makin lancar!",
            modifier = Modifier.widthIn(max = 360.dp)
        )
        Spacer(Modifier.height(8.dp))
        LumiMascot(
            size = 196.dp,
            mood = LumiMood.ENCOURAGING,
            animateFloat = true,
            showGroundShadow = true,
            contentDescription = "LUMI menemani kebiasaan belajar harian"
        )
        Spacer(Modifier.height(22.dp))
        Text(
            text = stringResource(R.string.onboarding_2_title),
            style = MaterialTheme.typography.displayMedium,
            color = DarkBurgundy,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.onboarding_2_desc),
            style = MaterialTheme.typography.bodyLarge,
            color = DarkText.copy(alpha = 0.85f),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OnboardingHighlightPill(
                icon = Icons.Rounded.Schedule,
                title = "5–7 Menit",
                subtitle = "Latihan ringkas & interaktif",
                accent = TenunGold,
                modifier = Modifier.weight(1f)
            )
            OnboardingHighlightPill(
                icon = Icons.Rounded.LocalFireDepartment,
                title = "Streak & Kamus",
                subtitle = "NTB 2017 & Selong 2025",
                accent = SageGreen,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun OnboardingHighlightPill(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, DustyRose)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = accent.copy(alpha = 0.2f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = DarkBurgundy,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = DarkBurgundy
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = DarkText.copy(alpha = 0.72f)
                )
            }
        }
    }
}

/**
 * 6. Dedicated Login / Register Screen:
 * Modern, uncluttered authentication screen with:
 * - Continue with Google (Jetpack CredentialManager + Firebase Auth + Firestore cloud sync)
 * - Local Email / Name profile login & creation (saved locally via DataStore)
 * - Continue as Guest
 * Fully scrollable with imePadding() so keyboard never blocks fields or submit actions.
 */
@Composable
fun AuthScreen(
    startInLoginMode: Boolean,
    onBack: () -> Unit,
    onGoogleAuthSuccess: (FirebaseUser) -> Unit,
    onLocalProfileContinue: (displayName: String, email: String) -> Unit,
    onContinueAsGuest: () -> Unit
) {
    var isLoginTab by rememberSaveable { mutableStateOf(startInLoginMode) }
    var nameInput by rememberSaveable { mutableStateOf("") }
    var emailInput by rememberSaveable { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }
    var authError by remember { mutableStateOf<String?>(null) }
    var isGoogleLoading by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val sfx = LocalSalingoSfx.current

    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmIvory)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .testTag("auth_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top bar with Back + Progress + Guest shortcut
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("auth_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Kembali",
                    tint = DarkBurgundy
                )
            }

            LinearProgressIndicator(
                progress = { 0.88f },
                modifier = Modifier
                    .weight(1f)
                    .height(10.dp)
                    .clip(RoundedCornerShape(50)),
                color = DarkBurgundy,
                trackColor = DustyRose
            )

            Spacer(Modifier.width(8.dp))

            TextButton(
                onClick = onContinueAsGuest,
                modifier = Modifier.testTag("auth_top_guest_button")
            ) {
                Text(
                    text = "Tamu",
                    color = SoftBurgundy,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Fully scrollable authentication body
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Friendly LUMI companion row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LumiMascot(
                    size = 94.dp,
                    mood = LumiMood.WELCOMING,
                    animateFloat = true,
                    contentDescription = "LUMI menemani proses masuk"
                )
                Spacer(Modifier.width(12.dp))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(1.2.dp, DustyRose),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = if (isLoginTab) {
                                stringResource(R.string.auth_title_login)
                            } else {
                                stringResource(R.string.auth_title_register)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = DarkBurgundy
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Simpan progres jalur Sasak dan Streak harianmu dengan aman.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DarkText.copy(alpha = 0.78f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // Mode switcher: Masuk / Buat Akun
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = DustyRose.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AuthModeTab(
                        label = "Buat Akun",
                        selected = !isLoginTab,
                        onClick = {
                            sfx?.playOptionSelect()
                            isLoginTab = false
                            formError = null
                        },
                        testTag = "auth_tab_register",
                        modifier = Modifier.weight(1f)
                    )
                    AuthModeTab(
                        label = "Masuk",
                        selected = isLoginTab,
                        onClick = {
                            sfx?.playOptionSelect()
                            isLoginTab = true
                            formError = null
                        },
                        testTag = "auth_tab_login",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // Primary Cloud Auth: Continue with Google via Credential Manager
            if (isGoogleLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = DarkBurgundy,
                        modifier = Modifier.size(36.dp)
                    )
                }
            } else {
                SalingoPrimaryButton(
                    text = stringResource(R.string.btn_continue_google),
                    leadingIcon = Icons.Rounded.AccountCircle,
                    onClick = {
                        authError = null
                        isGoogleLoading = true
                        GoogleAuthHelper.onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = { user ->
                                isGoogleLoading = false
                                onGoogleAuthSuccess(user)
                            },
                            onAuthError = { msg ->
                                isGoogleLoading = false
                                authError = msg
                            },
                            scope = scope,
                            onAuthCancelled = {
                                isGoogleLoading = false
                            }
                        )
                    },
                    testTag = "auth_google_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (!authError.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = authError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            // Subtle divider
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = DustyRose)
                Text(
                    text = "atau profil email lokal",
                    style = MaterialTheme.typography.labelSmall,
                    color = SoftBurgundy,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
                HorizontalDivider(modifier = Modifier.weight(1f), color = DustyRose)
            }

            Spacer(Modifier.height(16.dp))

            // Inline Email / Profile Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                border = BorderStroke(1.dp, DustyRose),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!isLoginTab) {
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it; formError = null },
                            label = { Text("Nama Lengkap") },
                            placeholder = { Text("Contoh: Lalu Rizki / Baiq Sari") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = DarkBurgundy,
                                unfocusedBorderColor = DustyRose
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_name_input")
                        )
                    }

                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = { emailInput = it; formError = null },
                        label = { Text("Alamat Email") },
                        placeholder = { Text("nama@email.com") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Done
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DarkBurgundy,
                            unfocusedBorderColor = DustyRose
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_email_input")
                    )

                    if (formError != null) {
                        Text(
                            text = formError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    SalingoPrimaryButton(
                        text = if (isLoginTab) "Masuk dengan Email" else "Buat Profil & Lanjutkan",
                        containerColor = SoftBurgundy,
                        shadowColor = DarkBurgundy,
                        onClick = {
                            val trimmedEmail = emailInput.trim()
                            val trimmedName = nameInput.trim()
                            if (!trimmedEmail.contains("@") || !trimmedEmail.contains(".")) {
                                formError = "Masukkan alamat email yang valid."
                            } else if (!isLoginTab && trimmedName.length < 2) {
                                formError = "Masukkan nama minimal 2 karakter."
                            } else {
                                val resolvedName = if (trimmedName.isNotBlank()) {
                                    trimmedName
                                } else {
                                    trimmedEmail.substringBefore("@").replaceFirstChar { it.uppercase() }
                                }
                                onLocalProfileContinue(resolvedName, trimmedEmail)
                            }
                        },
                        testTag = "auth_email_submit_button",
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = SageGreenDark,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Profil email disimpan secara lokal di perangkat. Gunakan Lanjutkan dengan Google untuk sinkronisasi cloud lintas perangkat.",
                            style = MaterialTheme.typography.labelSmall,
                            color = DarkText.copy(alpha = 0.72f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            SalingoSecondaryButton(
                text = stringResource(R.string.btn_continue_guest),
                leadingIcon = Icons.Rounded.Explore,
                onClick = onContinueAsGuest,
                testTag = "auth_guest_button",
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun AuthModeTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = 44.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) DarkBurgundy else Color.Transparent
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = if (selected) WarmIvory else SoftBurgundy
            )
        }
    }
}

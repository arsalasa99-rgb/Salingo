package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.audio.audio_metadata.AudioAsset
import com.example.audio.audio_metadata.AudioPlaybackSpeed
import com.example.audio.audio_metadata.SupportedAudioFormats
import com.example.audio.audio_player.LocalLearningAudio
import com.example.audio.audio_player.LocalSalingoSfx
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.CorrectGreenContainer
import com.example.ui.theme.DarkBurgundy
import com.example.ui.theme.DarkText
import com.example.ui.theme.DustyRose
import com.example.ui.theme.DustyRoseDark
import com.example.ui.theme.SageGreenDark
import com.example.ui.theme.SageGreenSoft
import com.example.ui.theme.SoftBurgundy
import com.example.ui.theme.TenunGold
import com.example.ui.theme.TenunGoldDark
import com.example.ui.theme.TenunGoldSoft
import com.example.ui.theme.WarmIvory

/**
 * Subtle animation moods for LUMI — Penjaga Lumbung Kata.
 * Always preserves the exact official transparent PNG character identity and proportions.
 */
enum class LumiMood {
    IDLE,
    WELCOMING,
    CELEBRATING,
    THINKING,
    ENCOURAGING,
    CONCERNED_FRIENDLY
}

/**
 * Official transparent LUMI — Penjaga Lumbung Kata mascot renderer.
 * Preserves exact original transparent PNG proportions without artificial borders or frames,
 * enhanced with subtle expressive mood animations.
 */
@Composable
fun LumiMascot(
    modifier: Modifier = Modifier,
    size: Dp = 180.dp,
    contentDescription: String = "LUMI, Penjaga Lumbung Kata",
    mood: LumiMood = LumiMood.IDLE,
    animateFloat: Boolean = false,
    animatePopIn: Boolean = false,
    showGroundShadow: Boolean = false
) {
    var popped by remember(mood, animatePopIn) { mutableStateOf(!animatePopIn) }
    LaunchedEffect(mood, animatePopIn) {
        if (animatePopIn) popped = true
    }

    val popScale by animateFloatAsState(
        targetValue = if (popped) 1f else 0.72f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "lumi_pop_scale"
    )

    val shouldAnimateMotion = animateFloat || mood != LumiMood.IDLE
    val infinite = rememberInfiniteTransition(label = "lumi_mood_motion")

    val motionY by if (shouldAnimateMotion) {
        val (fromY, toY, duration) = when (mood) {
            LumiMood.CELEBRATING -> Triple(-9f, 2f, 680)
            LumiMood.WELCOMING -> Triple(-6f, 3f, 1450)
            LumiMood.THINKING -> Triple(-2.5f, 2.5f, 2100)
            LumiMood.ENCOURAGING -> Triple(-4.5f, 2.5f, 1550)
            LumiMood.CONCERNED_FRIENDLY -> Triple(-1.5f, 2f, 1800)
            LumiMood.IDLE -> Triple(-5f, 4f, 1750)
        }
        infinite.animateFloat(
            initialValue = fromY,
            targetValue = toY,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = duration, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "lumi_motion_y"
        )
    } else {
        remember { mutableStateOf(0f) }
    }

    val motionRotation by if (shouldAnimateMotion) {
        val (fromDeg, toDeg, duration) = when (mood) {
            LumiMood.CELEBRATING -> Triple(-5.5f, 5.5f, 680)
            LumiMood.WELCOMING -> Triple(-3.2f, 3.2f, 1500)
            LumiMood.THINKING -> Triple(-4.5f, 3.5f, 2200)
            LumiMood.ENCOURAGING -> Triple(-2.5f, 2.5f, 1600)
            LumiMood.CONCERNED_FRIENDLY -> Triple(-4f, 1.5f, 1400)
            LumiMood.IDLE -> Triple(0f, 0f, 1750)
        }
        infinite.animateFloat(
            initialValue = fromDeg,
            targetValue = toDeg,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = duration, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "lumi_motion_rot"
        )
    } else {
        remember { mutableStateOf(0f) }
    }

    val pulseScale by if (mood == LumiMood.CELEBRATING || mood == LumiMood.ENCOURAGING) {
        infinite.animateFloat(
            initialValue = 1.0f,
            targetValue = if (mood == LumiMood.CELEBRATING) 1.06f else 1.03f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (mood == LumiMood.CELEBRATING) 680 else 1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "lumi_pulse_scale"
        )
    } else {
        remember { mutableStateOf(1f) }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(size),
            contentAlignment = Alignment.Center
        ) {
            if (mood == LumiMood.CELEBRATING) {
                val sparklePhase by infinite.animateFloat(
                    initialValue = 0.35f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 720, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "lumi_sparkle"
                )
                Canvas(modifier = Modifier.matchParentSize()) {
                    val w = this.size.width
                    val h = this.size.height
                    drawCircle(
                        color = TenunGold.copy(alpha = 0.72f * sparklePhase),
                        radius = w * 0.032f,
                        center = Offset(w * 0.14f, h * 0.22f)
                    )
                    drawCircle(
                        color = CorrectGreen.copy(alpha = 0.65f * (1.25f - sparklePhase).coerceIn(0f, 1f)),
                        radius = w * 0.026f,
                        center = Offset(w * 0.86f, h * 0.18f)
                    )
                    drawCircle(
                        color = TenunGold.copy(alpha = 0.65f * (1.25f - sparklePhase).coerceIn(0f, 1f)),
                        radius = w * 0.022f,
                        center = Offset(w * 0.90f, h * 0.42f)
                    )
                    drawCircle(
                        color = SoftBurgundy.copy(alpha = 0.42f * sparklePhase),
                        radius = w * 0.020f,
                        center = Offset(w * 0.10f, h * 0.48f)
                    )
                }
            }

            Image(
                painter = painterResource(id = R.drawable.img_lumi_official),
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(size)
                    .scale(popScale * pulseScale)
                    .rotate(motionRotation)
                    .offset(y = motionY.dp)
            )
        }

        if (showGroundShadow) {
            val shadowScale = (1f - (motionY / 38f)).coerceIn(0.84f, 1.08f)
            Canvas(
                modifier = Modifier
                    .width(size * 0.54f * shadowScale)
                    .height((size * 0.08f).coerceAtLeast(10.dp))
            ) {
                drawOval(
                    color = DarkBurgundy.copy(alpha = 0.12f),
                    topLeft = Offset.Zero,
                    size = Size(this.size.width, this.size.height)
                )
            }
        }
    }
}

/**
 * Clean Duolingo-inspired speech bubble with downward pointer tail for LUMI.
 */
@Composable
fun LumiSpeechBubble(
    text: String,
    modifier: Modifier = Modifier,
    badgeLabel: String? = null,
    bubbleColor: Color = Color.White,
    borderColor: Color = DustyRose,
    textColor: Color = DarkText
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = bubbleColor,
            border = BorderStroke(1.5.dp, borderColor),
            shadowElevation = 2.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (!badgeLabel.isNullOrBlank()) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = SoftBurgundy
                    )
                    Spacer(Modifier.height(4.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    textAlign = TextAlign.Center
                )
            }
        }
        Canvas(
            modifier = Modifier
                .width(22.dp)
                .height(11.dp)
                .offset(y = (-1.5).dp)
        ) {
            val fillPath = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width / 2f, size.height)
                close()
            }
            drawPath(path = fillPath, color = bubbleColor)
            val strokePath = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width / 2f, size.height)
                lineTo(size.width, 0f)
            }
            drawPath(path = strokePath, color = borderColor, style = Stroke(width = 3.2f))
        }
    }
}

/**
 * Compact recognizable speaker pill rendered ONLY when a real audio asset is available.
 * Distinguishes verified native-speaker recordings from temporary/unverified audio.
 */
@Composable
fun SasakAudioPlayButton(
    asset: AudioAsset,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    darkSurface: Boolean = false,
    testTag: String? = null
) {
    val learningAudio = LocalLearningAudio.current
    val sfx = LocalSalingoSfx.current
    val playbackState = learningAudio?.playbackState?.collectAsStateWithLifecycle()?.value
    val isThisActive = playbackState?.activeKey == asset.id
    val isPlaying = isThisActive && playbackState?.isPlaying == true

    val bgColor = when {
        darkSurface && isPlaying -> TenunGold
        darkSurface -> TenunGold.copy(alpha = 0.22f)
        isPlaying -> DarkBurgundy
        asset.isVerifiedNative -> SageGreenSoft
        else -> TenunGoldSoft
    }
    val fgColor = when {
        darkSurface && isPlaying -> DarkBurgundy
        darkSurface -> WarmIvory
        isPlaying -> WarmIvory
        asset.isVerifiedNative -> SageGreenDark
        else -> DarkBurgundy
    }
    val borderColor = when {
        darkSurface -> TenunGold.copy(alpha = 0.7f)
        isPlaying -> DarkBurgundy
        asset.isVerifiedNative -> SageGreenDark.copy(alpha = 0.45f)
        else -> TenunGoldDark.copy(alpha = 0.45f)
    }

    Surface(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 42.dp)
            .let { if (testTag != null) it.testTag(testTag) else it }
            .clip(RoundedCornerShape(50))
            .clickable {
                sfx?.playAudioCue()
                learningAudio?.togglePlayFile(
                    key = asset.id,
                    filePath = asset.storedFilePath,
                    bypassLearningAudioToggle = false
                )
            },
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = BorderStroke(1.2.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 10.dp else 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.VolumeUp,
                contentDescription = if (isPlaying) "Jeda audio ${asset.title}" else "Putar audio ${asset.title}",
                tint = fgColor,
                modifier = Modifier.size(18.dp)
            )
            if (!compact) {
                Text(
                    text = if (isPlaying) "Memutar…" else asset.validationStatus.shortBadge,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = fgColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (asset.isVerifiedNative) {
                Icon(
                    imageVector = Icons.Rounded.Verified,
                    contentDescription = "Penutur asli terverifikasi",
                    tint = if (isPlaying && !darkSurface) TenunGold else fgColor,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

/**
 * Full inline learning-audio player card with Play/Pause, Replay, live progress bar,
 * duration readout, speed selector (0.75x / 1x / 1.25x), and verified-native badge.
 */
@Composable
fun SasakAudioControlCard(
    asset: AudioAsset,
    modifier: Modifier = Modifier,
    darkSurface: Boolean = false
) {
    val learningAudio = LocalLearningAudio.current
    val sfx = LocalSalingoSfx.current
    val playbackState = learningAudio?.playbackState?.collectAsStateWithLifecycle()?.value
    val isThisActive = playbackState?.activeKey == asset.id
    val isPlaying = isThisActive && playbackState?.isPlaying == true
    val currentPos = if (isThisActive) playbackState?.positionMs ?: 0L else 0L
    val totalDur = if (isThisActive && (playbackState?.durationMs ?: 0L) > 0L) {
        playbackState!!.durationMs
    } else {
        asset.durationMs
    }
    val progress = if (totalDur > 0L) (currentPos.toFloat() / totalDur.toFloat()).coerceIn(0f, 1f) else 0f
    val activeSpeed = playbackState?.speed ?: AudioPlaybackSpeed.NORMAL_1_0

    val containerColor = if (darkSurface) SoftBurgundy else MaterialTheme.colorScheme.surfaceContainerLowest
    val titleColor = if (darkSurface) WarmIvory else DarkBurgundy
    val subColor = if (darkSurface) TenunGoldSoft else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(1.2.dp, if (darkSurface) TenunGold.copy(alpha = 0.55f) else TenunGold.copy(alpha = 0.65f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable {
                            sfx?.playAudioCue()
                            learningAudio?.togglePlayFile(
                                key = asset.id,
                                filePath = asset.storedFilePath,
                                bypassLearningAudioToggle = false
                            )
                        }
                        .testTag("audio_card_play_${asset.id}"),
                    shape = CircleShape,
                    color = if (darkSurface) TenunGold else DarkBurgundy
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Jeda audio" else "Putar audio",
                            tint = if (darkSurface) DarkBurgundy else WarmIvory,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = asset.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        SectionHeaderTag(
                            label = asset.validationStatus.shortBadge,
                            backgroundColor = if (asset.isVerifiedNative) CorrectGreenContainer else DustyRose,
                            contentColor = if (asset.isVerifiedNative) CorrectGreen else SoftBurgundy
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    val metaText = buildString {
                        if (asset.speakerName.isNotBlank()) append("Penutur: ${asset.speakerName}")
                        if (asset.dialectLabel.isNotBlank()) {
                            if (isNotEmpty()) append(" • ")
                            append(asset.dialectLabel)
                        }
                        if (isEmpty()) append(asset.fileName)
                    }
                    Text(
                        text = metaText,
                        style = MaterialTheme.typography.labelSmall,
                        color = subColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = {
                        sfx?.playAudioCue()
                        if (isThisActive && playbackState?.isPrepared == true) {
                            learningAudio?.replay(bypassLearningAudioToggle = false)
                        } else {
                            learningAudio?.playFile(
                                key = asset.id,
                                filePath = asset.storedFilePath,
                                bypassLearningAudioToggle = false
                            )
                        }
                    },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Replay,
                        contentDescription = "Putar ulang audio",
                        tint = if (darkSurface) TenunGold else SoftBurgundy,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                color = if (darkSurface) TenunGold else DarkBurgundy,
                trackColor = if (darkSurface) DarkBurgundy.copy(alpha = 0.45f) else DustyRose
            )

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${SupportedAudioFormats.formatDuration(currentPos)} / ${SupportedAudioFormats.formatDuration(totalDur)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = subColor,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AudioPlaybackSpeed.entries.forEach { spd ->
                        val selected = activeSpeed == spd
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    sfx?.playOptionSelect()
                                    learningAudio?.setSpeed(spd)
                                },
                            shape = RoundedCornerShape(8.dp),
                            color = when {
                                selected && darkSurface -> TenunGold
                                selected -> DarkBurgundy
                                darkSurface -> DarkBurgundy.copy(alpha = 0.4f)
                                else -> DustyRose.copy(alpha = 0.65f)
                            }
                        ) {
                            Text(
                                text = spd.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = when {
                                    selected && darkSurface -> DarkBurgundy
                                    selected -> WarmIvory
                                    darkSurface -> WarmIvory
                                    else -> SoftBurgundy
                                },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Subtle Sasak Tenun Songket geometric diamond motif ribbon rendered cleanly in Canvas.
 */
@Composable
fun TenunMotifStrip(
    modifier: Modifier = Modifier,
    color: Color = TenunGold.copy(alpha = 0.45f),
    height: Dp = 14.dp
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val h = size.height
        val w = size.width
        val step = h * 1.4f
        val midY = h / 2f
        val r = h * 0.38f

        var x = step / 2f
        while (x < w) {
            val diamond = Path().apply {
                moveTo(x, midY - r)
                lineTo(x + r, midY)
                lineTo(x, midY + r)
                lineTo(x - r, midY)
                close()
            }
            drawPath(diamond, color = color, style = Stroke(width = 1.6f))
            drawCircle(color = color, radius = r * 0.25f, center = Offset(x, midY))
            x += step
        }
    }
}

/**
 * Tactile Duolingo-inspired 3D-lip primary button in SALINGO's brand palette with subtle tap sound.
 */
@Composable
fun SalingoPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = DarkBurgundy,
    shadowColor: Color = Color(0xFF26000D),
    contentColor: Color = WarmIvory,
    leadingIcon: ImageVector? = null,
    playClickSound: Boolean = true,
    testTag: String? = null
) {
    val sfx = LocalSalingoSfx.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressOffset by animateDpAsState(if (isPressed && enabled) 3.dp else 0.dp, label = "btn_press")

    val bg = if (enabled) containerColor else DustyRose
    val lip = if (enabled) shadowColor else DustyRoseDark
    val fg = if (enabled) contentColor else DarkText.copy(alpha = 0.45f)

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 56.dp)
            .let { if (testTag != null) it.testTag(testTag) else it }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = {
                    if (playClickSound) sfx?.playButtonTap()
                    onClick()
                }
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .offset(y = 4.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(lip)
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .offset(y = pressOffset),
            shape = RoundedCornerShape(16.dp),
            color = bg
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun SalingoSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    playClickSound: Boolean = true,
    testTag: String? = null
) {
    val sfx = LocalSalingoSfx.current
    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = 52.dp)
            .let { if (testTag != null) it.testTag(testTag) else it }
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled) {
                if (playClickSound) sfx?.playButtonTap()
                onClick()
            },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Companion guidance card featuring borderless transparent LUMI beside the speech message.
 */
@Composable
fun LumiSpeechCard(
    message: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    avatarSize: Dp = 70.dp,
    mood: LumiMood = LumiMood.ENCOURAGING
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LumiMascot(
                size = avatarSize,
                mood = mood,
                contentDescription = "LUMI, Penjaga Lumbung Kata"
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "LUMI • Penjaga Lumbung Kata",
                    style = MaterialTheme.typography.labelSmall,
                    color = SoftBurgundy,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun StreakBadgePill(
    currentStreak: Int,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val sfx = LocalSalingoSfx.current
    val active = currentStreak > 0
    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = 40.dp)
            .clip(RoundedCornerShape(50))
            .let {
                if (onClick != null) {
                    it.clickable {
                        sfx?.playButtonTap()
                        onClick()
                    }
                } else {
                    it
                }
            },
        shape = RoundedCornerShape(50),
        color = if (active) TenunGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, if (active) TenunGoldDark else MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.LocalFireDepartment,
                contentDescription = "Streak harian",
                tint = if (active) TenunGoldDark else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = "$currentStreak",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = if (active) DarkBurgundy else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun SalingoLogoBadge(
    size: Dp = 112.dp,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(28.dp),
        color = DarkBurgundy,
        border = BorderStroke(2.5.dp, TenunGold),
        shadowElevation = 8.dp
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_salingo_lumi_foreground),
            contentDescription = "Logo SALINGO",
            contentScale = ContentScale.Crop,
            modifier = Modifier.clip(RoundedCornerShape(26.dp))
        )
    }
}

@Composable
fun SalingoWordmark(
    lightOnDark: Boolean = true,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "SALINGO",
            style = MaterialTheme.typography.displayLarge.copy(
                letterSpacing = 4.sp,
                fontWeight = FontWeight.ExtraBold
            ),
            color = if (lightOnDark) WarmIvory else DarkBurgundy
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Learn Sasak. Live the Culture.",
            style = MaterialTheme.typography.labelLarge,
            color = if (lightOnDark) TenunGold else SoftBurgundy
        )
    }
}

@Composable
fun SectionHeaderTag(
    label: String,
    backgroundColor: Color,
    contentColor: Color,
    paddingValues: PaddingValues = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = backgroundColor
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = contentColor,
            modifier = Modifier.padding(paddingValues)
        )
    }
}

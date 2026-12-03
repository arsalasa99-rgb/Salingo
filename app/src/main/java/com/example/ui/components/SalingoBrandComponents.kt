package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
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
import com.example.data.model.LearningHistoryItem
import com.example.data.model.StreakInfo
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
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/**
 * Context-aware expressive poses & animation moods for LUMI — Penjaga Lumbung Kata.
 * Every pose preserves LUMI's exact official Bale Lumbung character identity, colors, and proportions.
 */
enum class LumiMood {
    IDLE,
    WELCOMING,
    STUDYING,
    CELEBRATING,
    UNIT_COMPLETE,
    THINKING,
    ENCOURAGING,
    CONCERNED_FRIENDLY,
    RESTING
}

private fun lumiDrawableForMood(mood: LumiMood): Int {
    return when (mood) {
        LumiMood.WELCOMING -> R.drawable.img_lumi_welcoming
        LumiMood.THINKING -> R.drawable.img_lumi_thinking
        LumiMood.CELEBRATING, LumiMood.UNIT_COMPLETE -> R.drawable.img_lumi_celebrating
        LumiMood.CONCERNED_FRIENDLY -> R.drawable.img_lumi_comforting
        LumiMood.RESTING -> R.drawable.img_lumi_resting
        LumiMood.IDLE, LumiMood.STUDYING, LumiMood.ENCOURAGING -> R.drawable.img_lumi_official
    }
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
            LumiMood.CELEBRATING, LumiMood.UNIT_COMPLETE -> Triple(-9f, 2f, 680)
            LumiMood.WELCOMING -> Triple(-6f, 3f, 1450)
            LumiMood.THINKING -> Triple(-2.5f, 2.5f, 2100)
            LumiMood.ENCOURAGING, LumiMood.STUDYING -> Triple(-4.5f, 2.5f, 1550)
            LumiMood.CONCERNED_FRIENDLY -> Triple(-1.5f, 2f, 1800)
            LumiMood.RESTING -> Triple(-1.5f, 1.5f, 2600)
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
            LumiMood.CELEBRATING, LumiMood.UNIT_COMPLETE -> Triple(-4.5f, 4.5f, 680)
            LumiMood.WELCOMING -> Triple(-2.5f, 2.5f, 1500)
            LumiMood.THINKING -> Triple(-3.0f, 2.5f, 2200)
            LumiMood.ENCOURAGING, LumiMood.STUDYING -> Triple(-2.0f, 2.0f, 1600)
            LumiMood.CONCERNED_FRIENDLY -> Triple(-2.8f, 1.2f, 1500)
            LumiMood.RESTING -> Triple(-1.2f, 1.2f, 2800)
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

    val pulseScale by if (mood == LumiMood.CELEBRATING || mood == LumiMood.UNIT_COMPLETE || mood == LumiMood.ENCOURAGING) {
        infinite.animateFloat(
            initialValue = 1.0f,
            targetValue = if (mood == LumiMood.CELEBRATING || mood == LumiMood.UNIT_COMPLETE) 1.05f else 1.025f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (mood == LumiMood.CELEBRATING || mood == LumiMood.UNIT_COMPLETE) 680 else 1500, easing = FastOutSlowInEasing),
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
            if (mood == LumiMood.CELEBRATING || mood == LumiMood.UNIT_COMPLETE) {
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

            Crossfade(
                targetState = lumiDrawableForMood(mood),
                animationSpec = tween(durationMillis = 220),
                label = "lumi_pose_crossfade"
            ) { drawableRes ->
                Image(
                    painter = painterResource(id = drawableRes),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(size)
                        .scale(popScale * pulseScale)
                        .rotate(motionRotation)
                        .offset(y = motionY.dp)
                )
            }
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

/**
 * 3D-rendered Golden Flame Streak pill with subtle increment bounce and Tenun Gold warmth.
 */
@Composable
fun StreakBadgePill(
    currentStreak: Int,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val sfx = LocalSalingoSfx.current
    val active = currentStreak > 0
    var popTrigger by remember { mutableStateOf(false) }
    LaunchedEffect(currentStreak) {
        if (currentStreak > 0) {
            popTrigger = true
            kotlinx.coroutines.delay(240)
            popTrigger = false
        }
    }
    val bumpScale by animateFloatAsState(
        targetValue = if (popTrigger) 1.14f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "streak_pill_bump"
    )

    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = 40.dp)
            .scale(bumpScale)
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
        color = if (active) DarkBurgundy else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            width = if (active) 1.4.dp else 1.dp,
            color = if (active) TenunGold else MaterialTheme.colorScheme.outlineVariant
        ),
        shadowElevation = if (active) 3.dp else 0.dp
    ) {
        Row(
            modifier = Modifier.padding(start = 8.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_streak_3d_flame),
                contentDescription = "Api streak 3D",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(28.dp)
                    .alpha(if (active) 1f else 0.45f)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = "$currentStreak",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = if (active) TenunGold else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Interactive 3D-rendered Streak Showcase Card with 7-day learning calendar and milestone progress.
 */
@Composable
fun Streak3DShowcaseCard(
    streakInfo: StreakInfo,
    recentHistory: List<LearningHistoryItem>,
    modifier: Modifier = Modifier,
    onStartPracticeClick: (() -> Unit)? = null
) {
    val active = streakInfo.currentStreak > 0
    val milestones = listOf(3, 7, 14, 30)
    val nextMilestone = milestones.firstOrNull { it > streakInfo.currentStreak } ?: 30
    val milestoneProgress = (streakInfo.currentStreak.toFloat() / nextMilestone.toFloat()).coerceIn(0f, 1f)
    val hitMilestone = streakInfo.currentStreak in milestones

    val activeDates = remember(recentHistory, streakInfo.lastActivityDate) {
        buildSet {
            recentHistory.forEach { if (it.activityDate.isNotBlank()) add(it.activityDate) }
            if (streakInfo.lastActivityDate.isNotBlank()) add(streakInfo.lastActivityDate)
        }
    }
    val today = remember { LocalDate.now() }
    val lastSevenDays = remember(today) {
        (6 downTo 0).map { offset -> today.minusDays(offset.toLong()) }
    }

    val infinite = rememberInfiniteTransition(label = "streak_3d_glow")
    val flameBreath by infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flame_breath"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("streak_3d_showcase_card"),
        shape = RoundedCornerShape(24.dp),
        color = DarkBurgundy,
        border = BorderStroke(1.5.dp, TenunGold.copy(alpha = 0.75f)),
        shadowElevation = 6.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(DarkBurgundy, SoftBurgundy, Color(0xFF4C0820))
                    )
                )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(82.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (active) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            TenunGold.copy(alpha = 0.42f),
                                            TenunGold.copy(alpha = 0.0f)
                                        )
                                    ),
                                    radius = size.minDimension * 0.5f * flameBreath
                                )
                            }
                        }
                        Image(
                            painter = painterResource(id = R.drawable.img_streak_3d_flame),
                            contentDescription = "Ikon Streak 3D SALINGO",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(74.dp)
                                .scale(if (active) flameBreath else 0.92f)
                                .alpha(if (active) 1f else 0.55f)
                        )
                    }

                    Spacer(Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${streakInfo.currentStreak} Hari Beruntun",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = WarmIvory
                            )
                            if (hitMilestone) {
                                SectionHeaderTag(
                                    label = "Milestone!",
                                    backgroundColor = TenunGold,
                                    contentColor = DarkBurgundy
                                )
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = when {
                                hitMilestone -> "Luar biasa! Kamu mencapai target ${streakInfo.currentStreak} hari belajar Sasak!"
                                active -> "Rekor terbaik: ${streakInfo.longestStreak} hari • Target berikut: $nextMilestone hari"
                                else -> "Selesaikan 1 pelajaran hari ini untuk menyalakan api belajarmu!"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmIvory.copy(alpha = 0.88f)
                        )
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { milestoneProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(50)),
                            color = TenunGold,
                            trackColor = WarmIvory.copy(alpha = 0.22f)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                TenunMotifStrip(color = TenunGold.copy(alpha = 0.35f), height = 8.dp)
                Spacer(Modifier.height(10.dp))

                // 7-day learning activity calendar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    lastSevenDays.forEach { date ->
                        val iso = date.toString()
                        val isDayActive = iso in activeDates
                        val isToday = date == today
                        val dayLabel = shortIndonesianDayLabel(date.dayOfWeek)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width(38.dp)
                        ) {
                            Text(
                                text = dayLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (isToday) TenunGold else WarmIvory.copy(alpha = 0.72f)
                            )
                            Spacer(Modifier.height(5.dp))
                            Surface(
                                modifier = Modifier.size(32.dp),
                                shape = CircleShape,
                                color = when {
                                    isDayActive -> TenunGold
                                    isToday -> WarmIvory.copy(alpha = 0.16f)
                                    else -> WarmIvory.copy(alpha = 0.08f)
                                },
                                border = BorderStroke(
                                    width = if (isToday) 1.5.dp else 1.dp,
                                    color = if (isDayActive || isToday) TenunGold else WarmIvory.copy(alpha = 0.2f)
                                )
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (isDayActive) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Aktif pada $iso",
                                            tint = DarkBurgundy,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    } else {
                                        Text(
                                            text = "${date.dayOfMonth}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = WarmIvory.copy(alpha = 0.72f),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Milestone chips (3, 7, 14, 30)
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    milestones.forEach { target ->
                        val reached = streakInfo.longestStreak >= target || streakInfo.currentStreak >= target
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            color = if (reached) TenunGold.copy(alpha = 0.24f) else WarmIvory.copy(alpha = 0.08f),
                            border = BorderStroke(
                                1.dp,
                                if (reached) TenunGold else WarmIvory.copy(alpha = 0.2f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = if (reached) TenunGold else WarmIvory.copy(alpha = 0.45f),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${target}h",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (reached) TenunGold else WarmIvory.copy(alpha = 0.65f)
                                )
                            }
                        }
                    }
                }

                if (onStartPracticeClick != null && !active) {
                    Spacer(Modifier.height(12.dp))
                    SalingoPrimaryButton(
                        text = "Nyalakan Streak Hari Ini",
                        onClick = onStartPracticeClick,
                        containerColor = TenunGold,
                        shadowColor = TenunGoldDark,
                        contentColor = DarkBurgundy,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "streak_start_practice_button"
                    )
                }
            }
        }
    }
}

private fun shortIndonesianDayLabel(dayOfWeek: DayOfWeek): String {
    return when (dayOfWeek) {
        DayOfWeek.MONDAY -> "Sen"
        DayOfWeek.TUESDAY -> "Sel"
        DayOfWeek.WEDNESDAY -> "Rab"
        DayOfWeek.THURSDAY -> "Kam"
        DayOfWeek.FRIDAY -> "Jum"
        DayOfWeek.SATURDAY -> "Sab"
        DayOfWeek.SUNDAY -> "Min"
    }
}

/**
 * Interactive ModalBottomSheet displaying the full 3D Streak calendar, LUMI encouragement, and milestones.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StreakDetailModal(
    streakInfo: StreakInfo,
    recentHistory: List<LearningHistoryItem>,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LumiMascot(
                    size = 76.dp,
                    mood = when {
                        streakInfo.currentStreak >= 3 -> LumiMood.CELEBRATING
                        streakInfo.currentStreak > 0 -> LumiMood.ENCOURAGING
                        else -> LumiMood.RESTING
                    },
                    contentDescription = "LUMI menyemangati streak belajar"
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Streak Belajar SALINGO",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = DarkBurgundy
                    )
                    Text(
                        text = if (streakInfo.currentStreak > 0) {
                            "Pertahankan konsistensimu mempelajari Bahasa Sasak setiap hari!"
                        } else {
                            "Belajar 3 menit setiap hari membantu kosakata Sasak melekat lebih cepat."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Streak3DShowcaseCard(
                streakInfo = streakInfo,
                recentHistory = recentHistory
            )
            Spacer(Modifier.height(16.dp))
            SalingoSecondaryButton(
                text = "Tutup",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                testTag = "streak_modal_close"
            )
            Spacer(Modifier.height(20.dp))
        }
    }
}

/**
 * Compact header bar with manual expand/collapse toggle so headers never dominate screen space.
 */
@Composable
fun CompactExpandableHeader(
    title: String,
    subtitle: String? = null,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    modifier: Modifier = Modifier,
    toggleTestTag: String = "header_expand_toggle",
    trailingActions: @Composable () -> Unit = {},
    expandedContent: @Composable () -> Unit
) {
    val sfx = LocalSalingoSfx.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = SoftBurgundy,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                trailingActions()
                IconButton(
                    onClick = {
                        sfx?.playSheetToggle()
                        onToggleExpanded()
                    },
                    modifier = Modifier
                        .size(44.dp)
                        .testTag(toggleTestTag)
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Sembunyikan info header" else "Tampilkan info header",
                        tint = SoftBurgundy
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)) {
                    expandedContent()
                }
            }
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

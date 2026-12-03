package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.audio_player.LocalSalingoSfx
import com.example.data.model.CurriculumLevel
import com.example.data.model.CurriculumSection
import com.example.data.model.CurriculumUnit
import com.example.data.model.LearningHistoryItem
import com.example.data.model.LearningPathway
import com.example.data.model.NodeType
import com.example.data.model.PathwayProgressState
import com.example.data.model.StreakInfo
import com.example.ui.components.LumiMascot
import com.example.ui.components.LumiMood
import com.example.ui.components.SalingoPrimaryButton
import com.example.ui.components.SectionHeaderTag
import com.example.ui.components.StreakBadgePill
import com.example.ui.components.StreakDetailModal
import com.example.ui.components.TenunMotifStrip
import com.example.ui.theme.SageGreenSoft
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.CorrectGreenContainer
import com.example.ui.theme.DarkBurgundy
import com.example.ui.theme.DarkText
import com.example.ui.theme.DustyRose
import com.example.ui.theme.DustyRoseDark
import com.example.ui.theme.LockedNodeBorder
import com.example.ui.theme.LockedNodeFill
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SageGreenDark
import com.example.ui.theme.SoftBurgundy
import com.example.ui.theme.TenunGold
import com.example.ui.theme.TenunGoldDark
import com.example.ui.theme.TenunGoldSoft
import com.example.ui.theme.WarmIvory

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LearningPathScreen(
    activePathway: LearningPathway,
    sections: List<CurriculumSection>,
    progress: PathwayProgressState,
    streak: StreakInfo,
    recentHistory: List<LearningHistoryItem> = emptyList(),
    onSwitchPathwayClick: () -> Unit,
    onOpenGuidebook: (unitId: String) -> Unit,
    onStartLevel: (levelId: String) -> Unit,
    onOpenProfileStreak: () -> Unit
) {
    var selectedNode by remember { mutableStateOf<Pair<CurriculumUnit, CurriculumLevel>?>(null) }
    var headerExpanded by rememberSaveable { mutableStateOf(false) }
    var showStreakModal by remember { mutableStateOf(false) }
    val pathListState = rememberSaveable(activePathway.id, saver = LazyListState.Saver) { LazyListState() }
    val sfx = LocalSalingoSfx.current

    val allLevels = remember(sections) { sections.flatMap { it.units }.flatMap { it.levels } }
    val validatedCount = remember(allLevels) { allLevels.count { it.isContentValidated } }
    val completedCount = progress.completedLevelIds.size
    val progressFraction = if (allLevels.isEmpty()) 0f else completedCount.toFloat() / allLevels.size.toFloat()
    val animatedPathProgress by animateFloatAsState(
        targetValue = progressFraction.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "pathway_overall_progress"
    )

    // Determine current active unlocked level ID (first unlocked & validated level not yet completed)
    val currentActiveLevelId = remember(allLevels, progress) {
        allLevels.firstOrNull { level ->
            level.isContentValidated &&
                isLevelUnlocked(level, allLevels, progress) &&
                level.id !in progress.completedLevelIds
        }?.id ?: allLevels.lastOrNull { it.isContentValidated && isLevelUnlocked(it, allLevels, progress) }?.id
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .testTag("learning_path_screen")
    ) {
        // Compact Collapsible Top Status Header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            shadowElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Compact Pathway Switcher Pill
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 40.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                sfx?.playButtonTap()
                                onSwitchPathwayClick()
                            }
                            .testTag("pathway_switcher_button"),
                        shape = RoundedCornerShape(14.dp),
                        color = DarkBurgundy,
                        border = BorderStroke(1.dp, TenunGold.copy(alpha = 0.65f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = TenunGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = activePathway.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = WarmIvory,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Ganti jalur belajar",
                                tint = TenunGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // 3D Streak Pill -> Opens Streak Calendar & Milestone Modal
                    StreakBadgePill(
                        currentStreak = streak.currentStreak,
                        onClick = { showStreakModal = true },
                        modifier = Modifier.testTag("home_streak_badge")
                    )

                    // Manual Header Expand/Collapse Toggle
                    IconButton(
                        onClick = {
                            sfx?.playSheetToggle()
                            headerExpanded = !headerExpanded
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("learning_path_header_toggle")
                    ) {
                        Icon(
                            imageVector = if (headerExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (headerExpanded) "Sembunyikan progres header" else "Tampilkan progres header",
                            tint = SoftBurgundy
                        )
                    }
                }

                // Thin hairline progress indicator even when collapsed
                if (!headerExpanded) {
                    Spacer(Modifier.height(5.dp))
                    LinearProgressIndicator(
                        progress = { animatedPathProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(50)),
                        color = TenunGold,
                        trackColor = DustyRose.copy(alpha = 0.65f)
                    )
                }

                // Manually expandable secondary header drawer
                AnimatedVisibility(
                    visible = headerExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LinearProgressIndicator(
                                progress = { animatedPathProgress },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = TenunGold,
                                trackColor = DustyRose
                            )
                            Text(
                                text = "$completedCount/${allLevels.size} level • $validatedCount aktif",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LumiMascot(
                                size = 50.dp,
                                mood = if (completedCount == 0) LumiMood.WELCOMING else LumiMood.ENCOURAGING,
                                animateFloat = true,
                                contentDescription = "LUMI mendampingi jalur belajarmu"
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (completedCount == 0) {
                                        "Sugeng rauh! Yuk mulai dari Level 1."
                                    } else {
                                        "Kerja bagus! $completedCount level sudah kamu kuasai."
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = DarkBurgundy
                                )
                                Text(
                                    text = "${activePathway.category.labelId} • Ketuk lingkaran peta untuk belajar.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Vertically Scrollable Winding Learning Path
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                state = pathListState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
                contentPadding = PaddingValues(top = 10.dp, bottom = 56.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                sections.forEach { section ->
                    item(key = "section_${section.id}") {
                        SectionBannerCard(
                            section = section,
                            completedLevelIds = progress.completedLevelIds
                        )
                    }

                    section.units.forEachIndexed { unitIdx, unit ->
                        item(key = "unit_header_${unit.id}") {
                            UnitHeaderCard(
                                unit = unit,
                                sectionNumber = section.sectionNumber,
                                completedLevelIds = progress.completedLevelIds,
                                onOpenGuidebook = {
                                    sfx?.playButtonTap()
                                    onOpenGuidebook(unit.id)
                                }
                            )
                        }

                        item(key = "unit_path_${unit.id}") {
                            WindingUnitPathCanvas(
                                unit = unit,
                                unitIndex = unitIdx,
                                allLevels = allLevels,
                                progress = progress,
                                currentActiveLevelId = currentActiveLevelId,
                                showLumiMascot = unitIdx % 2 == 0,
                                onNodeTap = { level ->
                                    val unlocked = isLevelUnlocked(level, allLevels, progress)
                                    if (unlocked && level.isContentValidated) {
                                        sfx?.playNodeOpen()
                                    } else {
                                        sfx?.playSheetToggle()
                                    }
                                    selectedNode = unit to level
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showStreakModal) {
        StreakDetailModal(
            streakInfo = streak,
            recentHistory = recentHistory,
            onDismiss = { showStreakModal = false }
        )
    }

    // Node Detail Bottom Sheet
    val tapped = selectedNode
    if (tapped != null) {
        val (unit, level) = tapped
        val isCompleted = level.id in progress.completedLevelIds
        val isUnlocked = isLevelUnlocked(level, allLevels, progress)
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

        ModalBottomSheet(
            onDismissRequest = {
                sfx?.playSheetToggle()
                selectedNode = null
            },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            NodeDetailSheetContent(
                unit = unit,
                level = level,
                isCompleted = isCompleted,
                isUnlocked = isUnlocked,
                onOpenGuidebook = {
                    selectedNode = null
                    onOpenGuidebook(unit.id)
                },
                onStartLesson = {
                    selectedNode = null
                    onStartLevel(level.id)
                }
            )
        }
    }
}

private fun isLevelUnlocked(
    level: CurriculumLevel,
    allLevels: List<CurriculumLevel>,
    progress: PathwayProgressState
): Boolean {
    if (!level.isContentValidated) return false
    if (level.id in progress.completedLevelIds) return true
    if (level.levelNumber <= progress.unlockedLevelNumber) return true
    val idx = allLevels.indexOfFirst { it.id == level.id }
    if (idx == 0) return true
    val prev = allLevels.getOrNull(idx - 1) ?: return false
    return prev.id in progress.completedLevelIds
}

@Composable
private fun SectionBannerCard(
    section: CurriculumSection,
    completedLevelIds: Set<String>
) {
    val totalSectionLevels = section.units.sumOf { it.levels.size }
    val doneSectionLevels = section.units.sumOf { u -> u.levels.count { it.id in completedLevelIds } }

    val gradientColors = when (section.sectionNumber) {
        1 -> listOf(DarkBurgundy, SoftBurgundy)
        2 -> listOf(SageGreenDark, SageGreen)
        else -> listOf(Color(0xFF4A2535), TenunGoldDark)
    }

    val backdropRes = when (section.sectionNumber) {
        2 -> R.drawable.img_lombok_landscape_1796245794083
        else -> R.drawable.img_rinjani_sasak_backdrop
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(24.dp))
    ) {
        Image(
            painter = painterResource(id = backdropRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.34f,
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(Brush.horizontalGradient(gradientColors.map { it.copy(alpha = 0.86f) }))
        )
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeaderTag(
                    label = "BAGIAN ${section.sectionNumber} • ${section.name}",
                    backgroundColor = TenunGold,
                    contentColor = DarkBurgundy
                )
                Text(
                    text = "$doneSectionLevels/$totalSectionLevels level",
                    style = MaterialTheme.typography.labelMedium,
                    color = WarmIvory,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = section.cefrInspiredTarget,
                style = MaterialTheme.typography.labelSmall,
                color = TenunGoldSoft
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = section.description,
                style = MaterialTheme.typography.bodySmall,
                color = WarmIvory.copy(alpha = 0.94f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(8.dp))
            TenunMotifStrip(color = TenunGold.copy(alpha = 0.45f), height = 8.dp)
        }
    }
}

@Composable
private fun UnitHeaderCard(
    unit: CurriculumUnit,
    sectionNumber: Int,
    completedLevelIds: Set<String>,
    onOpenGuidebook: () -> Unit
) {
    val doneCount = unit.levels.count { it.id in completedLevelIds }
    val (bgColor, borderColor, accentStrip) = when {
        !unit.isContentValidated -> Triple(
            MaterialTheme.colorScheme.surfaceContainer,
            DustyRose,
            DustyRoseDark
        )
        sectionNumber == 2 -> Triple(
            SageGreenSoft.copy(alpha = 0.35f),
            SageGreen.copy(alpha = 0.65f),
            SageGreenDark
        )
        sectionNumber == 3 -> Triple(
            DustyRose.copy(alpha = 0.32f),
            SoftBurgundy.copy(alpha = 0.55f),
            DarkBurgundy
        )
        else -> Triple(
            MaterialTheme.colorScheme.surfaceContainerLowest,
            TenunGold.copy(alpha = 0.65f),
            TenunGold
        )
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(topStart = 12.dp, topEnd = 22.dp, bottomStart = 22.dp, bottomEnd = 12.dp),
        color = bgColor,
        border = BorderStroke(width = 1.5.dp, color = borderColor),
        shadowElevation = if (unit.isContentValidated) 2.dp else 0.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Layered vertical Sasak accent bar
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(88.dp)
                    .background(accentStrip)
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "UNIT ${unit.unitNumber}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = SoftBurgundy
                    )
                    if (!unit.isContentValidated) {
                        SectionHeaderTag(
                            label = "Menunggu Validasi Kamus",
                            backgroundColor = DustyRose,
                            contentColor = SoftBurgundy
                        )
                    } else if (doneCount == unit.levels.size) {
                        SectionHeaderTag(
                            label = "Unit Selesai",
                            backgroundColor = CorrectGreenContainer,
                            contentColor = CorrectGreen
                        )
                    } else if (unit.isContentLimited) {
                        SectionHeaderTag(
                            label = "Konten Terbatas",
                            backgroundColor = TenunGoldSoft,
                            contentColor = TenunGoldDark
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = unit.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = unit.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (unit.isContentLimited && unit.contentCoverageNote.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = unit.contentCoverageNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = SoftBurgundy,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.width(10.dp))

            // Compact Guidebook button
            Surface(
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenGuidebook)
                    .testTag("guidebook_button_${unit.id}"),
                shape = RoundedCornerShape(14.dp),
                color = TenunGoldSoft,
                border = BorderStroke(1.dp, TenunGoldDark.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MenuBook,
                        contentDescription = "Buka Buku Panduan Unit ${unit.unitNumber}",
                        tint = DarkBurgundy,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Panduan",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = DarkBurgundy
                    )
                }
            }
            }
        }
    }
}

/**
 * Curving Duolingo-inspired winding node map for a unit's 4 levels,
 * drawn with smooth cubic Bezier curves and occasional LUMI mascot vignettes.
 */
@Composable
private fun WindingUnitPathCanvas(
    unit: CurriculumUnit,
    unitIndex: Int,
    allLevels: List<CurriculumLevel>,
    progress: PathwayProgressState,
    currentActiveLevelId: String?,
    showLumiMascot: Boolean,
    onNodeTap: (CurriculumLevel) -> Unit
) {
    // Winding horizontal normalized x positions (0f..1f) alternating left/right by unit
    val xFractions = remember(unitIndex) {
        if (unitIndex % 2 == 0) {
            listOf(0.50f, 0.72f, 0.34f, 0.54f)
        } else {
            listOf(0.50f, 0.28f, 0.68f, 0.46f)
        }
    }
    val rowHeight = 114.dp
    val totalHeight = rowHeight * unit.levels.size + 16.dp

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(totalHeight)
            .padding(horizontal = 16.dp)
    ) {
        val canvasWidth = maxWidth
        val pathStrokeColor = if (unit.isContentValidated) TenunGold.copy(alpha = 0.65f) else DustyRoseDark

        // Draw curved winding track connecting each node center
        Canvas(modifier = Modifier.fillMaxSize()) {
            val rowPx = rowHeight.toPx()
            val points = unit.levels.indices.map { i ->
                val x = size.width * xFractions[i % xFractions.size]
                val y = rowPx * i + rowPx * 0.48f
                Offset(x, y)
            }
            for (i in 0 until points.lastIndex) {
                val p1 = points[i]
                val p2 = points[i + 1]
                val midY = (p1.y + p2.y) / 2f
                val curve = Path().apply {
                    moveTo(p1.x, p1.y)
                    cubicTo(p1.x, midY, p2.x, midY, p2.x, p2.y)
                }
                drawPath(
                    path = curve,
                    color = pathStrokeColor,
                    style = Stroke(
                        width = 14f,
                        cap = StrokeCap.Round,
                        pathEffect = if (unit.isContentValidated) null else PathEffect.dashPathEffect(floatArrayOf(18f, 16f))
                    )
                )
            }
        }

        // Contextual LUMI companion pose tucked along the open curve space
        if (showLumiMascot && unit.isContentValidated) {
            val lumiOnLeft = unitIndex % 2 == 0
            val unitCompleted = unit.levels.isNotEmpty() && unit.levels.all { it.id in progress.completedLevelIds }
            val contextualMood = when {
                unitCompleted -> LumiMood.CELEBRATING
                unit.unitNumber == 1 -> LumiMood.WELCOMING
                unit.unitNumber % 3 == 0 -> LumiMood.STUDYING
                else -> LumiMood.ENCOURAGING
            }
            val caption = when {
                unitCompleted -> "Tuntas!"
                unit.unitNumber == 1 -> "Sugeng rauh!"
                unit.unitNumber % 3 == 0 -> "Yuk simak!"
                else -> "Solah!"
            }
            Column(
                modifier = Modifier
                    .align(if (lumiOnLeft) Alignment.CenterStart else Alignment.CenterEnd)
                    .padding(horizontal = 4.dp)
                    .offset(y = (-12).dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LumiMascot(
                    size = 82.dp,
                    mood = contextualMood,
                    animateFloat = true,
                    contentDescription = "LUMI menyemangati belajarmu"
                )
                Spacer(Modifier.height(2.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (unitCompleted) CorrectGreenContainer else TenunGoldSoft,
                    border = BorderStroke(1.dp, if (unitCompleted) CorrectGreen else TenunGold.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = caption,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (unitCompleted) CorrectGreen else DarkBurgundy,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        // Place circular lesson nodes along the S-curve
        unit.levels.forEachIndexed { idx, level ->
            val xFrac = xFractions[idx % xFractions.size]
            val nodeWidth = 112.dp
            val xOffset = (canvasWidth * xFrac) - (nodeWidth / 2)
            val yOffset = rowHeight * idx + 4.dp

            val isCompleted = level.id in progress.completedLevelIds
            val isUnlocked = isLevelUnlocked(level, allLevels, progress)
            val isCurrent = level.id == currentActiveLevelId

            Box(
                modifier = Modifier
                    .offset(x = xOffset.coerceIn(0.dp, (canvasWidth - nodeWidth).coerceAtLeast(0.dp)), y = yOffset)
                    .width(nodeWidth),
                contentAlignment = Alignment.TopCenter
            ) {
                LessonNodeButton(
                    level = level,
                    isCompleted = isCompleted,
                    isUnlocked = isUnlocked,
                    isCurrent = isCurrent,
                    onClick = { onNodeTap(level) }
                )
            }
        }
    }
}

@Composable
private fun LessonNodeButton(
    level: CurriculumLevel,
    isCompleted: Boolean,
    isUnlocked: Boolean,
    isCurrent: Boolean,
    onClick: () -> Unit
) {
    val pulseTransition = rememberInfiniteTransition(label = "current_node_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val (faceColor, lipColor, iconTint) = when {
        !level.isContentValidated -> Triple(LockedNodeFill, LockedNodeBorder, DarkText.copy(alpha = 0.45f))
        isCompleted -> Triple(TenunGold, TenunGoldDark, DarkBurgundy)
        isCurrent -> Triple(DarkBurgundy, Color(0xFF26000D), WarmIvory)
        isUnlocked -> Triple(SoftBurgundy, DarkBurgundy, WarmIvory)
        else -> Triple(LockedNodeFill, LockedNodeBorder, DarkText.copy(alpha = 0.45f))
    }

    val nodeIcon: ImageVector = when {
        !level.isContentValidated -> Icons.Rounded.HourglassTop
        !isUnlocked && !isCompleted -> Icons.Rounded.Lock
        else -> when (level.nodeType) {
            NodeType.STAR_LESSON -> Icons.Rounded.Star
            NodeType.DUMBBELL_REVIEW -> Icons.Rounded.FitnessCenter
            NodeType.BOOK_MATERIAL -> Icons.Rounded.MenuBook
            NodeType.HEADPHONES_LISTENING -> Icons.Rounded.Headphones
            NodeType.TROPHY_ASSESSMENT -> Icons.Rounded.EmojiEvents
        }
    }

    val nodeInteractionSource = remember { MutableInteractionSource() }
    val isNodePressed by nodeInteractionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isNodePressed) 0.91f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "node_press_scale"
    )

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (isCurrent) {
            Surface(
                shape = RoundedCornerShape(50),
                color = DarkBurgundy,
                border = BorderStroke(1.5.dp, TenunGold),
                shadowElevation = 3.dp
            ) {
                Text(
                    text = "MULAI",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = TenunGold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                )
            }
            Spacer(Modifier.height(4.dp))
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(76.dp)
                .scale(pressScale)
                .testTag("lesson_node_${level.id}")
                .clickable(
                    interactionSource = nodeInteractionSource,
                    indication = null,
                    onClick = onClick
                )
        ) {
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .size(74.dp)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .background(TenunGold.copy(alpha = 0.32f))
                )
            }
            // 3D bottom lip
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .offset(y = 5.dp)
                    .clip(CircleShape)
                    .background(lipColor)
            )
            // Circular node face
            Surface(
                modifier = Modifier.size(64.dp),
                shape = CircleShape,
                color = faceColor,
                border = BorderStroke(
                    width = if (isCurrent) 3.dp else 2.dp,
                    color = if (isCurrent) TenunGold else Color.White.copy(alpha = 0.65f)
                )
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = nodeIcon,
                        contentDescription = "Level ${level.levelNumber}: ${level.title}",
                        tint = iconTint,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            // Completed check badge
            if (isCompleted) {
                Surface(
                    shape = CircleShape,
                    color = CorrectGreen,
                    border = BorderStroke(2.dp, Color.White),
                    modifier = Modifier
                        .size(22.dp)
                        .align(Alignment.TopEnd)
                        .offset(x = (-2).dp, y = 2.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selesai",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        Text(
            text = "Lv.${level.levelNumber}",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = if (isUnlocked || isCompleted) DarkBurgundy else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

@Composable
private fun NodeDetailSheetContent(
    unit: CurriculumUnit,
    level: CurriculumLevel,
    isCompleted: Boolean,
    isUnlocked: Boolean,
    onOpenGuidebook: () -> Unit,
    onStartLesson: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp)
            .testTag("node_detail_sheet")
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeaderTag(
                label = "LEVEL ${level.levelNumber} • ${level.nodeType.label.uppercase()}",
                backgroundColor = TenunGoldSoft,
                contentColor = DarkBurgundy
            )
            when {
                !level.isContentValidated -> SectionHeaderTag(
                    label = "Validasi Kamus",
                    backgroundColor = DustyRose,
                    contentColor = SoftBurgundy
                )
                isCompleted -> SectionHeaderTag(
                    label = "Selesai",
                    backgroundColor = CorrectGreenContainer,
                    contentColor = CorrectGreen
                )
                isUnlocked -> SectionHeaderTag(
                    label = "Terbuka",
                    backgroundColor = DarkBurgundy,
                    contentColor = WarmIvory
                )
                else -> SectionHeaderTag(
                    label = "Terkunci",
                    backgroundColor = DustyRose,
                    contentColor = SoftBurgundy
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Text(
            text = level.title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = level.objective,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(14.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = SoftBurgundy,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "${level.durationMinutes} menit • ${level.exercises.size} latihan",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = "Unit ${unit.unitNumber}: ${unit.title}",
                style = MaterialTheme.typography.labelMedium,
                color = SoftBurgundy,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.height(20.dp))

        if (!level.isContentValidated) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = DustyRose.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Level ini sudah masuk kerangka kurikulum resmi SALINGO, namun baru akan diaktifkan setelah kosakata dari kamus rujukan terverifikasi penuh.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DarkBurgundy,
                    modifier = Modifier.padding(14.dp)
                )
            }
            Spacer(Modifier.height(14.dp))
            SalingoPrimaryButton(
                text = "Buka Buku Panduan Unit",
                onClick = onOpenGuidebook,
                containerColor = SoftBurgundy,
                shadowColor = DarkBurgundy,
                modifier = Modifier.fillMaxWidth()
            )
        } else if (!isUnlocked) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = DustyRose.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Selesaikan level sebelumnya terlebih dahulu untuk membuka level ini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DarkBurgundy,
                    modifier = Modifier.padding(14.dp)
                )
            }
            Spacer(Modifier.height(14.dp))
            SalingoPrimaryButton(
                text = "Terkunci",
                onClick = {},
                enabled = false,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            SalingoPrimaryButton(
                text = if (isCompleted) "Ulangi Pelajaran" else "Mulai Belajar",
                onClick = onStartLesson,
                testTag = "start_lesson_button",
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.height(24.dp))
    }
}

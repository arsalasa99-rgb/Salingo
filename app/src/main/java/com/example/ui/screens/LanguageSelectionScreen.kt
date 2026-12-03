package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.audio_metadata.AudioAsset
import com.example.audio.audio_player.LocalLearningAudio
import com.example.audio.audio_player.LocalSalingoSfx
import com.example.data.linguistic.SasakLinguisticCatalog
import com.example.data.model.LearningPathway
import com.example.data.model.PathwayAvailability
import com.example.data.model.PathwayCategory
import com.example.data.model.PathwayProgressState
import com.example.ui.components.LumiMascot
import com.example.ui.components.LumiMood
import com.example.ui.components.SalingoPrimaryButton
import com.example.ui.components.SasakAudioPlayButton
import com.example.ui.components.SectionHeaderTag
import com.example.ui.components.TenunMotifStrip
import com.example.ui.theme.DarkBurgundy
import com.example.ui.theme.DustyRose
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SageGreenDark
import com.example.ui.theme.SageGreenSoft
import com.example.ui.theme.SoftBurgundy
import com.example.ui.theme.TenunGold
import com.example.ui.theme.TenunGoldDark
import com.example.ui.theme.TenunGoldSoft
import com.example.ui.theme.WarmIvory

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageSelectionScreen(
    currentActivePathwayId: String,
    allProgress: Map<String, PathwayProgressState>,
    canNavigateBack: Boolean,
    corpusCountsByPathway: Map<String, Int> = emptyMap(),
    unmappedEntriesCount: Int = 0,
    resolvePathwayAudio: (String) -> AudioAsset? = { null },
    onNavigateBack: () -> Unit,
    onConfirmPathway: (String) -> Unit
) {
    val sfx = LocalSalingoSfx.current
    val learningAudio = LocalLearningAudio.current

    DisposableEffect(Unit) {
        onDispose { learningAudio?.stop() }
    }

    var pendingPathwayId by rememberSaveable(currentActivePathwayId) {
        mutableStateOf(
            if (currentActivePathwayId == SasakLinguisticCatalog.PATHWAY_LAINNYA) {
                SasakLinguisticCatalog.PATHWAY_NGENO_NGENE
            } else {
                currentActivePathwayId
            }
        )
    }
    var headerInfoExpanded by rememberSaveable { mutableStateOf(false) }
    var detailPathway by remember { mutableStateOf<LearningPathway?>(null) }

    val listState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    val pathways = SasakLinguisticCatalog.learningPathways

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("language_selection_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.Center)
        ) {
            // Compact collapsible header
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (canNavigateBack) {
                            IconButton(
                                onClick = onNavigateBack,
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("language_selection_back")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Kembali",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                        }

                        LumiMascot(
                            size = 46.dp,
                            mood = LumiMood.WELCOMING,
                            animateFloat = true,
                            contentDescription = "LUMI memandu pemilihan bahasa Sasak"
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.language_selection_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = DarkBurgundy,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Pilih dialek atau ragam santun Sasak",
                                style = MaterialTheme.typography.labelSmall,
                                color = SoftBurgundy,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = {
                                sfx?.playSheetToggle()
                                headerInfoExpanded = !headerInfoExpanded
                            },
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("language_header_toggle")
                        ) {
                            Icon(
                                imageVector = if (headerInfoExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (headerInfoExpanded) "Sembunyikan catatan" else "Tampilkan catatan linguistik",
                                tint = SoftBurgundy
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = headerInfoExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = TenunGoldSoft.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, TenunGold.copy(alpha = 0.5f))
                            ) {
                                val unmappedSuffix = if (unmappedEntriesCount > 0) {
                                    " ($unmappedEntriesCount entri kamus umum tetap terpisah sebagai Belum Terpetakan)."
                                } else {
                                    ""
                                }
                                Text(
                                    text = "Setiap jalur dialek terisolasi murni tanpa mencampur Basa Alus. Progres tiap jalur tersimpan terpisah sehingga kamu bebas berganti kapan saja.$unmappedSuffix",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DarkBurgundy,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Atmospheric Sasak cultural hero strip
                item(key = "sasak_cultural_banner") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                            .clip(RoundedCornerShape(20.dp))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_rinjani_sasak_backdrop),
                            contentDescription = "Panorama Gunung Rinjani dan Bale Lumbung Lombok",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            DarkBurgundy.copy(alpha = 0.88f),
                                            SoftBurgundy.copy(alpha = 0.65f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            SectionHeaderTag(
                                label = "6 JALUR DIALEK & RAGAM SASAK",
                                backgroundColor = TenunGold,
                                contentColor = DarkBurgundy
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Ketuk kartu untuk memilih, atau \"Lihat Detail\" untuk info lengkap.",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmIvory,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2
                            )
                        }
                    }
                }

                itemsIndexed(pathways, key = { _, item -> item.id }) { index, pathway ->
                    val isSelected = pendingPathwayId == pathway.id
                    val progress = allProgress[pathway.id]
                    val dbCount = corpusCountsByPathway[pathway.id] ?: 0
                    CompactVisualPathwayCard(
                        index = index + 1,
                        pathway = pathway,
                        isSelected = isSelected,
                        completedLevelsCount = progress?.completedLevelIds?.size ?: 0,
                        corpusEntryCount = dbCount,
                        onSelect = {
                            if (pathway.isSelectable) {
                                sfx?.playOptionSelect()
                                pendingPathwayId = pathway.id
                            }
                        },
                        onViewDetail = {
                            sfx?.playSheetToggle()
                            detailPathway = pathway
                        }
                    )
                }
            }

            // Fixed bottom confirm bar
            Surface(
                tonalElevation = 4.dp,
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    val chosen = SasakLinguisticCatalog.pathwayById(pendingPathwayId)
                    SalingoPrimaryButton(
                        text = "Lanjutkan: ${chosen.name}",
                        onClick = { onConfirmPathway(pendingPathwayId) },
                        testTag = "confirm_pathway_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    // "Lihat Detail" Modal Bottom Sheet
    val inspected = detailPathway
    if (inspected != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                learningAudio?.stop()
                detailPathway = null
            },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            PathwayDetailModalContent(
                pathway = inspected,
                corpusEntryCount = corpusCountsByPathway[inspected.id] ?: 0,
                completedLevelsCount = allProgress[inspected.id]?.completedLevelIds?.size ?: 0,
                previewAudio = resolvePathwayAudio(inspected.id),
                isSelected = pendingPathwayId == inspected.id,
                onSelectAndClose = {
                    if (inspected.isSelectable) {
                        sfx?.playOptionSelect()
                        pendingPathwayId = inspected.id
                    }
                    learningAudio?.stop()
                    detailPathway = null
                },
                onClose = {
                    learningAudio?.stop()
                    detailPathway = null
                }
            )
        }
    }
}

@Composable
private fun CompactVisualPathwayCard(
    index: Int,
    pathway: LearningPathway,
    isSelected: Boolean,
    completedLevelsCount: Int,
    corpusEntryCount: Int,
    onSelect: () -> Unit,
    onViewDetail: () -> Unit
) {
    val borderColor by animateColorAsState(
        targetValue = when {
            isSelected -> DarkBurgundy
            !pathway.isSelectable -> DustyRose
            else -> MaterialTheme.colorScheme.outlineVariant
        },
        label = "pathway_border"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isSelected) 2.5.dp else 1.2.dp,
        label = "pathway_border_w"
    )
    val cardScale by animateFloatAsState(
        targetValue = if (isSelected) 1.015f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "pathway_card_scale"
    )

    val identity = pathwayVisualIdentity(pathway)
    val shortSummary = shortPathwaySummary(pathway)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .scale(cardScale)
    ) {
        // Subtle 3D bottom lip for selected card
        if (isSelected) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .padding(top = 4.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(DarkBurgundy.copy(alpha = 0.22f))
            )
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pathway_card_${pathway.id}")
                .clip(RoundedCornerShape(22.dp))
                .clickable(enabled = pathway.isSelectable, onClick = onSelect),
            shape = RoundedCornerShape(22.dp),
            color = when {
                isSelected -> TenunGoldSoft.copy(alpha = 0.55f)
                !pathway.isSelectable -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.65f)
                else -> MaterialTheme.colorScheme.surfaceContainerLowest
            },
            border = BorderStroke(borderWidth, borderColor),
            shadowElevation = if (isSelected) 4.dp else 1.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Layered Cultural Visual Medallion
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.linearGradient(identity.gradientColors)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = identity.icon,
                        contentDescription = pathway.name,
                        tint = identity.iconTint,
                        modifier = Modifier.size(30.dp)
                    )
                    Surface(
                        shape = CircleShape,
                        color = WarmIvory.copy(alpha = 0.92f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp)
                            .size(18.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "$index",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = DarkBurgundy
                            )
                        }
                    }
                }

                Spacer(Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = pathway.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (pathway.isSelectable) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Terpilih",
                                tint = DarkBurgundy,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = shortSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val (catBg, catFg) = when (pathway.category) {
                                PathwayCategory.SPEECH_REGISTER -> DarkBurgundy to WarmIvory
                                PathwayCategory.UNMAPPED_PLACEHOLDER -> DustyRose to SoftBurgundy
                                PathwayCategory.GEOGRAPHICAL_DIALECT -> SageGreenSoft to SageGreenDark
                            }
                            SectionHeaderTag(
                                label = if (pathway.category == PathwayCategory.SPEECH_REGISTER) "Register Alus" else pathway.availability.label,
                                backgroundColor = catBg,
                                contentColor = catFg
                            )
                            if (corpusEntryCount > 0 && pathway.isSelectable) {
                                SectionHeaderTag(
                                    label = "$corpusEntryCount entri",
                                    backgroundColor = TenunGoldSoft,
                                    contentColor = TenunGoldDark
                                )
                            } else if (completedLevelsCount > 0) {
                                SectionHeaderTag(
                                    label = "$completedLevelsCount/48 lv",
                                    backgroundColor = SageGreenSoft,
                                    contentColor = SageGreenDark
                                )
                            }
                        }

                        // "Lihat Detail" interactive pill
                        Surface(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 36.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onViewDetail)
                                .testTag("pathway_detail_${pathway.id}"),
                            shape = RoundedCornerShape(50),
                            color = WarmIvory,
                            border = BorderStroke(1.dp, SoftBurgundy.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = "Lihat detail ${pathway.name}",
                                    tint = SoftBurgundy,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Lihat Detail",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = SoftBurgundy
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PathwayDetailModalContent(
    pathway: LearningPathway,
    corpusEntryCount: Int,
    completedLevelsCount: Int,
    previewAudio: AudioAsset?,
    isSelected: Boolean,
    onSelectAndClose: () -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 8.dp)
            .testTag("pathway_detail_sheet")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LumiMascot(
                size = 76.dp,
                mood = if (pathway.isSelectable) LumiMood.STUDYING else LumiMood.THINKING,
                contentDescription = "LUMI menjelaskan detail jalur ${pathway.name}"
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SectionHeaderTag(
                        label = pathway.category.labelId,
                        backgroundColor = DarkBurgundy,
                        contentColor = WarmIvory
                    )
                    SectionHeaderTag(
                        label = pathway.availability.label,
                        backgroundColor = TenunGoldSoft,
                        contentColor = TenunGoldDark
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = pathway.name,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = DarkBurgundy
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        TenunMotifStrip(color = TenunGold.copy(alpha = 0.45f), height = 8.dp)
        Spacer(Modifier.height(12.dp))

        Text(
            text = pathway.description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(Modifier.height(12.dp))
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, DustyRose),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Wilayah & Cakupan",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = SoftBurgundy
                )
                Text(
                    text = pathway.regionNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (corpusEntryCount > 0 && pathway.isSelectable) {
                    Text(
                        text = if (pathway.id == SasakLinguisticCatalog.PATHWAY_BASA_ALUS) {
                            "Korpus aktif: $corpusEntryCount entri murni Basa Sasak Alus (0% campuran ragam biasa/kasar)"
                        } else {
                            "Korpus aktif: $corpusEntryCount entri murni dialek (0% campuran Basa Alus/kasar)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = SageGreenDark
                    )
                }
                if (completedLevelsCount > 0) {
                    Text(
                        text = "Progres tersimpan: $completedLevelsCount/48 level selesai",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = DarkBurgundy
                    )
                }
            }
        }

        if (!pathway.samplePhraseSasak.isNullOrBlank()) {
            Spacer(Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = TenunGoldSoft.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, TenunGold),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Contoh Ungkapan",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = TenunGoldDark
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "\"${pathway.samplePhraseSasak}\"",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = DarkBurgundy
                        )
                        Text(
                            text = pathway.samplePhraseIndo.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            fontStyle = FontStyle.Italic,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (previewAudio != null) {
                        Spacer(Modifier.width(8.dp))
                        SasakAudioPlayButton(
                            asset = previewAudio,
                            compact = true,
                            testTag = "pathway_audio_${pathway.id}"
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        if (pathway.isSelectable) {
            SalingoPrimaryButton(
                text = if (isSelected) "Sudah Terpilih • Tutup" else "Pilih ${pathway.name}",
                onClick = onSelectAndClose,
                modifier = Modifier.fillMaxWidth(),
                testTag = "pathway_detail_select_button"
            )
        } else {
            SalingoPrimaryButton(
                text = "Tutup",
                onClick = onClose,
                containerColor = SoftBurgundy,
                shadowColor = DarkBurgundy,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(Modifier.height(20.dp))
    }
}

private fun shortPathwaySummary(pathway: LearningPathway): String {
    return when (pathway.id) {
        SasakLinguisticCatalog.PATHWAY_NGENO_NGENE -> "Lombok Timur, Selong & sekitarnya • Dialek utama"
        SasakLinguisticCatalog.PATHWAY_MENO_MENE -> "Lombok Tengah & Praya • Tutur sehari-hari"
        SasakLinguisticCatalog.PATHWAY_NGETO_NGETE -> "Suralaga, Sembalun & Timur Laut Lombok"
        SasakLinguisticCatalog.PATHWAY_KUTO_KUTE -> "Lombok Utara, Bayan & Tanjung"
        SasakLinguisticCatalog.PATHWAY_MERIAQ_MERIKU -> "Lombok Selatan, Pujut & Desa Sade"
        SasakLinguisticCatalog.PATHWAY_BASA_ALUS -> "Tingkatan tutur santun lintas dialek Lombok"
        else -> pathway.subtitle
    }
}

private data class PathwayVisualStyle(
    val icon: ImageVector,
    val gradientColors: List<Color>,
    val iconTint: Color
)

private fun pathwayVisualIdentity(pathway: LearningPathway): PathwayVisualStyle {
    return when (pathway.id) {
        SasakLinguisticCatalog.PATHWAY_NGENO_NGENE -> PathwayVisualStyle(
            Icons.Rounded.Explore,
            listOf(DarkBurgundy, SoftBurgundy),
            TenunGold
        )
        SasakLinguisticCatalog.PATHWAY_MENO_MENE -> PathwayVisualStyle(
            Icons.Rounded.Landscape,
            listOf(SageGreenDark, SageGreen),
            WarmIvory
        )
        SasakLinguisticCatalog.PATHWAY_NGETO_NGETE -> PathwayVisualStyle(
            Icons.Rounded.Terrain,
            listOf(SoftBurgundy, Color(0xFF9C4D65)),
            TenunGoldSoft
        )
        SasakLinguisticCatalog.PATHWAY_KUTO_KUTE -> PathwayVisualStyle(
            Icons.Rounded.Public,
            listOf(Color(0xFF335240), SageGreen),
            TenunGoldSoft
        )
        SasakLinguisticCatalog.PATHWAY_MERIAQ_MERIKU -> PathwayVisualStyle(
            Icons.Rounded.Map,
            listOf(TenunGoldDark, TenunGold),
            DarkBurgundy
        )
        SasakLinguisticCatalog.PATHWAY_LAINNYA -> PathwayVisualStyle(
            Icons.Rounded.HourglassTop,
            listOf(DustyRose, Color(0xFFDCC3C0)),
            SoftBurgundy
        )
        SasakLinguisticCatalog.PATHWAY_BASA_ALUS -> PathwayVisualStyle(
            Icons.Rounded.AutoAwesome,
            listOf(DarkBurgundy, TenunGoldDark),
            WarmIvory
        )
        else -> PathwayVisualStyle(
            Icons.Rounded.Gavel,
            listOf(SoftBurgundy, DarkBurgundy),
            WarmIvory
        )
    }
}

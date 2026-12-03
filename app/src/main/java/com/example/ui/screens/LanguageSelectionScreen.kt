package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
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
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "lang_selection_header") {
                    Column {
                        if (canNavigateBack) {
                            IconButton(
                                onClick = onNavigateBack,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("language_selection_back")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Kembali",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                        }

                        // Friendly LUMI guide next to the language-selection heading
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LumiMascot(
                                size = 96.dp,
                                mood = LumiMood.WELCOMING,
                                animateFloat = true,
                                contentDescription = "LUMI memandu pemilihan bahasa Sasak"
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.language_selection_title),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = DarkBurgundy,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.language_selection_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        TenunMotifStrip(color = TenunGold.copy(alpha = 0.45f), height = 10.dp)
                    }
                }

                itemsIndexed(pathways, key = { _, item -> item.id }) { index, pathway ->
                    val isSelected = pendingPathwayId == pathway.id
                    val progress = allProgress[pathway.id]
                    val previewAudio = resolvePathwayAudio(pathway.id)
                    val dbCount = corpusCountsByPathway[pathway.id] ?: 0
                    PathwayOptionCard(
                        index = index + 1,
                        pathway = pathway,
                        isSelected = isSelected,
                        completedLevelsCount = progress?.completedLevelIds?.size ?: 0,
                        corpusEntryCount = dbCount,
                        previewAudio = previewAudio,
                        onSelect = {
                            if (pathway.isSelectable) {
                                sfx?.playOptionSelect()
                                pendingPathwayId = pathway.id
                            }
                        }
                    )
                }

                item(key = "linguistic_classification_note") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, TenunGold.copy(alpha = 0.4f))
                    ) {
                        val unmappedSuffix = if (unmappedEntriesCount > 0) {
                            " Sebanyak $unmappedEntriesCount entri kamus umum yang belum memiliki penanda dialek tetap dijaga sebagai 'Belum Terpetakan' di halaman Kamus dan tidak dipaksakan masuk ke dialek tertentu."
                        } else {
                            ""
                        }
                        Text(
                            text = "Catatan Linguistik: Basa Sasak Alus adalah tingkatan tutur kesantunan (speech register) lintas wilayah, bukan dialek geografis. Progres tiap jalur disimpan terpisah sehingga kamu bebas berganti jalur kapan saja.$unmappedSuffix",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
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
                        .padding(horizontal = 20.dp, vertical = 14.dp)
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
}

@Composable
private fun PathwayOptionCard(
    index: Int,
    pathway: LearningPathway,
    isSelected: Boolean,
    completedLevelsCount: Int,
    corpusEntryCount: Int,
    previewAudio: AudioAsset?,
    onSelect: () -> Unit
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
        targetValue = if (isSelected) 2.5.dp else 1.dp,
        label = "pathway_border_w"
    )
    val cardScale by animateFloatAsState(
        targetValue = if (isSelected) 1.01f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "pathway_card_scale"
    )

    val (icon, emblemBg, emblemTint) = pathwayVisualIdentity(pathway)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .scale(cardScale)
            .testTag("pathway_card_${pathway.id}")
            .clip(RoundedCornerShape(20.dp))
            .clickable(enabled = pathway.isSelectable, onClick = onSelect),
        shape = RoundedCornerShape(20.dp),
        color = when {
            isSelected -> TenunGoldSoft.copy(alpha = 0.45f)
            !pathway.isSelectable -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.65f)
            else -> MaterialTheme.colorScheme.surfaceContainerLowest
        },
        border = BorderStroke(borderWidth, borderColor),
        tonalElevation = if (isSelected) 3.dp else 0.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = emblemBg,
                    modifier = Modifier.size(54.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = pathway.name,
                            tint = emblemTint,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Spacer(Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "$index. ${pathway.name}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (pathway.isSelectable) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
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

                    Spacer(Modifier.height(4.dp))

                    // Category & Availability badges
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
                            label = pathway.category.labelId,
                            backgroundColor = catBg,
                            contentColor = catFg
                        )

                        val (availBg, availFg) = when (pathway.availability) {
                            PathwayAvailability.AVAILABLE -> TenunGoldSoft to TenunGoldDark
                            PathwayAvailability.PARTIAL -> DustyRose to DarkBurgundy
                            PathwayAvailability.IN_MAPPING -> DustyRose to SoftBurgundy
                        }
                        SectionHeaderTag(
                            label = pathway.availability.label,
                            backgroundColor = availBg,
                            contentColor = availFg
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = pathway.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Cakupan: ${pathway.regionNote}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SoftBurgundy
                    )
                    if (corpusEntryCount > 0 && pathway.isSelectable) {
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = if (pathway.id == SasakLinguisticCatalog.PATHWAY_BASA_ALUS) {
                                "Basis data aktif: $corpusEntryCount entri murni ragam Alus"
                            } else {
                                "Basis data aktif: $corpusEntryCount entri belajar terverifikasi"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = SageGreenDark
                        )
                    }

                    if (!pathway.samplePhraseSasak.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "\"${pathway.samplePhraseSasak}\"",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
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

                    if (completedLevelsCount > 0) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Progres tersimpan: $completedLevelsCount/48 level selesai",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = SageGreenDark
                        )
                    }
                }
            }
        }
    }
}

private fun pathwayVisualIdentity(pathway: LearningPathway): Triple<ImageVector, Color, Color> {
    return when (pathway.id) {
        SasakLinguisticCatalog.PATHWAY_NGENO_NGENE -> Triple(Icons.Rounded.Explore, DarkBurgundy, TenunGold)
        SasakLinguisticCatalog.PATHWAY_MENO_MENE -> Triple(Icons.Rounded.Landscape, SageGreen, WarmIvory)
        SasakLinguisticCatalog.PATHWAY_NGETO_NGETE -> Triple(Icons.Rounded.Terrain, SoftBurgundy, TenunGold)
        SasakLinguisticCatalog.PATHWAY_KUTO_KUTE -> Triple(Icons.Rounded.Public, Color(0xFF4B6452), WarmIvory)
        SasakLinguisticCatalog.PATHWAY_MERIAQ_MERIKU -> Triple(Icons.Rounded.Map, TenunGoldDark, WarmIvory)
        SasakLinguisticCatalog.PATHWAY_LAINNYA -> Triple(Icons.Rounded.HourglassTop, DustyRose, SoftBurgundy)
        SasakLinguisticCatalog.PATHWAY_BASA_ALUS -> Triple(Icons.Rounded.AutoAwesome, DarkBurgundy, WarmIvory)
        else -> Triple(Icons.Rounded.Gavel, SoftBurgundy, WarmIvory)
    }
}

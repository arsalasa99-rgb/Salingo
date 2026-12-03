package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.FilterListOff
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.audio_metadata.AudioAsset
import com.example.audio.audio_player.LocalLearningAudio
import com.example.audio.audio_player.LocalSalingoSfx
import com.example.data.linguistic.SasakLinguisticCatalog
import com.example.data.model.BigDictionaryStats
import com.example.data.model.DictionaryEntry
import com.example.data.model.DictionarySearchResult
import com.example.data.model.SearchDirection
import com.example.data.model.SpeechRegister
import com.example.data.model.ValidationStatus
import com.example.ui.DictionaryFilterState
import com.example.ui.components.LumiMascot
import com.example.ui.components.LumiMood
import com.example.ui.components.SasakAudioControlCard
import com.example.ui.components.SasakAudioPlayButton
import com.example.ui.components.SectionHeaderTag
import com.example.ui.components.TenunMotifStrip
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.CorrectGreenContainer
import com.example.ui.theme.DarkBurgundy
import com.example.ui.theme.DustyRose
import com.example.ui.theme.SageGreenDark
import com.example.ui.theme.SageGreenSoft
import com.example.ui.theme.SoftBurgundy
import com.example.ui.theme.TenunGold
import com.example.ui.theme.TenunGoldDark
import com.example.ui.theme.TenunGoldSoft
import com.example.ui.theme.WarmIvory
import java.text.NumberFormat
import java.util.Locale

private val posFilterOptions = listOf(
    "n" to "Nomina (n)",
    "v" to "Verba (v)",
    "a" to "Adjektiva (a)",
    "adv" to "Adverbia (adv)",
    "pron" to "Pronomina (pron)",
    "num" to "Bilangan (num)",
    "p" to "Partikel (p)"
)

private val sourceFilterOptions = listOf(
    "KAMUS_2017_KANTOR_BAHASA_NTB" to "Kamus NTB 2017",
    "KAMUS_2025_SELONG" to "Kec. Selong 2025",
    "KAMUS_SASAK_HALUS_WENDI" to "Sasak Halus (Wendi)"
)

private val validationFilterOptions = listOf(
    "VERIFIED" to "Terverifikasi",
    "CANDIDATE_EXTRACT" to "Kandidat Ekstraksi",
    "REVIEW_REQUIRED" to "Perlu Review"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DictionaryScreen(
    searchResult: DictionarySearchResult,
    stats: BigDictionaryStats,
    filter: DictionaryFilterState,
    isLoading: Boolean,
    resolveAudio: (DictionaryEntry) -> AudioAsset?,
    onQueryChange: (String) -> Unit,
    onDirectionChange: (SearchDirection) -> Unit,
    onPathwayFilterChange: (String?) -> Unit,
    onToggleUnmapped: () -> Unit,
    onRegisterFilterChange: (SpeechRegister?) -> Unit,
    onPosFilterChange: (String?) -> Unit,
    onSourceFilterChange: (String?) -> Unit,
    onValidationFilterChange: (String?) -> Unit,
    onToggleOnlyWithAudio: () -> Unit,
    onLoadMore: () -> Unit,
    onClearFilters: () -> Unit,
    onImportData: (rawText: String, isJson: Boolean) -> Unit
) {
    var selectedEntry by remember { mutableStateOf<DictionaryEntry?>(null) }
    var showImportDialog by remember { mutableStateOf(false) }
    var filtersExpanded by rememberSaveable { mutableStateOf(false) }
    val listState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    val learningAudio = LocalLearningAudio.current
    val sfx = LocalSalingoSfx.current
    val nf = remember { NumberFormat.getIntegerInstance(Locale("in", "ID")) }

    DisposableEffect(Unit) {
        onDispose { learningAudio?.stop() }
    }

    val entries = searchResult.entries
    val totalIndexed = stats.totalIndexedEntries.coerceAtLeast(searchResult.totalMatches)

    val activeFilterCount = listOf(
        filter.selectedPathwayId != null,
        filter.unmappedOnly,
        filter.selectedRegister != null,
        filter.selectedPosCode != null,
        filter.selectedSourceId != null,
        filter.selectedValidationFilter != null,
        filter.onlyWithAudio,
        filter.direction != SearchDirection.ALL
    ).count { it }

    val hasActiveFilters = filter.query.isNotBlank() || activeFilterCount > 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .imePadding()
            .testTag("dictionary_screen")
    ) {
        // Compact Header with Search Bar + Manual Filter Toggle
        Surface(
            color = DarkBurgundy,
            shadowElevation = 3.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.dictionary_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = WarmIvory,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${nf.format(totalIndexed)} entri luring • Big Database Sasak",
                            style = MaterialTheme.typography.labelSmall,
                            color = TenunGold
                        )
                    }

                    // Manual Filter Expand/Collapse Pill
                    Surface(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 38.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                sfx?.playSheetToggle()
                                filtersExpanded = !filtersExpanded
                            }
                            .testTag("dictionary_filter_toggle"),
                        shape = RoundedCornerShape(50),
                        color = if (filtersExpanded || activeFilterCount > 0) TenunGold else SoftBurgundy,
                        border = BorderStroke(1.dp, TenunGold.copy(alpha = 0.65f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FilterList,
                                contentDescription = "Buka atau tutup filter kamus",
                                tint = if (filtersExpanded || activeFilterCount > 0) DarkBurgundy else WarmIvory,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (activeFilterCount > 0) "Filter ($activeFilterCount)" else "Filter",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (filtersExpanded || activeFilterCount > 0) DarkBurgundy else WarmIvory
                            )
                            Icon(
                                imageVector = if (filtersExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = if (filtersExpanded || activeFilterCount > 0) DarkBurgundy else WarmIvory,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Spacer(Modifier.width(4.dp))
                    IconButton(
                        onClick = { showImportDialog = true },
                        modifier = Modifier
                            .size(42.dp)
                            .testTag("dictionary_import_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileUpload,
                            contentDescription = "Impor kosakata CSV atau JSON",
                            tint = TenunGold
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = filter.query,
                    onValueChange = onQueryChange,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.dictionary_search_hint),
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = DarkBurgundy)
                    },
                    trailingIcon = {
                        if (filter.query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Rounded.Clear, contentDescription = "Hapus pencarian", tint = SoftBurgundy)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = WarmIvory,
                        unfocusedContainerColor = WarmIvory,
                        focusedBorderColor = TenunGold,
                        unfocusedBorderColor = WarmIvory.copy(alpha = 0.6f),
                        focusedTextColor = DarkBurgundy,
                        unfocusedTextColor = DarkBurgundy
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dictionary_search_input")
                )
            }
        }

        if (isLoading) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = TenunGold,
                trackColor = DustyRose
            )
        }

        // Unified Scrollable Dictionary Area
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(bottom = 48.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "dictionary_filter_header") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(top = 4.dp, bottom = 4.dp)
                    ) {
                        AnimatedVisibility(
                            visible = filtersExpanded,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(modifier = Modifier.padding(top = 4.dp)) {
                        // Row 1: Search Direction + Speech Register
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SearchDirection.entries.forEach { dir ->
                                FilterChip(
                                    selected = filter.direction == dir,
                                    onClick = {
                                        sfx?.playOptionSelect()
                                        onDirectionChange(dir)
                                    },
                                    label = { Text(dir.label, style = MaterialTheme.typography.labelMedium) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = DarkBurgundy,
                                        selectedLabelColor = WarmIvory
                                    ),
                                    modifier = Modifier.testTag("dict_dir_${dir.name.lowercase()}")
                                )
                            }

                            SpeechRegister.entries.forEach { reg ->
                                val active = filter.selectedRegister == reg
                                FilterChip(
                                    selected = active,
                                    onClick = {
                                        sfx?.playOptionSelect()
                                        onRegisterFilterChange(if (active) null else reg)
                                    },
                                    label = { Text(reg.displayLabel, style = MaterialTheme.typography.labelMedium) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = TenunGold,
                                        selectedLabelColor = DarkBurgundy
                                    ),
                                    modifier = Modifier.testTag("dict_reg_${reg.name.lowercase()}")
                                )
                            }
                        }

                        // Row 2: Dialect Pathways + Unmapped + Audio Availability
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SasakLinguisticCatalog.learningPathways.filter { it.isSelectable }.forEach { pathway ->
                                val active = filter.selectedPathwayId == pathway.id && !filter.unmappedOnly
                                FilterChip(
                                    selected = active,
                                    onClick = {
                                        sfx?.playOptionSelect()
                                        onPathwayFilterChange(if (active) null else pathway.id)
                                    },
                                    label = { Text(pathway.name, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SageGreenDark,
                                        selectedLabelColor = WarmIvory
                                    ),
                                    modifier = Modifier.testTag("dict_pathway_${pathway.id}")
                                )
                            }

                            FilterChip(
                                selected = filter.unmappedOnly,
                                onClick = {
                                    sfx?.playOptionSelect()
                                    onToggleUnmapped()
                                },
                                label = { Text("Belum Terpetakan", style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SoftBurgundy,
                                    selectedLabelColor = WarmIvory
                                ),
                                modifier = Modifier.testTag("dict_filter_unmapped")
                            )

                            FilterChip(
                                selected = filter.onlyWithAudio,
                                onClick = {
                                    sfx?.playOptionSelect()
                                    onToggleOnlyWithAudio()
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text("Ada Audio", style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = DarkBurgundy,
                                    selectedLabelColor = TenunGold
                                ),
                                modifier = Modifier.testTag("dict_filter_audio")
                            )
                        }

                        // Row 3: Source Dictionary + Validation Status + Word Class
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            sourceFilterOptions.forEach { (sid, label) ->
                                val active = filter.selectedSourceId == sid
                                FilterChip(
                                    selected = active,
                                    onClick = {
                                        sfx?.playOptionSelect()
                                        onSourceFilterChange(if (active) null else sid)
                                    },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.testTag("dict_source_$sid")
                                )
                            }

                            validationFilterOptions.forEach { (vf, label) ->
                                val active = filter.selectedValidationFilter == vf
                                FilterChip(
                                    selected = active,
                                    onClick = {
                                        sfx?.playOptionSelect()
                                        onValidationFilterChange(if (active) null else vf)
                                    },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.testTag("dict_val_$vf")
                                )
                            }

                            posFilterOptions.forEach { (code, label) ->
                                val active = filter.selectedPosCode == code
                                FilterChip(
                                    selected = active,
                                    onClick = {
                                        sfx?.playOptionSelect()
                                        onPosFilterChange(if (active) null else code)
                                    },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.testTag("dict_pos_$code")
                                )
                            }
                        }
                            }
                        } // End AnimatedVisibility filtersExpanded

                        // Results count + Clear filters
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Menampilkan ${nf.format(entries.size)} dari ${nf.format(searchResult.totalMatches)} entri",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (hasActiveFilters) {
                                TextButton(
                                    onClick = onClearFilters,
                                    modifier = Modifier.testTag("dictionary_clear_filters")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.FilterListOff,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = SoftBurgundy
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("Reset Filter", color = SoftBurgundy, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                        HorizontalDivider(color = DustyRose)
                    }
                }

                if (entries.isEmpty() && !isLoading) {
                    item(key = "dictionary_empty_state") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 28.dp, vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            LumiMascot(
                                size = 136.dp,
                                mood = LumiMood.THINKING,
                                animateFloat = true,
                                showGroundShadow = true,
                                contentDescription = "LUMI membantu mencari kosakata"
                            )
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "Kosakata tidak ditemukan",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = DarkBurgundy,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Coba kata kunci lain atau ubah filter dialek, sumber kamus, dan tingkatan tutur.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            if (hasActiveFilters) {
                                Spacer(Modifier.height(12.dp))
                                TextButton(onClick = onClearFilters) {
                                    Text("Tampilkan Semua Kosakata", fontWeight = FontWeight.Bold, color = DarkBurgundy)
                                }
                            }
                        }
                    }
                } else {
                    items(entries, key = { it.entryId }) { entry ->
                        val entryAudio = resolveAudio(entry)
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            DictionaryEntryCard(
                                entry = entry,
                                audioAsset = entryAudio,
                                onClick = {
                                    sfx?.playSheetToggle()
                                    selectedEntry = entry
                                }
                            )
                        }
                    }

                    if (searchResult.hasMore) {
                        item(key = "dictionary_load_more") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        sfx?.playButtonTap()
                                        onLoadMore()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.5.dp, DarkBurgundy),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("dictionary_load_more_button")
                                ) {
                                    Text(
                                        text = "Muat Lebih Banyak (${nf.format(searchResult.totalMatches - entries.size)} tersisa)",
                                        fontWeight = FontWeight.Bold,
                                        color = DarkBurgundy
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Full Entry Detail Sheet
    val detail = selectedEntry
    if (detail != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                learningAudio?.stop()
                selectedEntry = null
            },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            DictionaryDetailSheet(
                entry = detail,
                audioAsset = resolveAudio(detail)
            )
        }
    }

    if (showImportDialog) {
        DictionaryImportDialog(
            onDismiss = { showImportDialog = false },
            onImport = { text, isJson ->
                showImportDialog = false
                onImportData(text, isJson)
            }
        )
    }
}

@Composable
private fun DictionaryEntryCard(
    entry: DictionaryEntry,
    audioAsset: AudioAsset?,
    onClick: () -> Unit
) {
    val (regBg, regFg) = when (entry.speechRegister) {
        SpeechRegister.ALUS -> DarkBurgundy to WarmIvory
        SpeechRegister.BIASA -> TenunGoldSoft to TenunGoldDark
        SpeechRegister.KASAR -> DustyRose to SoftBurgundy
        SpeechRegister.UMUM -> SageGreenSoft to SageGreenDark
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 68.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("dict_entry_${entry.entryId}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = entry.normalizedDisplayForm,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = DarkBurgundy
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = entry.wordClass,
                            style = MaterialTheme.typography.labelSmall,
                            fontStyle = FontStyle.Italic,
                            color = SoftBurgundy
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = entry.indonesianMeaning,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.width(8.dp))
                SectionHeaderTag(
                    label = entry.speechRegister.displayLabel,
                    backgroundColor = regBg,
                    contentColor = regFg
                )
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${entry.dialectOrSubdialectLabel} • ${entry.sourcePage}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (audioAsset != null) {
                        SasakAudioPlayButton(
                            asset = audioAsset,
                            compact = true,
                            testTag = "dict_card_audio_${entry.entryId}"
                        )
                    }
                    val verified = entry.validationStatus == ValidationStatus.VERIFIED
                    Icon(
                        imageVector = if (verified) Icons.Rounded.Verified else Icons.Rounded.WarningAmber,
                        contentDescription = entry.validationStatus.displayLabel,
                        tint = if (verified) CorrectGreen else TenunGoldDark,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DictionaryDetailSheet(
    entry: DictionaryEntry,
    audioAsset: AudioAsset?
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 10.dp)
            .testTag("dictionary_detail_sheet")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeaderTag(
                label = "ID: ${entry.entryId}",
                backgroundColor = DustyRose,
                contentColor = DarkBurgundy
            )
            val verified = entry.validationStatus == ValidationStatus.VERIFIED
            SectionHeaderTag(
                label = entry.validationStatus.displayLabel,
                backgroundColor = if (verified) CorrectGreenContainer else TenunGoldSoft,
                contentColor = if (verified) CorrectGreen else TenunGoldDark
            )
        }

        Spacer(Modifier.height(12.dp))
        Text(
            text = entry.normalizedDisplayForm,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            color = DarkBurgundy
        )
        Text(
            text = "Ejaan asli kamus: ${entry.originalVocabulary}  •  ${entry.wordClass}",
            style = MaterialTheme.typography.bodySmall,
            color = SoftBurgundy
        )

        Spacer(Modifier.height(10.dp))
        Text(
            text = entry.indonesianMeaning,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        if (entry.pronunciationNote.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.RecordVoiceOver,
                    contentDescription = null,
                    tint = SoftBurgundy,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Pelafalan / Fonetik: ${entry.pronunciationNote}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SoftBurgundy
                )
            }
        }

        if (entry.exampleSentence.isNotBlank()) {
            Spacer(Modifier.height(14.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, DustyRose),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Contoh Kalimat", style = MaterialTheme.typography.labelSmall, color = SoftBurgundy)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "\"${entry.exampleSentence}\"",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = DarkBurgundy
                    )
                    if (entry.exampleTranslation.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = entry.exampleTranslation,
                            style = MaterialTheme.typography.bodySmall,
                            fontStyle = FontStyle.Italic,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        DetailMetaRow("Dialek / Subdialek", entry.dialectOrSubdialectLabel)
        DetailMetaRow("Wilayah / Lokalitas", entry.regionalLabel)
        DetailMetaRow("Tingkatan Tutur", entry.speechRegister.displayLabel)
        DetailMetaRow("Sumber Kamus", entry.sourceDocument)
        DetailMetaRow("Referensi Halaman", entry.sourcePage)
        DetailMetaRow("Kualitas Ekstraksi", entry.extractionQuality)
        DetailMetaRow(
            "Status Pemetaan",
            if (entry.isUnmapped) "Belum Terpetakan (tidak masuk latihan dialek)" else "Terpetakan (${entry.pathwayIds.size} jalur)"
        )
        DetailMetaRow(
            "Asal Klasifikasi",
            when (entry.classificationOrigin) {
                "SOURCE_ORIGINAL" -> "Klasifikasi Asli Sumber"
                "PROVISIONAL_HEURISTIC" -> "Pemetaan Sementara (Kamus Rujukan)"
                else -> "Belum Terpetakan"
            }
        )

        if (entry.rawEntryText.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Teks Asli Sumber Kamus",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = SoftBurgundy
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = entry.rawEntryText.take(420),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        if (audioAsset != null) {
            SasakAudioControlCard(asset = audioAsset)
        } else {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = DustyRose.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Rekaman pelafalan untuk entri ini belum diunggah. Gunakan panduan pelafalan di atas atau unggah rekaman asli melalui Manajemen Audio.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DarkBurgundy,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun DetailMetaRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.42f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.58f)
        )
    }
}

@Composable
private fun DictionaryImportDialog(
    onDismiss: () -> Unit,
    onImport: (rawText: String, isJson: Boolean) -> Unit
) {
    var isJsonMode by remember { mutableStateOf(false) }
    var rawText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmIvory,
        title = {
            Text(
                text = "Impor Data Kamus (CSV / JSON)",
                style = MaterialTheme.typography.titleLarge,
                color = DarkBurgundy
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Arsitektur Kamus SALINGO mendukung impor langsung entri CSV atau JSON. Entri yang belum lengkap akan otomatis ditandai untuk verifikasi manual.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !isJsonMode,
                        onClick = { isJsonMode = false },
                        label = { Text("Format CSV") }
                    )
                    FilterChip(
                        selected = isJsonMode,
                        onClick = { isJsonMode = true },
                        label = { Text("Format JSON") }
                    )
                }
                OutlinedTextField(
                    value = rawText,
                    onValueChange = { rawText = it },
                    label = { Text(if (isJsonMode) "Tempel array JSON" else "Tempel baris CSV") },
                    placeholder = {
                        Text(
                            if (isJsonMode) {
                                """[{"originalVocabulary":"bale","indonesianMeaning":"rumah"}]"""
                            } else {
                                "ss_101,berugak,Berugak,balai tradisional,Umum,Selong,Umum,n,Silaq lungguh leq berugak,Silakan duduk di berugak,Kamus Selong 2025,Hal. 12"
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    minLines = 4,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onImport(rawText, isJsonMode) },
                enabled = rawText.isNotBlank()
            ) {
                Text("Impor", fontWeight = FontWeight.Bold, color = DarkBurgundy)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = SoftBurgundy)
            }
        }
    )
}

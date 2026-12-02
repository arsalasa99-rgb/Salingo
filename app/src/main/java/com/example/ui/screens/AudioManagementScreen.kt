package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.audio_assets.AudioFileStorageManager
import com.example.audio.audio_assets.PickedAudioInspection
import com.example.audio.audio_metadata.AudioAsset
import com.example.audio.audio_metadata.AudioPlaybackSpeed
import com.example.audio.audio_metadata.AudioValidationStatus
import com.example.audio.audio_metadata.SupportedAudioFormats
import com.example.audio.audio_player.LocalLearningAudio
import com.example.audio.audio_player.LocalSalingoSfx
import com.example.data.linguistic.SasakLinguisticCatalog
import com.example.data.model.CurriculumLevel
import com.example.data.model.DictionaryEntry
import com.example.data.model.SpeechRegister
import com.example.ui.components.LumiMascot
import com.example.ui.components.LumiMood
import com.example.ui.components.SalingoPrimaryButton
import com.example.ui.components.SalingoSecondaryButton
import com.example.ui.components.SectionHeaderTag
import com.example.ui.components.TenunMotifStrip
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.CorrectGreenContainer
import com.example.ui.theme.DarkBurgundy
import com.example.ui.theme.DustyRose
import com.example.ui.theme.IncorrectRed
import com.example.ui.theme.SageGreenDark
import com.example.ui.theme.SageGreenSoft
import com.example.ui.theme.SoftBurgundy
import com.example.ui.theme.TenunGold
import com.example.ui.theme.TenunGoldDark
import com.example.ui.theme.TenunGoldSoft
import com.example.ui.theme.WarmIvory
import kotlinx.coroutines.launch

/**
 * Authorized Administrator Audio Management Screen.
 * Complete workflow: Select File -> Preview Audio -> Enter Metadata -> Test Playback -> Save.
 * Files are permanently copied into persistent app storage and metadata is saved in Room.
 */
@Composable
fun AudioManagementScreen(
    savedAssets: List<AudioAsset>,
    dictionaryEntries: List<DictionaryEntry>,
    validatedLevels: List<CurriculumLevel>,
    isFilePlayable: (AudioAsset) -> Boolean,
    onSaveNewAudio: (
        sourceUri: Uri,
        originalFileName: String,
        mimeType: String,
        title: String,
        vocabularyEntryId: String,
        lessonId: String,
        pathwayId: String,
        dialectLabel: String,
        speechRegister: SpeechRegister,
        speakerName: String,
        description: String,
        sourceInfo: String,
        validationStatus: AudioValidationStatus,
        onComplete: (Result<AudioAsset>) -> Unit
    ) -> Unit,
    onUpdateAudio: (
        existing: AudioAsset,
        replacementUri: Uri?,
        replacementFileName: String?,
        replacementMimeType: String?,
        title: String,
        vocabularyEntryId: String,
        lessonId: String,
        pathwayId: String,
        dialectLabel: String,
        speechRegister: SpeechRegister,
        speakerName: String,
        description: String,
        sourceInfo: String,
        validationStatus: AudioValidationStatus,
        onComplete: (Result<AudioAsset>) -> Unit
    ) -> Unit,
    onDeleteAudio: (AudioAsset) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val storageManager = remember(context) { AudioFileStorageManager(context) }
    val learningAudio = LocalLearningAudio.current
    val sfx = LocalSalingoSfx.current
    val playbackState = learningAudio?.playbackState?.collectAsStateWithLifecycle()?.value
    val listState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }

    // Stop any audio playback cleanly when leaving the management screen
    DisposableEffect(Unit) {
        onDispose {
            learningAudio?.stop()
        }
    }

    BackHandler {
        learningAudio?.stop()
        onBack()
    }

    // Active form state (new upload OR editing an existing saved audio asset)
    var editingAsset by remember { mutableStateOf<AudioAsset?>(null) }
    var pickedAudio by remember { mutableStateOf<PickedAudioInspection?>(null) }
    var pickerError by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    var titleInput by rememberSaveable { mutableStateOf("") }
    var selectedVocabId by rememberSaveable { mutableStateOf("") }
    var selectedLessonId by rememberSaveable { mutableStateOf("") }
    var selectedPathwayId by rememberSaveable { mutableStateOf(SasakLinguisticCatalog.PATHWAY_NGENO_NGENE) }
    var dialectLabelInput by rememberSaveable { mutableStateOf("") }
    var selectedRegister by rememberSaveable { mutableStateOf(SpeechRegister.UMUM) }
    var speakerNameInput by rememberSaveable { mutableStateOf("") }
    var descriptionInput by rememberSaveable { mutableStateOf("") }
    var sourceInfoInput by rememberSaveable { mutableStateOf("") }
    var validationStatus by rememberSaveable { mutableStateOf(AudioValidationStatus.VERIFIED_NATIVE) }

    var showVocabPickerDialog by remember { mutableStateOf(false) }
    var showLessonPickerDialog by remember { mutableStateOf(false) }
    var assetPendingDelete by remember { mutableStateOf<AudioAsset?>(null) }

    fun resetForm() {
        learningAudio?.stop()
        editingAsset = null
        pickedAudio = null
        pickerError = null
        titleInput = ""
        selectedVocabId = ""
        selectedLessonId = ""
        selectedPathwayId = SasakLinguisticCatalog.PATHWAY_NGENO_NGENE
        dialectLabelInput = ""
        selectedRegister = SpeechRegister.UMUM
        speakerNameInput = ""
        descriptionInput = ""
        sourceInfoInput = ""
        validationStatus = AudioValidationStatus.VERIFIED_NATIVE
    }

    fun populateFormForEdit(asset: AudioAsset) {
        learningAudio?.stop()
        editingAsset = asset
        pickedAudio = null
        pickerError = null
        titleInput = asset.title
        selectedVocabId = asset.vocabularyEntryId
        selectedLessonId = asset.lessonId
        selectedPathwayId = asset.pathwayId.ifBlank { SasakLinguisticCatalog.PATHWAY_NGENO_NGENE }
        dialectLabelInput = asset.dialectLabel
        selectedRegister = asset.speechRegister
        speakerNameInput = asset.speakerName
        descriptionInput = asset.description
        sourceInfoInput = asset.sourceInfo
        validationStatus = asset.validationStatus
        scope.launch { listState.animateScrollToItem(0) }
    }

    // Zero-permission Android Storage Access Framework document picker
    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        pickerError = null
        learningAudio?.stop()
        scope.launch {
            storageManager.inspectPickedUri(uri)
                .onSuccess { inspected ->
                    pickedAudio = inspected
                    if (titleInput.isBlank()) {
                        titleInput = inspected.displayName.substringBeforeLast('.')
                    }
                    sfx?.playOptionSelect()
                }
                .onFailure { err ->
                    pickerError = err.localizedMessage ?: "File audio tidak dapat dibaca."
                    sfx?.playIncorrect()
                }
        }
    }

    val previewKey = when {
        pickedAudio != null -> "preview_uri_${pickedAudio!!.uri}"
        editingAsset != null -> "preview_edit_${editingAsset!!.id}"
        else -> null
    }
    val hasPlayablePreview = pickedAudio != null || (editingAsset != null && isFilePlayable(editingAsset!!))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .testTag("audio_management_screen")
    ) {
        // Top Header
        Surface(
            color = DarkBurgundy,
            shadowElevation = 4.dp
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            sfx?.playButtonTap()
                            learningAudio?.stop()
                            onBack()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("audio_mgmt_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Kembali ke Profil",
                            tint = WarmIvory
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ADMIN • MANAJEMEN AUDIO",
                            style = MaterialTheme.typography.labelSmall,
                            color = TenunGold,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Rekaman Pelafalan Sasak",
                            style = MaterialTheme.typography.titleLarge,
                            color = WarmIvory,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = TenunGold,
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .size(26.dp)
                    )
                }
                TenunMotifStrip(color = TenunGold.copy(alpha = 0.45f), height = 8.dp)
            }
        }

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
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 48.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Step-by-step Workflow Guide Banner
                item(key = "workflow_guide") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = TenunGoldSoft.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, TenunGold.copy(alpha = 0.6f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = if (editingAsset != null) {
                                    "Mode Edit: ${editingAsset!!.title}"
                                } else {
                                    "Alur Unggah Audio Pelafalan"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = DarkBurgundy
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "1. Pilih File (MP3/WAV/M4A/OGG) → 2. Pratinjau Audio → 3. Isi Metadata → 4. Uji Putar → 5. Simpan Permanen.",
                                style = MaterialTheme.typography.bodySmall,
                                color = DarkBurgundy.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                // Step 1 & 2: File Picker + Audio Preview Player
                item(key = "upload_and_preview_card") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "1. File Audio & Pratinjau",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = DarkBurgundy
                                )
                                if (editingAsset != null || pickedAudio != null) {
                                    TextButton(onClick = { resetForm() }) {
                                        Text("Reset", color = SoftBurgundy, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            SalingoPrimaryButton(
                                text = when {
                                    editingAsset != null && pickedAudio == null -> "Ganti File Audio (MP3/WAV/M4A/OGG)"
                                    pickedAudio != null -> "Pilih File Audio Lain"
                                    else -> "Unggah File Audio"
                                },
                                leadingIcon = Icons.Rounded.UploadFile,
                                onClick = {
                                    audioPickerLauncher.launch(SupportedAudioFormats.pickerMimeTypes)
                                },
                                testTag = "admin_upload_audio_button",
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (!pickerError.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = pickerError!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }

                            val playbackError = playbackState?.errorMessage
                            if (!playbackError.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = playbackError,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }

                            if (hasPlayablePreview && previewKey != null) {
                                val fileName = pickedAudio?.displayName ?: editingAsset!!.fileName
                                val extLabel = SupportedAudioFormats.extractExtension(fileName).uppercase().ifBlank { "AUDIO" }
                                val isThisPreviewActive = playbackState?.activeKey == previewKey
                                val isPlaying = isThisPreviewActive && playbackState?.isPlaying == true
                                val currentPos = if (isThisPreviewActive) playbackState?.positionMs ?: 0L else 0L
                                val fallbackDuration = pickedAudio?.durationMs ?: editingAsset?.durationMs ?: 0L
                                val durationMs = if (isThisPreviewActive && (playbackState?.durationMs ?: 0L) > 0L) {
                                    playbackState!!.durationMs
                                } else {
                                    fallbackDuration
                                }
                                val activeSpeed = playbackState?.speed ?: AudioPlaybackSpeed.NORMAL_1_0

                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, TenunGold.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AudioFile,
                                                contentDescription = null,
                                                tint = DarkBurgundy,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = fileName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = DarkBurgundy,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = if (pickedAudio != null) {
                                                        "Siap diuji sebelum disimpan • Format $extLabel"
                                                    } else {
                                                        "File tersimpan permanen • Format $extLabel"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = SoftBurgundy
                                                )
                                            }
                                            SectionHeaderTag(
                                                label = extLabel,
                                                backgroundColor = TenunGoldSoft,
                                                contentColor = DarkBurgundy
                                            )
                                        }

                                        // Play/Pause + Progress Slider + Replay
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
                                                        if (pickedAudio != null) {
                                                            learningAudio?.togglePlayUri(
                                                                key = previewKey,
                                                                uri = pickedAudio!!.uri,
                                                                bypassLearningAudioToggle = true
                                                            )
                                                        } else if (editingAsset != null) {
                                                            learningAudio?.togglePlayFile(
                                                                key = previewKey,
                                                                filePath = editingAsset!!.storedFilePath,
                                                                bypassLearningAudioToggle = true
                                                            )
                                                        }
                                                    }
                                                    .testTag("admin_preview_play_button"),
                                                shape = CircleShape,
                                                color = DarkBurgundy
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                        contentDescription = if (isPlaying) "Jeda pratinjau" else "Putar pratinjau",
                                                        tint = WarmIvory,
                                                        modifier = Modifier.size(26.dp)
                                                    )
                                                }
                                            }

                                            Spacer(Modifier.width(10.dp))

                                            Column(modifier = Modifier.weight(1f)) {
                                                Slider(
                                                    value = if (durationMs > 0L) {
                                                        (currentPos.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                                                    } else {
                                                        0f
                                                    },
                                                    onValueChange = { frac ->
                                                        if (isThisPreviewActive && durationMs > 0L) {
                                                            learningAudio?.seekTo((frac * durationMs).toLong())
                                                        }
                                                    },
                                                    enabled = isThisPreviewActive && durationMs > 0L,
                                                    colors = SliderDefaults.colors(
                                                        thumbColor = DarkBurgundy,
                                                        activeTrackColor = DarkBurgundy,
                                                        inactiveTrackColor = DustyRose
                                                    ),
                                                    modifier = Modifier.testTag("admin_preview_slider")
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = SupportedAudioFormats.formatDuration(currentPos),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = SoftBurgundy
                                                    )
                                                    Text(
                                                        text = SupportedAudioFormats.formatDuration(durationMs),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = SoftBurgundy
                                                    )
                                                }
                                            }

                                            IconButton(
                                                onClick = {
                                                    sfx?.playAudioCue()
                                                    if (isThisPreviewActive && playbackState?.isPrepared == true) {
                                                        learningAudio?.replay(bypassLearningAudioToggle = true)
                                                    } else if (pickedAudio != null) {
                                                        learningAudio?.playUri(previewKey, pickedAudio!!.uri, true)
                                                    } else if (editingAsset != null) {
                                                        learningAudio?.playFile(previewKey, editingAsset!!.storedFilePath, true)
                                                    }
                                                },
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .testTag("admin_preview_replay_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Replay,
                                                    contentDescription = "Putar ulang pratinjau",
                                                    tint = DarkBurgundy
                                                )
                                            }
                                        }

                                        // Playback Speed Options: 0.75x, 1x, 1.25x
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Kecepatan Putar:",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = DarkBurgundy,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                AudioPlaybackSpeed.entries.forEach { spd ->
                                                    FilterChip(
                                                        selected = activeSpeed == spd,
                                                        onClick = {
                                                            sfx?.playOptionSelect()
                                                            learningAudio?.setSpeed(spd)
                                                        },
                                                        label = { Text(spd.label, fontWeight = FontWeight.Bold) },
                                                        colors = FilterChipDefaults.filterChipColors(
                                                            selectedContainerColor = DarkBurgundy,
                                                            selectedLabelColor = WarmIvory
                                                        ),
                                                        modifier = Modifier.testTag("admin_speed_${spd.name.lowercase()}")
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Step 3: Audio Metadata Editor
                item(key = "metadata_form_card") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "2. Metadata Rekaman Sasak",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = DarkBurgundy
                            )

                            OutlinedTextField(
                                value = titleInput,
                                onValueChange = { titleInput = it },
                                label = { Text("Judul Audio / Kata Sasak") },
                                placeholder = { Text("Contoh: Sugeng Rauh / Tampi Asih") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_audio_title_input")
                            )

                            // Link to Vocabulary Entry & Lesson
                            val linkedVocab = dictionaryEntries.firstOrNull { it.entryId == selectedVocabId }
                            val linkedLesson = validatedLevels.firstOrNull { it.id == selectedLessonId }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 52.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { showVocabPickerDialog = true }
                                        .testTag("admin_pick_vocab_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                        Text(
                                            text = "Tautkan Kosakata Kamus",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SoftBurgundy
                                        )
                                        Text(
                                            text = linkedVocab?.let { "${it.normalizedDisplayForm} (${it.indonesianMeaning})" }
                                                ?: "Pilih kosakata (opsional)",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = DarkBurgundy,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 52.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { showLessonPickerDialog = true }
                                        .testTag("admin_pick_lesson_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                        Text(
                                            text = "Tautkan Pelajaran",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SoftBurgundy
                                        )
                                        Text(
                                            text = linkedLesson?.let { "Lv.${it.levelNumber}: ${it.title}" }
                                                ?: "Pilih level (opsional)",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = DarkBurgundy,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            // Learning Pathway / Dialect chips
                            Text(
                                text = "Jalur Belajar / Dialek",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = SoftBurgundy
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SasakLinguisticCatalog.learningPathways.filter { it.isSelectable }.forEach { pathway ->
                                    val selected = selectedPathwayId == pathway.id
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            sfx?.playOptionSelect()
                                            selectedPathwayId = pathway.id
                                            if (dialectLabelInput.isBlank()) {
                                                dialectLabelInput = pathway.name
                                            }
                                        },
                                        label = { Text(pathway.name, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = DarkBurgundy,
                                            selectedLabelColor = WarmIvory
                                        )
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = dialectLabelInput,
                                onValueChange = { dialectLabelInput = it },
                                label = { Text("Label Dialek / Subdialek / Wilayah") },
                                placeholder = { Text("Contoh: Ngeno-Ngene (Lombok Timur / Selong)") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            // Speech Register selector
                            Text(
                                text = "Tingkatan Tutur (Register)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = SoftBurgundy
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SpeechRegister.entries.forEach { reg ->
                                    FilterChip(
                                        selected = selectedRegister == reg,
                                        onClick = {
                                            sfx?.playOptionSelect()
                                            selectedRegister = reg
                                        },
                                        label = { Text(reg.displayLabel, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = TenunGold,
                                            selectedLabelColor = DarkBurgundy
                                        )
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = speakerNameInput,
                                onValueChange = { speakerNameInput = it },
                                label = { Text("Nama / Kode Penutur") },
                                placeholder = { Text("Contoh: Penutur Sasak Selong #01") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_speaker_input")
                            )

                            OutlinedTextField(
                                value = sourceInfoInput,
                                onValueChange = { sourceInfoInput = it },
                                label = { Text("Informasi Sumber Rekaman") },
                                placeholder = { Text("Contoh: Rekaman studio penutur asli Lombok Timur 2026") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = descriptionInput,
                                onValueChange = { descriptionInput = it },
                                label = { Text("Deskripsi / Catatan Konteks") },
                                placeholder = { Text("Catatan konteks penggunaan atau intonasi kalimat") },
                                minLines = 2,
                                maxLines = 3,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            // Validation status selector
                            Text(
                                text = "Status Validasi Rekaman",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = SoftBurgundy
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AudioValidationStatus.entries.forEach { status ->
                                    FilterChip(
                                        selected = validationStatus == status,
                                        onClick = {
                                            sfx?.playOptionSelect()
                                            validationStatus = status
                                        },
                                        label = { Text(status.shortBadge, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = if (status.isVerifiedNative) SageGreenDark else SoftBurgundy,
                                            selectedLabelColor = WarmIvory
                                        ),
                                        modifier = Modifier.testTag("admin_status_${status.name.lowercase()}")
                                    )
                                }
                            }

                            Spacer(Modifier.height(4.dp))

                            if (isSaving) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = DarkBurgundy, modifier = Modifier.size(32.dp))
                                }
                            } else {
                                val canSave = (pickedAudio != null || editingAsset != null) && titleInput.trim().isNotBlank()
                                SalingoPrimaryButton(
                                    text = if (editingAsset != null) "Simpan Perubahan Audio" else "Simpan Audio Permanen",
                                    leadingIcon = Icons.Rounded.Save,
                                    enabled = canSave,
                                    onClick = {
                                        isSaving = true
                                        val existing = editingAsset
                                        val picked = pickedAudio
                                        if (existing == null && picked != null) {
                                            onSaveNewAudio(
                                                picked.uri,
                                                picked.displayName,
                                                picked.mimeType,
                                                titleInput,
                                                selectedVocabId,
                                                selectedLessonId,
                                                selectedPathwayId,
                                                dialectLabelInput,
                                                selectedRegister,
                                                speakerNameInput,
                                                descriptionInput,
                                                sourceInfoInput,
                                                validationStatus
                                            ) { result ->
                                                isSaving = false
                                                if (result.isSuccess) {
                                                    sfx?.playCorrect()
                                                    resetForm()
                                                } else {
                                                    sfx?.playIncorrect()
                                                }
                                            }
                                        } else if (existing != null) {
                                            onUpdateAudio(
                                                existing,
                                                picked?.uri,
                                                picked?.displayName,
                                                picked?.mimeType,
                                                titleInput,
                                                selectedVocabId,
                                                selectedLessonId,
                                                selectedPathwayId,
                                                dialectLabelInput,
                                                selectedRegister,
                                                speakerNameInput,
                                                descriptionInput,
                                                sourceInfoInput,
                                                validationStatus
                                            ) { result ->
                                                isSaving = false
                                                if (result.isSuccess) {
                                                    sfx?.playCorrect()
                                                    resetForm()
                                                } else {
                                                    sfx?.playIncorrect()
                                                }
                                            }
                                        }
                                    },
                                    playClickSound = false,
                                    testTag = "admin_save_audio_button",
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                // Saved Audio Library Section
                item(key = "saved_library_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Pustaka Audio Tersimpan (${savedAssets.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = DarkBurgundy
                        )
                        val verifiedCount = savedAssets.count { it.isVerifiedNative }
                        SectionHeaderTag(
                            label = "$verifiedCount Penutur Asli",
                            backgroundColor = SageGreenSoft,
                            contentColor = SageGreenDark
                        )
                    }
                }

                if (savedAssets.isEmpty()) {
                    item(key = "empty_audio_library") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, DustyRose)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LumiMascot(
                                    size = 76.dp,
                                    mood = LumiMood.THINKING,
                                    contentDescription = "Belum ada rekaman audio tersimpan"
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = "Belum ada rekaman audio Sasak yang diunggah. Pilih file MP3/WAV/M4A/OGG di atas untuk mulai membangun pustaka suara penutur asli.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                } else {
                    items(savedAssets, key = { it.id }) { asset ->
                        val playable = isFilePlayable(asset)
                        val isPlaying = playbackState?.activeKey == asset.id && playbackState.isPlaying
                        SavedAudioLibraryCard(
                            asset = asset,
                            isPlayable = playable,
                            isPlaying = isPlaying,
                            onPlayToggle = {
                                sfx?.playAudioCue()
                                learningAudio?.togglePlayFile(
                                    key = asset.id,
                                    filePath = asset.storedFilePath,
                                    bypassLearningAudioToggle = true
                                )
                            },
                            onEditOrReplace = {
                                sfx?.playOptionSelect()
                                populateFormForEdit(asset)
                            },
                            onDeleteClick = {
                                sfx?.playButtonTap()
                                assetPendingDelete = asset
                            }
                        )
                    }
                }
            }
        }
    }

    // Vocabulary picker dialog
    if (showVocabPickerDialog) {
        var vocabSearch by remember { mutableStateOf("") }
        val filteredVocab = remember(vocabSearch, dictionaryEntries) {
            val q = vocabSearch.trim().lowercase()
            if (q.isEmpty()) dictionaryEntries.take(25)
            else dictionaryEntries.filter {
                it.normalizedDisplayForm.lowercase().contains(q) ||
                    it.indonesianMeaning.lowercase().contains(q)
            }.take(25)
        }
        AlertDialog(
            onDismissRequest = { showVocabPickerDialog = false },
            containerColor = WarmIvory,
            title = { Text("Pilih Kosakata Kamus", color = DarkBurgundy, fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = vocabSearch,
                        onValueChange = { vocabSearch = it },
                        label = { Text("Cari kata Sasak / Indonesia") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(modifier = Modifier.heightIn(max = 280.dp)) {
                        item {
                            TextButton(
                                onClick = {
                                    selectedVocabId = ""
                                    showVocabPickerDialog = false
                                }
                            ) {
                                Text("Tidak ditautkan ke kosakata tertentu", color = SoftBurgundy)
                            }
                        }
                        items(filteredVocab, key = { it.entryId }) { entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        selectedVocabId = entry.entryId
                                        if (titleInput.isBlank()) titleInput = entry.normalizedDisplayForm
                                        if (dialectLabelInput.isBlank()) dialectLabelInput = entry.dialectOrSubdialectLabel
                                        selectedRegister = entry.speechRegister
                                        showVocabPickerDialog = false
                                    }
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.normalizedDisplayForm, fontWeight = FontWeight.ExtraBold, color = DarkBurgundy)
                                    Text(
                                        text = "${entry.indonesianMeaning} • ${entry.dialectOrSubdialectLabel}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SoftBurgundy
                                    )
                                }
                            }
                            HorizontalDivider(color = DustyRose.copy(alpha = 0.5f))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showVocabPickerDialog = false }) {
                    Text("Tutup", color = DarkBurgundy, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Lesson picker dialog
    if (showLessonPickerDialog) {
        AlertDialog(
            onDismissRequest = { showLessonPickerDialog = false },
            containerColor = WarmIvory,
            title = { Text("Pilih Pelajaran Tervalidasi", color = DarkBurgundy, fontWeight = FontWeight.ExtraBold) },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                    item {
                        TextButton(
                            onClick = {
                                selectedLessonId = ""
                                showLessonPickerDialog = false
                            }
                        ) {
                            Text("Tidak ditautkan ke level tertentu", color = SoftBurgundy)
                        }
                    }
                    items(validatedLevels, key = { it.id }) { level ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    selectedLessonId = level.id
                                    showLessonPickerDialog = false
                                }
                                .padding(horizontal = 8.dp, vertical = 10.dp)
                        ) {
                            Column {
                                Text(
                                    text = "Level ${level.levelNumber}: ${level.title}",
                                    fontWeight = FontWeight.ExtraBold,
                                    color = DarkBurgundy
                                )
                                Text(
                                    text = level.objective,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SoftBurgundy,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        HorizontalDivider(color = DustyRose.copy(alpha = 0.5f))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLessonPickerDialog = false }) {
                    Text("Tutup", color = DarkBurgundy, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Delete confirmation dialog
    val toDelete = assetPendingDelete
    if (toDelete != null) {
        AlertDialog(
            onDismissRequest = { assetPendingDelete = null },
            containerColor = WarmIvory,
            title = { Text("Hapus Rekaman Audio?", color = DarkBurgundy, fontWeight = FontWeight.ExtraBold) },
            text = {
                Text("File \"${toDelete.title}\" akan dihapus secara permanen dari penyimpanan aplikasi dan tautan kamus terkait akan dilepas.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        learningAudio?.stop()
                        if (editingAsset?.id == toDelete.id) resetForm()
                        onDeleteAudio(toDelete)
                        assetPendingDelete = null
                    },
                    modifier = Modifier.testTag("admin_confirm_delete_audio")
                ) {
                    Text("Hapus", color = IncorrectRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { assetPendingDelete = null }) {
                    Text("Batal", color = SoftBurgundy)
                }
            }
        )
    }
}

@Composable
private fun SavedAudioLibraryCard(
    asset: AudioAsset,
    isPlayable: Boolean,
    isPlaying: Boolean,
    onPlayToggle: () -> Unit,
    onEditOrReplace: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("saved_audio_card_${asset.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            width = if (isPlaying) 2.dp else 1.dp,
            color = if (isPlaying) DarkBurgundy else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .clickable(enabled = isPlayable, onClick = onPlayToggle)
                        .testTag("saved_audio_play_${asset.id}"),
                    shape = CircleShape,
                    color = when {
                        !isPlayable -> DustyRose
                        isPlaying -> DarkBurgundy
                        else -> TenunGoldSoft
                    }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Jeda ${asset.title}" else "Putar ${asset.title}",
                            tint = if (isPlaying) WarmIvory else DarkBurgundy,
                            modifier = Modifier.size(24.dp)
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
                            color = DarkBurgundy,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (asset.isVerifiedNative) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = "Terverifikasi Penutur Asli",
                                tint = CorrectGreen,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = "${asset.fileName} • ${SupportedAudioFormats.formatDuration(asset.durationMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onEditOrReplace,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("saved_audio_edit_${asset.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Ubah atau ganti file audio",
                        tint = SoftBurgundy
                    )
                }
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("saved_audio_delete_${asset.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Hapus audio",
                        tint = IncorrectRed
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                SectionHeaderTag(
                    label = asset.validationStatus.shortBadge,
                    backgroundColor = if (asset.isVerifiedNative) CorrectGreenContainer else DustyRose,
                    contentColor = if (asset.isVerifiedNative) CorrectGreen else SoftBurgundy
                )
                if (asset.dialectLabel.isNotBlank()) {
                    SectionHeaderTag(
                        label = asset.dialectLabel,
                        backgroundColor = SageGreenSoft,
                        contentColor = SageGreenDark
                    )
                }
                SectionHeaderTag(
                    label = asset.speechRegister.displayLabel,
                    backgroundColor = TenunGoldSoft,
                    contentColor = TenunGoldDark
                )
                if (asset.speakerName.isNotBlank()) {
                    SectionHeaderTag(
                        label = "Penutur: ${asset.speakerName}",
                        backgroundColor = DustyRose.copy(alpha = 0.7f),
                        contentColor = DarkBurgundy
                    )
                }
            }

            if (!isPlayable) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "File audio tidak ditemukan di perangkat. Ketuk ikon Edit untuk mengganti file.",
                    style = MaterialTheme.typography.labelSmall,
                    color = IncorrectRed
                )
            }
        }
    }
}

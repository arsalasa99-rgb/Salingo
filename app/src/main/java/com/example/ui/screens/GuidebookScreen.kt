package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CurriculumUnit
import com.example.data.model.DictionaryEntry
import com.example.data.model.SpeechRegister
import com.example.ui.components.LumiSpeechCard
import com.example.ui.components.SectionHeaderTag
import com.example.ui.components.TenunMotifStrip
import com.example.ui.theme.DarkBurgundy
import com.example.ui.theme.DustyRose
import com.example.ui.theme.SageGreenDark
import com.example.ui.theme.SageGreenSoft
import com.example.ui.theme.SoftBurgundy
import com.example.ui.theme.TenunGold
import com.example.ui.theme.TenunGoldDark
import com.example.ui.theme.TenunGoldSoft
import com.example.ui.theme.WarmIvory

@Composable
fun GuidebookScreen(
    unit: CurriculumUnit,
    vocabulary: List<DictionaryEntry>,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val listState = rememberSaveable(unit.id, saver = LazyListState.Saver) { LazyListState() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("guidebook_screen")
    ) {
        // Top App Bar
        Surface(
            color = DarkBurgundy,
            shadowElevation = 3.dp
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("guidebook_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Kembali ke jalur belajar",
                            tint = WarmIvory
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "BUKU PANDUAN • UNIT ${unit.unitNumber}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TenunGold,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = unit.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = WarmIvory,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.AutoStories,
                        contentDescription = null,
                        tint = TenunGold,
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .size(26.dp)
                    )
                }
                TenunMotifStrip(color = TenunGold.copy(alpha = 0.45f), height = 10.dp)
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
                    .widthIn(max = 620.dp),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 40.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Introduction & Cultural Note
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Pengantar Unit",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = DarkBurgundy
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = unit.introduction,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "Tujuan Pembelajaran",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = SoftBurgundy
                            )
                            Spacer(Modifier.height(8.dp))
                            unit.learningObjectives.forEach { objective ->
                                Row(
                                    modifier = Modifier.padding(vertical = 3.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = SageGreenDark,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(16.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = objective,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    LumiSpeechCard(
                        message = unit.culturalOrRegisterNote,
                        subtitle = "Catatan dialek & ragam tutur terverifikasi"
                    )
                }

                item {
                    Text(
                        text = "Kosakata Inti (${vocabulary.size} entri)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = DarkBurgundy,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                items(vocabulary, key = { it.entryId }) { entry ->
                    GuidebookVocabCard(entry = entry)
                }
            }
        }
    }
}

@Composable
private fun GuidebookVocabCard(entry: DictionaryEntry) {
    val (regBg, regFg) = when (entry.speechRegister) {
        SpeechRegister.ALUS -> DarkBurgundy to WarmIvory
        SpeechRegister.BIASA -> TenunGoldSoft to TenunGoldDark
        SpeechRegister.UMUM -> SageGreenSoft to SageGreenDark
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.normalizedDisplayForm,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = DarkBurgundy
                    )
                    Text(
                        text = entry.indonesianMeaning,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                SectionHeaderTag(
                    label = entry.speechRegister.displayLabel,
                    backgroundColor = regBg,
                    contentColor = regFg
                )
            }

            Spacer(Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeaderTag(
                    label = entry.wordClass,
                    backgroundColor = DustyRose,
                    contentColor = SoftBurgundy
                )
                Text(
                    text = entry.dialectOrSubdialectLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (entry.pronunciationNote.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.RecordVoiceOver,
                        contentDescription = "Panduan pelafalan",
                        tint = SoftBurgundy,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Pelafalan: ${entry.pronunciationNote}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftBurgundy
                    )
                }
            }

            if (entry.exampleSentence.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "\"${entry.exampleSentence}\"",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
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

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = entry.sourceDocument,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                if (entry.verifiedAudioPath == null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.VolumeOff,
                            contentDescription = "Audio penutur asli belum tersedia",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Audio segera hadir",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }
    }
}

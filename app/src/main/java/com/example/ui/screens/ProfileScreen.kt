package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.audio.audio_player.LocalSalingoSfx
import com.example.data.linguistic.SasakLinguisticCatalog
import com.example.data.local.UserPrefsSnapshot
import com.example.data.model.LearningHistoryItem
import com.example.data.model.PathwayProgressState
import com.example.data.remote.GoogleAuthHelper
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
import com.example.ui.theme.SageGreenDark
import com.example.ui.theme.SageGreenSoft
import com.example.ui.theme.SoftBurgundy
import com.example.ui.theme.TenunGold
import com.example.ui.theme.TenunGoldDark
import com.example.ui.theme.TenunGoldSoft
import com.example.ui.theme.WarmIvory
import com.google.firebase.auth.FirebaseUser

@Composable
fun ProfileScreen(
    prefs: UserPrefsSnapshot,
    firebaseUser: FirebaseUser?,
    allProgress: Map<String, PathwayProgressState>,
    recentHistory: List<LearningHistoryItem>,
    savedAudioCount: Int,
    verifiedAudioCount: Int,
    onUpdateDisplayName: (String) -> Unit,
    onSelectPathway: (String) -> Unit,
    onOpenLanguageSelection: () -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onToggleSoundEffects: (Boolean) -> Unit,
    onToggleLearningAudio: (Boolean) -> Unit,
    onToggleVibration: (Boolean) -> Unit,
    onOpenAudioManagement: () -> Unit,
    onGoogleAuthSuccess: (FirebaseUser) -> Unit,
    onSignedOut: () -> Unit
) {
    var showEditNameDialog by remember { mutableStateOf(false) }
    var isGoogleLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    val profileListState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    val sfx = LocalSalingoSfx.current

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val selectedIds = remember(prefs.selectedPathwayIds, prefs.activePathwayId) {
        (prefs.selectedPathwayIds + prefs.activePathwayId).toList()
    }
    val totalCompletedLessons = remember(allProgress) {
        allProgress.values.sumOf { it.completedLevelIds.size }
    }
    val totalSessions = remember(allProgress) {
        allProgress.values.sumOf { it.totalCompletedSessions }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .testTag("profile_screen")
    ) {
        // Profile Header
        Surface(
            color = DarkBurgundy,
            shadowElevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LumiMascot(
                        size = 66.dp,
                        mood = LumiMood.WELCOMING,
                        contentDescription = "LUMI pendamping profil SALINGO"
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = firebaseUser?.displayName?.takeIf { it.isNotBlank() } ?: prefs.displayName,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = WarmIvory
                        )
                        val subtitle = when {
                            firebaseUser != null -> firebaseUser.email ?: "Akun Google Tersambung"
                            prefs.localEmail.isNotBlank() -> "${prefs.localEmail} (Profil Lokal)"
                            else -> "Mode Tamu • Tersimpan Lokal"
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = TenunGold
                        )
                    }
                    IconButton(
                        onClick = { showEditNameDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("profile_edit_name_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Ubah nama profil",
                            tint = WarmIvory
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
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
                state = profileListState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 48.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Streak & Progress Overview
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ProfileStatCard(
                            title = "Streak Saat Ini",
                            value = "${prefs.streak.currentStreak} hari",
                            subtitle = if (prefs.streak.lastActivityDate.isNotBlank()) "Aktif: ${prefs.streak.lastActivityDate}" else "Mulai hari ini",
                            accent = TenunGoldDark,
                            showFire = true,
                            modifier = Modifier.weight(1f)
                        )
                        ProfileStatCard(
                            title = "Streak Terpanjang",
                            value = "${prefs.streak.longestStreak} hari",
                            subtitle = "$totalCompletedLessons level • $totalSessions sesi",
                            accent = SageGreenDark,
                            showFire = false,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Selected Pathways Section
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Jalur Bahasa Sasak Pilihanmu",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = DarkBurgundy
                            )
                            TextButton(
                                onClick = onOpenLanguageSelection,
                                modifier = Modifier.testTag("profile_add_pathway_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp), tint = SoftBurgundy)
                                Spacer(Modifier.width(4.dp))
                                Text("Tambah / Ganti", color = SoftBurgundy, fontWeight = FontWeight.Bold)
                            }
                        }

                        selectedIds.forEach { pid ->
                            val pathway = SasakLinguisticCatalog.pathwayById(pid)
                            val prog = allProgress[pid] ?: PathwayProgressState(pid)
                            val isActive = pid == prefs.activePathwayId
                            val done = prog.completedLevelIds.size
                            val frac = (done.toFloat() / 48f).coerceIn(0f, 1f)

                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { onSelectPathway(pid) }
                                    .testTag("profile_pathway_$pid"),
                                shape = RoundedCornerShape(18.dp),
                                color = if (isActive) TenunGoldSoft.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(
                                    width = if (isActive) 2.dp else 1.dp,
                                    color = if (isActive) DarkBurgundy else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = pathway.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = DarkBurgundy
                                            )
                                            Text(
                                                text = pathway.category.labelId,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SoftBurgundy
                                            )
                                        }
                                        if (isActive) {
                                            SectionHeaderTag(
                                                label = "Aktif",
                                                backgroundColor = DarkBurgundy,
                                                contentColor = WarmIvory
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    LinearProgressIndicator(
                                        progress = { frac },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(50)),
                                        color = if (isActive) DarkBurgundy else SageGreenDark,
                                        trackColor = DustyRose
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "$done dari 48 level selesai • ${prog.completedUnitIds.size} unit tuntas",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Account & Cloud Sync Management
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Akun & Sinkronisasi",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = DarkBurgundy
                            )

                            if (firebaseUser != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudDone,
                                        contentDescription = null,
                                        tint = CorrectGreen,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Tersinkronisasi dengan Google & Cloud",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = CorrectGreen,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = firebaseUser.email ?: firebaseUser.uid,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                SalingoSecondaryButton(
                                    text = "Keluar dari Akun Google",
                                    leadingIcon = Icons.AutoMirrored.Rounded.Logout,
                                    onClick = {
                                        GoogleAuthHelper.signOut(
                                            credentialManager = credentialManager,
                                            scope = scope,
                                            onSignOutComplete = onSignedOut
                                        )
                                    },
                                    testTag = "profile_logout_button",
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                Text(
                                    text = "Saat ini progres belajarmu tersimpan secara lokal di perangkat. Hubungkan akun Google agar progres dan Streak tersinkronisasi aman di cloud.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (isGoogleLoading) {
                                    Box(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(color = DarkBurgundy, modifier = Modifier.size(32.dp))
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
                                                onAuthCancelled = { isGoogleLoading = false }
                                            )
                                        },
                                        testTag = "profile_google_signin_button",
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                if (!authError.isNullOrBlank()) {
                                    Text(
                                        text = authError!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }

                // Sound, Haptic & Display Settings
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Pengaturan Suara & Tampilan",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = DarkBurgundy
                            )
                            SettingSwitchRow(
                                icon = Icons.Rounded.MusicNote,
                                title = "Efek Suara Antarmuka",
                                subtitle = "Suara lembut saat mengetuk tombol, jawaban benar/salah, dan kelulusan",
                                checked = prefs.soundEffectsEnabled,
                                onCheckedChange = { enabled ->
                                    onToggleSoundEffects(enabled)
                                    if (enabled) sfx?.playOptionSelect()
                                },
                                tag = "setting_sound_effects_switch"
                            )
                            SettingSwitchRow(
                                icon = Icons.Rounded.RecordVoiceOver,
                                title = "Audio Pelafalan Sasak",
                                subtitle = "Aktifkan pemutaran rekaman pelafalan di kamus, panduan, dan latihan",
                                checked = prefs.learningAudioEnabled,
                                onCheckedChange = { enabled ->
                                    sfx?.playOptionSelect()
                                    onToggleLearningAudio(enabled)
                                },
                                tag = "setting_learning_audio_switch"
                            )
                            SettingSwitchRow(
                                icon = Icons.Rounded.Vibration,
                                title = "Umpan Balik Getaran",
                                subtitle = "Getaran haptik halus saat berinteraksi dan menjawab latihan",
                                checked = prefs.vibrationFeedbackEnabled,
                                onCheckedChange = { enabled ->
                                    onToggleVibration(enabled)
                                },
                                tag = "setting_vibration_switch"
                            )
                            SettingSwitchRow(
                                icon = Icons.Rounded.DarkMode,
                                title = "Mode Gelap",
                                subtitle = "Tema gelap bernuansa Dark Burgundy",
                                checked = prefs.darkModeEnabled,
                                onCheckedChange = { enabled ->
                                    sfx?.playOptionSelect()
                                    onToggleDarkMode(enabled)
                                },
                                tag = "setting_dark_mode_switch"
                            )
                        }
                    }
                }

                // Authorized Admin Audio Management Panel
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = TenunGoldSoft.copy(alpha = 0.42f),
                        border = BorderStroke(1.2.dp, TenunGold.copy(alpha = 0.7f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = null,
                                        tint = DarkBurgundy,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Text(
                                        text = "Manajemen Audio (Admin)",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = DarkBurgundy
                                    )
                                }
                                SectionHeaderTag(
                                    label = "$savedAudioCount audio",
                                    backgroundColor = DarkBurgundy,
                                    contentColor = WarmIvory
                                )
                            }
                            Text(
                                text = "Unggah, pratinjau, beri metadata, dan simpan rekaman pelafalan penutur asli Sasak secara permanen untuk digunakan pada Kamus, Buku Panduan, dan Latihan. Tersimpan: $savedAudioCount rekaman ($verifiedAudioCount penutur asli terverifikasi).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            SalingoPrimaryButton(
                                text = "Kelola Audio Sasak",
                                leadingIcon = Icons.Rounded.VolumeUp,
                                onClick = onOpenAudioManagement,
                                testTag = "profile_open_audio_management_button",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Recent Learning History
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = SoftBurgundy,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Riwayat Belajar Terbaru",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = DarkBurgundy
                        )
                    }
                }

                if (recentHistory.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, DustyRose)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LumiMascot(
                                    size = 66.dp,
                                    mood = LumiMood.ENCOURAGING,
                                    contentDescription = "LUMI mengajak memulai pelajaran pertama"
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = "Belum ada pelajaran yang diselesaikan. Mulai Level 1 di tab BELAJAR untuk mencatat riwayat dan memulai Streak harianmu!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                } else {
                    items(recentHistory.take(8), key = { it.id }) { record ->
                        val pathwayName = SasakLinguisticCatalog.pathwayById(record.pathwayId).name
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = CorrectGreen,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = record.lessonTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "$pathwayName • ${record.activityDate}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                SectionHeaderTag(
                                    label = "${record.correctCount}/${record.totalCount}",
                                    backgroundColor = CorrectGreenContainer,
                                    contentColor = CorrectGreen
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditNameDialog) {
        var newName by remember { mutableStateOf(prefs.displayName) }
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            containerColor = WarmIvory,
            title = { Text("Ubah Nama Pembelajar", color = DarkBurgundy, fontWeight = FontWeight.ExtraBold) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Nama Tampilan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newName.trim().isNotEmpty()) {
                            onUpdateDisplayName(newName.trim())
                            showEditNameDialog = false
                        }
                    }
                ) {
                    Text("Simpan", fontWeight = FontWeight.Bold, color = DarkBurgundy)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) {
                    Text("Batal", color = SoftBurgundy)
                }
            }
        )
    }
}

@Composable
private fun ProfileStatCard(
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    showFire: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = SoftBurgundy)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (showFire) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SettingSwitchRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = SoftBurgundy, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = WarmIvory,
                checkedTrackColor = DarkBurgundy
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}

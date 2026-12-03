package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.ui.components.Streak3DShowcaseCard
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

private val EMAIL_VALIDATION_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    prefs: UserPrefsSnapshot,
    firebaseUser: FirebaseUser?,
    allProgress: Map<String, PathwayProgressState>,
    recentHistory: List<LearningHistoryItem>,
    savedAudioCount: Int,
    verifiedAudioCount: Int,
    onUpdateProfile: (displayName: String, localEmail: String, dailyGoalMinutes: Int, onResult: (Boolean) -> Unit) -> Unit,
    onSelectPathway: (String) -> Unit,
    onOpenLanguageSelection: () -> Unit,
    onStartLearning: () -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onToggleSoundEffects: (Boolean) -> Unit,
    onToggleLearningAudio: (Boolean) -> Unit,
    onToggleVibration: (Boolean) -> Unit,
    onOpenAudioManagement: () -> Unit,
    onGoogleAuthSuccess: (FirebaseUser) -> Unit,
    onLogout: (isGoogleUser: Boolean) -> Unit
) {
    var headerExpanded by rememberSaveable { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showLogoutConfirmDialog by remember { mutableStateOf(false) }
    var isGoogleLoading by remember { mutableStateOf(false) }
    var isLoggingOut by remember { mutableStateOf(false) }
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
    val effectiveDisplayName = prefs.displayName.takeIf { it.isNotBlank() && it != "Pembelajar Sasak" }
        ?: firebaseUser?.displayName?.takeIf { it.isNotBlank() }
        ?: prefs.displayName

    val accountModeLabel = when {
        firebaseUser != null -> "Google Cloud"
        prefs.localEmail.isNotBlank() -> "Profil Lokal"
        else -> "Mode Tamu"
    }
    val accountSubtitle = when {
        firebaseUser != null -> firebaseUser.email ?: "Tersinkronisasi dengan Google"
        prefs.localEmail.isNotBlank() -> prefs.localEmail
        else -> "Tersimpan lokal di perangkat"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .testTag("profile_screen")
    ) {
        // Compact, collapsible Profile header
        Surface(
            color = DarkBurgundy,
            shadowElevation = 4.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(DarkBurgundy, SoftBurgundy)
                        )
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = WarmIvory.copy(alpha = 0.14f),
                            border = BorderStroke(1.2.dp, TenunGold.copy(alpha = 0.7f)),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                LumiMascot(
                                    size = 44.dp,
                                    mood = if (prefs.streak.currentStreak > 0) LumiMood.CELEBRATING else LumiMood.WELCOMING,
                                    contentDescription = "LUMI pendamping profil SALINGO"
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = effectiveDisplayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = WarmIvory,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = accountModeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TenunGold,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "• Target ${prefs.dailyGoalMinutes} mnt/hari",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarmIvory.copy(alpha = 0.8f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                sfx?.playOptionSelect()
                                showEditProfileDialog = true
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("profile_edit_name_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit profil pembelajar",
                                tint = TenunGold
                            )
                        }
                        IconButton(
                            onClick = {
                                sfx?.playSheetToggle()
                                headerExpanded = !headerExpanded
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("profile_header_expand_toggle")
                        ) {
                            Icon(
                                imageVector = if (headerExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (headerExpanded) "Sembunyikan info akun" else "Tampilkan info akun",
                                tint = WarmIvory
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = headerExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)) {
                            Text(
                                text = accountSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmIvory.copy(alpha = 0.9f)
                            )
                            Spacer(Modifier.height(6.dp))
                            TenunMotifStrip(color = TenunGold.copy(alpha = 0.5f), height = 7.dp)
                        }
                    }
                }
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
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 52.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 3D-Rendered Streak Showcase Card (Calendar + Milestones)
                item {
                    Streak3DShowcaseCard(
                        streakInfo = prefs.streak,
                        recentHistory = recentHistory,
                        onStartPracticeClick = onStartLearning
                    )
                }

                // Compact Summary Metrics Strip (varied visual treatment)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ProfileCompactMetricTile(
                            label = "Level Tuntas",
                            value = "$totalCompletedLessons",
                            accent = DarkBurgundy,
                            container = MaterialTheme.colorScheme.surfaceContainerLowest,
                            modifier = Modifier.weight(1f)
                        )
                        ProfileCompactMetricTile(
                            label = "Sesi Belajar",
                            value = "$totalSessions",
                            accent = SageGreenDark,
                            container = SageGreenSoft.copy(alpha = 0.45f),
                            modifier = Modifier.weight(1f)
                        )
                        ProfileCompactMetricTile(
                            label = "Target Harian",
                            value = "${prefs.dailyGoalMinutes}m",
                            accent = TenunGoldDark,
                            container = TenunGoldSoft.copy(alpha = 0.5f),
                            modifier = Modifier.weight(1f),
                            onClick = { showEditProfileDialog = true }
                        )
                    }
                }

                // GROUP 1: Akun & Profil (Edit Profile + Google Sync + Real Logout)
                item {
                    SettingsSectionCard(
                        icon = Icons.Rounded.AccountCircle,
                        title = "Akun & Profil",
                        subtitle = "Kelola identitas pembelajar, sinkronisasi cloud, dan sesi masuk"
                    ) {
                        // Profile quick summary + Edit Profile button
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = effectiveDisplayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "$accountSubtitle • ${prefs.dailyGoalMinutes} menit/hari",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        sfx?.playOptionSelect()
                                        showEditProfileDialog = true
                                    },
                                    modifier = Modifier.testTag("profile_edit_profile_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = null,
                                        tint = DarkBurgundy,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "Edit Profil",
                                        color = DarkBurgundy,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }

                        if (firebaseUser != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudDone,
                                    contentDescription = null,
                                    tint = CorrectGreen,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Tersinkronisasi dengan Google Cloud",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = CorrectGreen,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = firebaseUser.email ?: firebaseUser.uid,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "Hubungkan akun Google agar progres belajarmu dan Streak tetap tersinkronisasi aman di cloud.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (isGoogleLoading) {
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = DarkBurgundy,
                                        modifier = Modifier.size(30.dp)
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

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                        // Real Logout button available for BOTH Google and Local/Guest users
                        SalingoSecondaryButton(
                            text = if (firebaseUser != null) "Keluar dari Akun Google" else "Keluar dari Sesi (Logout)",
                            leadingIcon = Icons.AutoMirrored.Rounded.Logout,
                            onClick = {
                                sfx?.playOptionSelect()
                                showLogoutConfirmDialog = true
                            },
                            enabled = !isLoggingOut,
                            testTag = "profile_logout_button",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // GROUP 2: Preferensi Pembelajaran (Pathways + Daily Goal)
                item {
                    SettingsSectionCard(
                        icon = Icons.Rounded.School,
                        title = "Preferensi Pembelajaran",
                        subtitle = "Atur jalur dialek Sasak dan target belajar harianmu"
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = SoftBurgundy,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Target harian: ${prefs.dailyGoalMinutes} menit",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            TextButton(
                                onClick = onOpenLanguageSelection,
                                modifier = Modifier.testTag("profile_add_pathway_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = SoftBurgundy
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Tambah / Ganti",
                                    color = SoftBurgundy,
                                    fontWeight = FontWeight.Bold
                                )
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
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        sfx?.playOptionSelect()
                                        onSelectPathway(pid)
                                    }
                                    .testTag("profile_pathway_$pid"),
                                shape = RoundedCornerShape(16.dp),
                                color = if (isActive) TenunGoldSoft.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    width = if (isActive) 1.8.dp else 1.dp,
                                    color = if (isActive) DarkBurgundy else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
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
                                    Spacer(Modifier.height(8.dp))
                                    LinearProgressIndicator(
                                        progress = { frac },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(50)),
                                        color = if (isActive) DarkBurgundy else SageGreenDark,
                                        trackColor = DustyRose
                                    )
                                    Spacer(Modifier.height(5.dp))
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

                // GROUP 3: Audio & Umpan Balik
                item {
                    SettingsSectionCard(
                        icon = Icons.Rounded.VolumeUp,
                        title = "Audio & Umpan Balik",
                        subtitle = "Suara interaksi, rekaman pelafalan Sasak, dan getaran haptik"
                    ) {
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
                            subtitle = "Putar rekaman pelafalan di kamus, panduan, dan latihan",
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
                    }
                }

                // GROUP 4: Tampilan
                item {
                    SettingsSectionCard(
                        icon = Icons.Rounded.Settings,
                        title = "Tampilan",
                        subtitle = "Sesuaikan kenyamanan tema visual SALINGO"
                    ) {
                        SettingSwitchRow(
                            icon = Icons.Rounded.DarkMode,
                            title = "Mode Gelap",
                            subtitle = "Tema gelap bernuansa Dark Burgundy & Tenun Gold",
                            checked = prefs.darkModeEnabled,
                            onCheckedChange = { enabled ->
                                sfx?.playOptionSelect()
                                onToggleDarkMode(enabled)
                            },
                            tag = "setting_dark_mode_switch"
                        )
                    }
                }

                // GROUP 5: Manajemen Audio (Admin)
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = TenunGoldSoft.copy(alpha = 0.42f),
                        border = BorderStroke(1.3.dp, TenunGold.copy(alpha = 0.75f))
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
                                text = "Unggah, uji putar, beri metadata dialek, dan simpan rekaman pelafalan penutur asli Sasak secara permanen. Tersimpan: $savedAudioCount rekaman ($verifiedAudioCount terverifikasi).",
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

                // GROUP 6: Riwayat Belajar Terbaru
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
                                    size = 64.dp,
                                    mood = LumiMood.RESTING,
                                    contentDescription = "LUMI mengajak memulai pelajaran pertama"
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = "Belum ada sesi selesai. Mulai Level 1 di tab BELAJAR untuk mencatat riwayat dan menyalakan Streak 3D harianmu!",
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

                // GROUP 7: Informasi Aplikasi
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = SoftBurgundy,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "SALINGO — Learn Sasak. Live the Culture.",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = DarkBurgundy
                                )
                                Text(
                                    text = "Versi 1.0 • Big Database Kamus Sasak (14.280+ entri) • 6 Jalur Dialek & Register Terisolasi.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Complete Edit Profile Dialog with validation & daily goal selector
    if (showEditProfileDialog) {
        var nameInput by remember(prefs.displayName) { mutableStateOf(effectiveDisplayName) }
        var emailInput by remember(prefs.localEmail, firebaseUser?.email) {
            mutableStateOf(firebaseUser?.email ?: prefs.localEmail)
        }
        var selectedGoal by remember(prefs.dailyGoalMinutes) { mutableIntStateOf(prefs.dailyGoalMinutes) }
        var formError by remember { mutableStateOf<String?>(null) }
        val isGoogleSignedIn = firebaseUser != null
        val goalOptions = listOf(5, 10, 15, 20, 30)

        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            modifier = Modifier.testTag("edit_profile_dialog"),
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = "Edit Profil Pembelajar",
                    color = DarkBurgundy,
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = {
                            nameInput = it
                            formError = null
                        },
                        label = { Text("Nama Tampilan") },
                        singleLine = true,
                        isError = formError != null && nameInput.trim().length < 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_profile_name_input")
                    )

                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = {
                            if (!isGoogleSignedIn) {
                                emailInput = it
                                formError = null
                            }
                        },
                        enabled = !isGoogleSignedIn,
                        label = { Text(if (isGoogleSignedIn) "Email Google (Terkunci)" else "Email Profil Lokal (Opsional)") },
                        singleLine = true,
                        supportingText = {
                            Text(
                                text = if (isGoogleSignedIn) {
                                    "Email dikelola oleh akun Google yang terhubung."
                                } else {
                                    "Digunakan untuk identifikasi profil lokalmu."
                                },
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_profile_email_input")
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Target Belajar Harian",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = DarkBurgundy
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            goalOptions.forEach { mins ->
                                FilterChip(
                                    selected = selectedGoal == mins,
                                    onClick = {
                                        sfx?.playOptionSelect()
                                        selectedGoal = mins
                                    },
                                    label = {
                                        Text(
                                            text = "$mins mnt",
                                            fontWeight = FontWeight.Bold
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = DarkBurgundy,
                                        selectedLabelColor = WarmIvory
                                    ),
                                    modifier = Modifier.testTag("edit_profile_goal_$mins")
                                )
                            }
                        }
                    }

                    if (!formError.isNullOrBlank()) {
                        Text(
                            text = formError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val cleanName = nameInput.trim()
                        val cleanEmail = if (isGoogleSignedIn) prefs.localEmail else emailInput.trim()
                        when {
                            cleanName.length < 2 -> {
                                formError = "Nama tampilan minimal 2 karakter."
                            }
                            cleanEmail.isNotEmpty() && !EMAIL_VALIDATION_REGEX.matches(cleanEmail) -> {
                                formError = "Format email tidak valid. Contoh: nama@email.com"
                            }
                            else -> {
                                onUpdateProfile(cleanName, cleanEmail, selectedGoal) { success ->
                                    if (success) {
                                        showEditProfileDialog = false
                                    }
                                }
                            }
                        }
                    },
                    modifier = Modifier.testTag("edit_profile_save_button")
                ) {
                    Text("Simpan", fontWeight = FontWeight.ExtraBold, color = DarkBurgundy)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showEditProfileDialog = false },
                    modifier = Modifier.testTag("edit_profile_cancel_button")
                ) {
                    Text("Batal", color = SoftBurgundy, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Logout Confirmation Dialog reassuring user that NO data/progress/streak is deleted
    if (showLogoutConfirmDialog) {
        AlertDialog(
            onDismissRequest = { if (!isLoggingOut) showLogoutConfirmDialog = false },
            modifier = Modifier.testTag("logout_confirm_dialog"),
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = "Keluar dari SALINGO?",
                    color = DarkBurgundy,
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (firebaseUser != null) {
                            "Kamu akan keluar dari sesi akun Google saat ini dan kembali ke halaman masuk."
                        } else {
                            "Kamu akan keluar dari sesi aktif saat ini dan kembali ke halaman selamat datang."
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CorrectGreenContainer.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, CorrectGreen.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = "Tenang: akun, riwayat belajar, streak harian, maupun progres levelmu TIDAK akan dihapus. Kamu dapat masuk kembali kapan saja.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CorrectGreen,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !isLoggingOut,
                    onClick = {
                        isLoggingOut = true
                        val wasGoogleUser = firebaseUser != null
                        if (wasGoogleUser) {
                            GoogleAuthHelper.signOut(
                                credentialManager = credentialManager,
                                scope = scope,
                                onSignOutComplete = {
                                    isLoggingOut = false
                                    showLogoutConfirmDialog = false
                                    onLogout(true)
                                }
                            )
                        } else {
                            isLoggingOut = false
                            showLogoutConfirmDialog = false
                            onLogout(false)
                        }
                    },
                    modifier = Modifier.testTag("logout_confirm_button")
                ) {
                    Text("Ya, Keluar", fontWeight = FontWeight.ExtraBold, color = DarkBurgundy)
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isLoggingOut,
                    onClick = { showLogoutConfirmDialog = false },
                    modifier = Modifier.testTag("logout_cancel_button")
                ) {
                    Text("Batal", color = SoftBurgundy, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun ProfileCompactMetricTile(
    label: String,
    value: String,
    accent: Color,
    container: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .let { if (onClick != null) it.clickable(onClick = onClick) else it },
        shape = RoundedCornerShape(18.dp),
        color = container,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = accent
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SettingsSectionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = DustyRose.copy(alpha = 0.55f),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = DarkBurgundy
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = SoftBurgundy, modifier = Modifier.size(21.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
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

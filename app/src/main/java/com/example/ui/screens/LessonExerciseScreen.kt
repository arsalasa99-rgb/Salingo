package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.audio_metadata.AudioAsset
import com.example.audio.audio_player.LocalLearningAudio
import com.example.audio.audio_player.LocalSalingoSfx
import com.example.data.model.CurriculumLevel
import com.example.data.model.ExerciseFormat
import com.example.data.model.ExerciseQuestion
import com.example.data.model.StreakInfo
import com.example.ui.components.LumiMascot
import com.example.ui.components.LumiMood
import com.example.ui.components.LumiSpeechBubble
import com.example.ui.components.SalingoPrimaryButton
import com.example.ui.components.SasakAudioControlCard
import com.example.ui.components.SectionHeaderTag
import com.example.ui.components.TenunMotifStrip
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.CorrectGreenContainer
import com.example.ui.theme.DarkBurgundy
import com.example.ui.theme.DarkText
import com.example.ui.theme.DustyRose
import com.example.ui.theme.IncorrectRed
import com.example.ui.theme.IncorrectRedContainer
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SageGreenDark
import com.example.ui.theme.SageGreenSoft
import com.example.ui.theme.SoftBurgundy
import com.example.ui.theme.TenunGold
import com.example.ui.theme.TenunGoldDark
import com.example.ui.theme.TenunGoldSoft
import com.example.ui.theme.WarmIvory

private enum class FeedbackState { NONE, CORRECT, INCORRECT }

@Composable
fun LessonExerciseScreen(
    level: CurriculumLevel,
    activePathwayId: String = level.pathwayId,
    currentStreak: StreakInfo,
    willCompleteUnit: Boolean = false,
    resolveExerciseAudio: (lessonId: String, highlightText: String, correctAnswer: String, vocabularyEntryId: String, pathwayId: String) -> AudioAsset? = { _, _, _, _, _ -> null },
    onQuestionEvaluated: (vocabularyEntryId: String, isCorrect: Boolean) -> Unit = { _, _ -> },
    onLessonFinished: (correctCount: Int, totalCount: Int) -> Unit,
    onExit: () -> Unit
) {
    val sfx = LocalSalingoSfx.current
    val learningAudio = LocalLearningAudio.current
    val questions = level.exercises
    var questionIndex by remember(level.id) { mutableIntStateOf(0) }
    var correctCount by remember(level.id) { mutableIntStateOf(0) }
    var isCompleted by remember(level.id) { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }

    // Per-question interactive state
    var selectedOption by remember(questionIndex) { mutableStateOf<String?>(null) }
    var translationInput by remember(questionIndex) { mutableStateOf("") }
    val selectedWordBankIndices = remember(questionIndex) { mutableStateListOf<Int>() }
    // Match Pairs state
    var selectedSasakPair by remember(questionIndex) { mutableStateOf<String?>(null) }
    val matchedSasakItems = remember(questionIndex) { mutableStateListOf<String>() }
    var pairMismatchNotice by remember(questionIndex) { mutableStateOf(false) }

    var feedbackState by remember(questionIndex) { mutableStateOf(FeedbackState.NONE) }

    // Stop learning audio when changing questions or leaving the lesson screen
    LaunchedEffect(questionIndex, isCompleted) {
        learningAudio?.stop()
    }
    DisposableEffect(Unit) {
        onDispose { learningAudio?.stop() }
    }

    BackHandler {
        if (isCompleted) {
            learningAudio?.stop()
            onExit()
        } else {
            showExitConfirm = true
        }
    }

    if (questions.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            LumiMascot(
                size = 152.dp,
                mood = LumiMood.THINKING,
                animateFloat = true,
                showGroundShadow = true,
                contentDescription = "LUMI memberi tahu materi sedang disiapkan"
            )
            Spacer(Modifier.height(18.dp))
            Text(
                text = "Belum ada latihan tervalidasi untuk level ini.",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = DarkBurgundy,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(18.dp))
            SalingoPrimaryButton(
                text = "Kembali",
                onClick = onExit,
                modifier = Modifier.widthIn(max = 280.dp)
            )
        }
        return
    }

    if (isCompleted) {
        LessonCompletionCelebrationScreen(
            levelTitle = level.title,
            levelNumber = level.levelNumber,
            correctCount = correctCount,
            totalCount = questions.size,
            streak = currentStreak,
            isUnitComplete = willCompleteUnit,
            onDone = {
                learningAudio?.stop()
                onExit()
            }
        )
        return
    }

    val currentQuestion = questions[questionIndex]
    val progressTarget = (questionIndex + if (feedbackState != FeedbackState.NONE) 1 else 0).toFloat() / questions.size.toFloat()
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "lesson_progress"
    )

    val canCheck: Boolean = when (currentQuestion.format) {
        ExerciseFormat.MULTIPLE_CHOICE,
        ExerciseFormat.FILL_IN_BLANK,
        ExerciseFormat.LISTENING -> selectedOption != null
        ExerciseFormat.WORD_BANK -> selectedWordBankIndices.isNotEmpty()
        ExerciseFormat.TRANSLATION -> translationInput.trim().isNotEmpty()
        ExerciseFormat.MATCH_PAIRS -> matchedSasakItems.size == currentQuestion.matchPairs.size
    }

    fun evaluateAnswer() {
        val isCorrect = when (currentQuestion.format) {
            ExerciseFormat.MULTIPLE_CHOICE,
            ExerciseFormat.FILL_IN_BLANK,
            ExerciseFormat.LISTENING ->
                selectedOption.orEmpty().trim().equals(currentQuestion.correctAnswer.trim(), ignoreCase = true)

            ExerciseFormat.WORD_BANK -> {
                val built = selectedWordBankIndices.joinToString(" ") { currentQuestion.wordBankTokens[it] }
                normalizeAnswer(built) == normalizeAnswer(currentQuestion.correctAnswer)
            }

            ExerciseFormat.TRANSLATION -> {
                val typed = normalizeAnswer(translationInput)
                val accepted = (listOf(currentQuestion.correctAnswer) + currentQuestion.acceptableAnswers)
                    .map { normalizeAnswer(it) }
                typed in accepted
            }

            ExerciseFormat.MATCH_PAIRS ->
                matchedSasakItems.size == currentQuestion.matchPairs.size
        }

        if (currentQuestion.vocabularyEntryId.isNotBlank()) {
            onQuestionEvaluated(currentQuestion.vocabularyEntryId, isCorrect)
        }

        if (isCorrect) {
            correctCount += 1
            feedbackState = FeedbackState.CORRECT
            sfx?.playCorrect()
        } else {
            feedbackState = FeedbackState.INCORRECT
            sfx?.playIncorrect()
        }
    }

    fun advanceOrFinish() {
        learningAudio?.stop()
        if (questionIndex < questions.lastIndex) {
            questionIndex += 1
        } else {
            isCompleted = true
            onLessonFinished(correctCount, questions.size)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .testTag("lesson_exercise_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .align(Alignment.Center)
        ) {
            // Top bar: Exit + Progress Bar + Counter
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { showExitConfirm = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("exercise_exit_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Keluar dari latihan",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .weight(1f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(50)),
                    color = SageGreen,
                    trackColor = DustyRose
                )

                Spacer(Modifier.width(12.dp))
                Text(
                    text = "${questionIndex + 1}/${questions.size}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = DarkBurgundy,
                    modifier = Modifier.padding(end = 6.dp)
                )
            }

            // Exercise body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeaderTag(
                        label = currentQuestion.format.label.uppercase(),
                        backgroundColor = TenunGoldSoft,
                        contentColor = DarkBurgundy
                    )
                    if (currentQuestion.isReviewItem) {
                        SectionHeaderTag(
                            label = "ULANGI KATA SULIT",
                            backgroundColor = DarkBurgundy,
                            contentColor = WarmIvory
                        )
                    } else if (currentQuestion.registerLabel.isNotBlank()) {
                        SectionHeaderTag(
                            label = currentQuestion.registerLabel,
                            backgroundColor = SageGreenSoft,
                            contentColor = SageGreenDark
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))

                Text(
                    text = currentQuestion.prompt,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(Modifier.height(18.dp))

                val questionAudio = resolveExerciseAudio(
                    level.id,
                    currentQuestion.highlightText,
                    currentQuestion.correctAnswer,
                    currentQuestion.vocabularyEntryId,
                    activePathwayId
                )

                when (currentQuestion.format) {
                    ExerciseFormat.MULTIPLE_CHOICE -> {
                        HighlightPromptCard(
                            text = currentQuestion.highlightText,
                            phoneticHint = currentQuestion.phoneticHint,
                            audioAsset = questionAudio
                        )
                        Spacer(Modifier.height(18.dp))
                        OptionListSelector(
                            options = currentQuestion.options,
                            selectedOption = selectedOption,
                            correctAnswer = currentQuestion.correctAnswer,
                            feedbackState = feedbackState,
                            enabled = feedbackState == FeedbackState.NONE,
                            onSelect = {
                                sfx?.playOptionSelect()
                                selectedOption = it
                            }
                        )
                    }

                    ExerciseFormat.FILL_IN_BLANK -> {
                        val previewSentence = if (selectedOption != null) {
                            currentQuestion.highlightText.replace("_____", "[ ${selectedOption} ]")
                        } else {
                            currentQuestion.highlightText
                        }
                        HighlightPromptCard(
                            text = previewSentence,
                            phoneticHint = "",
                            audioAsset = questionAudio
                        )
                        Spacer(Modifier.height(18.dp))
                        OptionListSelector(
                            options = currentQuestion.options,
                            selectedOption = selectedOption,
                            correctAnswer = currentQuestion.correctAnswer,
                            feedbackState = feedbackState,
                            enabled = feedbackState == FeedbackState.NONE,
                            onSelect = {
                                sfx?.playOptionSelect()
                                selectedOption = it
                            }
                        )
                    }

                    ExerciseFormat.LISTENING -> {
                        ListeningExerciseCard(
                            question = currentQuestion,
                            audioAsset = questionAudio
                        )
                        Spacer(Modifier.height(18.dp))
                        OptionListSelector(
                            options = currentQuestion.options,
                            selectedOption = selectedOption,
                            correctAnswer = currentQuestion.correctAnswer,
                            feedbackState = feedbackState,
                            enabled = feedbackState == FeedbackState.NONE,
                            onSelect = {
                                sfx?.playOptionSelect()
                                selectedOption = it
                            }
                        )
                    }

                    ExerciseFormat.TRANSLATION -> {
                        HighlightPromptCard(
                            text = currentQuestion.highlightText,
                            phoneticHint = currentQuestion.phoneticHint,
                            audioAsset = questionAudio
                        )
                        Spacer(Modifier.height(18.dp))
                        OutlinedTextField(
                            value = translationInput,
                            onValueChange = { if (feedbackState == FeedbackState.NONE) translationInput = it },
                            label = { Text("Ketik jawabanmu di sini") },
                            placeholder = { Text("Contoh: sugeng rauh / terima kasih") },
                            enabled = feedbackState == FeedbackState.NONE,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("translation_input_field")
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Catatan ejaan: tanda glotal 'q' (misalnya tabeq, inaq, aiq) mengikuti ejaan Kamus Sasak–Indonesia.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    ExerciseFormat.WORD_BANK -> {
                        HighlightPromptCard(
                            text = "\"${currentQuestion.highlightText}\"",
                            phoneticHint = "",
                            audioAsset = questionAudio
                        )
                        Spacer(Modifier.height(16.dp))
                        WordBankBuilder(
                            tokens = currentQuestion.wordBankTokens,
                            selectedIndices = selectedWordBankIndices,
                            enabled = feedbackState == FeedbackState.NONE,
                            onTokenTap = { idx ->
                                sfx?.playOptionSelect()
                                if (idx in selectedWordBankIndices) {
                                    selectedWordBankIndices.remove(idx)
                                } else {
                                    selectedWordBankIndices.add(idx)
                                }
                            }
                        )
                    }

                    ExerciseFormat.MATCH_PAIRS -> {
                        MatchPairsBoard(
                            question = currentQuestion,
                            selectedSasak = selectedSasakPair,
                            matchedSasak = matchedSasakItems,
                            mismatchNotice = pairMismatchNotice,
                            enabled = feedbackState == FeedbackState.NONE,
                            onSelectSasak = { s ->
                                if (s !in matchedSasakItems) {
                                    sfx?.playOptionSelect()
                                    selectedSasakPair = s
                                    pairMismatchNotice = false
                                }
                            },
                            onSelectIndo = { indo ->
                                val activeSasak = selectedSasakPair ?: return@MatchPairsBoard
                                val match = currentQuestion.matchPairs.firstOrNull {
                                    it.sasak == activeSasak && it.indonesian == indo
                                }
                                if (match != null) {
                                    sfx?.playCorrect()
                                    matchedSasakItems.add(activeSasak)
                                    selectedSasakPair = null
                                    pairMismatchNotice = false
                                } else {
                                    sfx?.playIncorrect()
                                    pairMismatchNotice = true
                                }
                            }
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))
            }

            // Bottom Action / Feedback Banner
            if (feedbackState == FeedbackState.NONE) {
                Surface(
                    tonalElevation = 3.dp,
                    shadowElevation = 6.dp,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                    ) {
                        SalingoPrimaryButton(
                            text = "Periksa",
                            onClick = { evaluateAnswer() },
                            enabled = canCheck,
                            playClickSound = false,
                            testTag = "check_answer_button",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else {
                AnimatedVisibility(
                    visible = true,
                    enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn()
                ) {
                    val isCorrect = feedbackState == FeedbackState.CORRECT
                    Surface(
                        color = if (isCorrect) CorrectGreenContainer else IncorrectRedContainer,
                        tonalElevation = 4.dp,
                        shadowElevation = 8.dp,
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("exercise_feedback_banner")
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
                                    size = 74.dp,
                                    mood = if (isCorrect) LumiMood.CELEBRATING else LumiMood.CONCERNED_FRIENDLY,
                                    animatePopIn = true,
                                    animateFloat = isCorrect,
                                    contentDescription = if (isCorrect) {
                                        "LUMI merayakan jawaban tepat"
                                    } else {
                                        "LUMI menyemangati untuk terus belajar"
                                    }
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(max = 180.dp)
                                        .verticalScroll(rememberScrollState())
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = if (isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.Info,
                                            contentDescription = null,
                                            tint = if (isCorrect) CorrectGreen else IncorrectRed,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (isCorrect) "Tepat sekali! Solah gati!" else "Jangan menyerah! Yuk lihat:",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isCorrect) CorrectGreen else IncorrectRed
                                        )
                                    }
                                    if (!isCorrect && currentQuestion.correctAnswer.isNotBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "Jawaban tepat: ${currentQuestion.correctAnswer}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = DarkBurgundy
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = currentQuestion.explanation,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = DarkText
                                    )
                                    if (currentQuestion.sourceNote.isNotBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "Rujukan: ${currentQuestion.sourceNote}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SoftBurgundy
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            SalingoPrimaryButton(
                                text = if (questionIndex == questions.lastIndex) "Selesaikan Pelajaran" else "Lanjutkan",
                                onClick = { advanceOrFinish() },
                                containerColor = if (isCorrect) CorrectGreen else IncorrectRed,
                                shadowColor = if (isCorrect) Color(0xFF1F5835) else Color(0xFF7D1B2B),
                                contentColor = Color.White,
                                testTag = "continue_after_feedback_button",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            containerColor = WarmIvory,
            title = {
                Text("Keluar dari sesi belajar?", color = DarkBurgundy, fontWeight = FontWeight.ExtraBold)
            },
            text = {
                Text("Progres pertanyaan pada sesi ini belum disimpan jika kamu keluar sekarang.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitConfirm = false
                        learningAudio?.stop()
                        onExit()
                    },
                    modifier = Modifier.testTag("confirm_exit_exercise_button")
                ) {
                    Text("Keluar", color = IncorrectRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirm = false }) {
                    Text("Lanjut Belajar", color = DarkBurgundy, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun HighlightPromptCard(
    text: String,
    phoneticHint: String,
    audioAsset: AudioAsset? = null
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.5.dp, TenunGold.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = DarkBurgundy,
                textAlign = TextAlign.Center
            )
            if (phoneticHint.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.RecordVoiceOver,
                        contentDescription = null,
                        tint = SoftBurgundy,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = phoneticHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftBurgundy,
                        textAlign = TextAlign.Center
                    )
                }
            }
            if (audioAsset != null) {
                Spacer(Modifier.height(14.dp))
                SasakAudioControlCard(asset = audioAsset)
            }
        }
    }
}

@Composable
private fun ListeningExerciseCard(
    question: ExerciseQuestion,
    audioAsset: AudioAsset?
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = DarkBurgundy,
        border = BorderStroke(2.dp, TenunGold)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = CircleShape,
                color = TenunGold,
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (audioAsset != null) Icons.Rounded.Headphones else Icons.Rounded.RecordVoiceOver,
                        contentDescription = "Panduan menyimak Bahasa Sasak",
                        tint = DarkBurgundy,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = question.highlightText,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = WarmIvory,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Pelafalan: ${question.phoneticHint}",
                style = MaterialTheme.typography.bodyMedium,
                color = TenunGold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(12.dp))
            if (audioAsset != null) {
                SasakAudioControlCard(
                    asset = audioAsset,
                    darkSurface = true
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SoftBurgundy
                ) {
                    Text(
                        text = "Rekaman pelafalan asli belum diunggah untuk soal ini — gunakan panduan pelafalan di atas.",
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmIvory.copy(alpha = 0.92f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun OptionListSelector(
    options: List<String>,
    selectedOption: String?,
    correctAnswer: String,
    feedbackState: FeedbackState,
    enabled: Boolean,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        options.forEachIndexed { idx, option ->
            val isSelected = selectedOption == option
            val isCorrectOption = option.trim().equals(correctAnswer.trim(), ignoreCase = true)
            val showCorrectHighlight = feedbackState != FeedbackState.NONE && isCorrectOption
            val showWrongHighlight = feedbackState == FeedbackState.INCORRECT && isSelected && !isCorrectOption

            val optionScale by animateFloatAsState(
                targetValue = when {
                    showCorrectHighlight -> 1.02f
                    isSelected -> 1.01f
                    else -> 1f
                },
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "option_scale_$idx"
            )

            val containerColor = when {
                showCorrectHighlight -> CorrectGreenContainer
                showWrongHighlight -> IncorrectRedContainer
                isSelected -> TenunGoldSoft
                else -> MaterialTheme.colorScheme.surfaceContainerLowest
            }
            val borderColor = when {
                showCorrectHighlight -> CorrectGreen
                showWrongHighlight -> IncorrectRed
                isSelected -> DarkBurgundy
                else -> MaterialTheme.colorScheme.outlineVariant
            }
            val badgeBg = when {
                showCorrectHighlight -> CorrectGreen
                showWrongHighlight -> IncorrectRed
                isSelected -> DarkBurgundy
                else -> DustyRose
            }
            val badgeFg = if (showCorrectHighlight || showWrongHighlight || isSelected) WarmIvory else DarkBurgundy

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .scale(optionScale)
                    .defaultMinSize(minHeight = 56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(enabled = enabled) { onSelect(option) }
                    .testTag("exercise_option_$idx"),
                shape = RoundedCornerShape(16.dp),
                color = containerColor,
                border = BorderStroke(
                    width = if (isSelected || showCorrectHighlight || showWrongHighlight) 2.5.dp else 1.2.dp,
                    color = borderColor
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = badgeBg,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${idx + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = badgeFg
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Text(
                        text = option,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (isSelected || showCorrectHighlight) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordBankBuilder(
    tokens: List<String>,
    selectedIndices: List<Int>,
    enabled: Boolean,
    onTokenTap: (Int) -> Unit
) {
    // Sentence assembly box
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 96.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
    ) {
        if (selectedIndices.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Ketuk kata-kata di bawah untuk menyusun kalimat Sasak",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            FlowRow(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                selectedIndices.forEach { idx ->
                    Surface(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = enabled) { onTokenTap(idx) },
                        shape = RoundedCornerShape(12.dp),
                        color = DarkBurgundy
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tokens[idx],
                                style = MaterialTheme.typography.titleSmall,
                                color = WarmIvory,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    Spacer(Modifier.height(18.dp))

    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        tokens.forEachIndexed { idx, token ->
            val used = idx in selectedIndices
            Surface(
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(enabled = enabled && !used) { onTokenTap(idx) }
                    .testTag("word_bank_token_$idx"),
                shape = RoundedCornerShape(14.dp),
                color = if (used) DustyRose.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.5.dp, if (used) DustyRose else TenunGoldDark.copy(alpha = 0.7f))
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = token,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (used) Color.Transparent else DarkBurgundy
                    )
                }
            }
        }
    }
}

@Composable
private fun MatchPairsBoard(
    question: ExerciseQuestion,
    selectedSasak: String?,
    matchedSasak: List<String>,
    mismatchNotice: Boolean,
    enabled: Boolean,
    onSelectSasak: (String) -> Unit,
    onSelectIndo: (String) -> Unit
) {
    val shuffledIndo = remember(question.id) {
        question.matchPairs.map { it.indonesian }.sortedBy { "${question.id}_$it".hashCode() }
    }
    val matchedIndos = remember(matchedSasak.toList(), question) {
        question.matchPairs.filter { it.sasak in matchedSasak }.map { it.indonesian }.toSet()
    }

    if (mismatchNotice) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = IncorrectRedContainer,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
        ) {
            Text(
                text = "Pasangan belum cocok. Coba pilih arti yang tepat untuk '$selectedSasak'.",
                style = MaterialTheme.typography.bodySmall,
                color = IncorrectRed,
                modifier = Modifier.padding(10.dp)
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left column: Sasak words
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Bahasa Sasak", style = MaterialTheme.typography.labelMedium, color = SoftBurgundy)
            question.matchPairs.forEachIndexed { idx, pair ->
                val isMatched = pair.sasak in matchedSasak
                val isPicked = selectedSasak == pair.sasak
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = enabled && !isMatched) { onSelectSasak(pair.sasak) }
                        .testTag("match_sasak_$idx"),
                    shape = RoundedCornerShape(14.dp),
                    color = when {
                        isMatched -> SageGreenSoft
                        isPicked -> TenunGoldSoft
                        else -> MaterialTheme.colorScheme.surfaceContainerLowest
                    },
                    border = BorderStroke(
                        width = if (isPicked || isMatched) 2.dp else 1.dp,
                        color = when {
                            isMatched -> SageGreenDark
                            isPicked -> DarkBurgundy
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }
                    )
                ) {
                    Box(
                        modifier = Modifier.padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = pair.sasak,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isMatched) SageGreenDark else DarkBurgundy,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Right column: Indonesian meanings
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Bahasa Indonesia", style = MaterialTheme.typography.labelMedium, color = SoftBurgundy)
            shuffledIndo.forEachIndexed { idx, indo ->
                val isMatched = indo in matchedIndos
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = enabled && !isMatched && selectedSasak != null) {
                            onSelectIndo(indo)
                        }
                        .testTag("match_indo_$idx"),
                    shape = RoundedCornerShape(14.dp),
                    color = if (isMatched) SageGreenSoft else MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(
                        width = if (isMatched) 2.dp else 1.dp,
                        color = if (isMatched) SageGreenDark else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Box(
                        modifier = Modifier.padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = indo,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isMatched) SageGreenDark else MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LessonCompletionCelebrationScreen(
    levelTitle: String,
    levelNumber: Int,
    correctCount: Int,
    totalCount: Int,
    streak: StreakInfo,
    isUnitComplete: Boolean,
    onDone: () -> Unit
) {
    val sfx = LocalSalingoSfx.current
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        revealed = true
        if (isUnitComplete) {
            sfx?.playUnitComplete()
        } else {
            sfx?.playLessonComplete()
        }
    }

    val accuracy = if (totalCount == 0) 100 else ((correctCount * 100) / totalCount)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmIvory)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("lesson_completion_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TenunMotifStrip(
            modifier = Modifier.padding(top = 12.dp),
            color = TenunGold.copy(alpha = 0.55f),
            height = 14.dp
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AnimatedVisibility(
                visible = revealed,
                enter = scaleIn(
                    initialScale = 0.72f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                ) + fadeIn()
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    LumiSpeechBubble(
                        text = if (isUnitComplete) {
                            "Solah gati! Seluruh unit ini berhasil kamu tuntaskan!"
                        } else {
                            "Solah gati! Kamu berhasil menuntaskan Level $levelNumber!"
                        },
                        modifier = Modifier.widthIn(max = 340.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    LumiMascot(
                        size = 188.dp,
                        mood = if (isUnitComplete) LumiMood.UNIT_COMPLETE else LumiMood.CELEBRATING,
                        animatePopIn = true,
                        animateFloat = true,
                        showGroundShadow = true,
                        contentDescription = "LUMI merayakan kelulusan pelajaran"
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            SectionHeaderTag(
                label = if (isUnitComplete) "UNIT TUNTAS • LEVEL $levelNumber SELESAI" else "LEVEL $levelNumber SELESAI",
                backgroundColor = CorrectGreenContainer,
                contentColor = CorrectGreen
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Luar Biasa! Tampi Asih!",
                style = MaterialTheme.typography.displayMedium,
                color = DarkBurgundy,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = levelTitle,
                style = MaterialTheme.typography.titleMedium,
                color = SoftBurgundy,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CompletionStatCard(
                    title = "Ketepatan",
                    value = "$accuracy%",
                    subtitle = "$correctCount dari $totalCount tepat",
                    accentColor = SageGreenDark,
                    modifier = Modifier.weight(1f)
                )
                CompletionStatCard(
                    title = "Streak Harian",
                    value = "${streak.currentStreak.coerceAtLeast(1)} hari",
                    subtitle = "Terpanjang: ${maxOf(streak.longestStreak, 1)} hari",
                    accentColor = TenunGoldDark,
                    showFlame = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(12.dp))
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            SalingoPrimaryButton(
                text = "Kembali ke Jalur Belajar",
                onClick = onDone,
                testTag = "lesson_complete_done_button",
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun CompletionStatCard(
    title: String,
    value: String,
    subtitle: String,
    accentColor: Color,
    showFlame: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = SoftBurgundy)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (showFlame) {
                    Image(
                        painter = painterResource(id = R.drawable.img_streak_3d_flame),
                        contentDescription = "Ikon api streak 3D",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = accentColor
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = DarkText.copy(alpha = 0.7f))
        }
    }
}

private fun normalizeAnswer(raw: String): String {
    return raw.trim()
        .lowercase()
        .replace(Regex("[.,?!\"']"), "")
        .replace(Regex("\\s+"), " ")
}

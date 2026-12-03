package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.audio.audio_assets.AudioFileStorageManager
import com.example.audio.audio_player.LocalLearningAudio
import com.example.audio.audio_player.LocalSalingoSfx
import com.example.audio.audio_player.SalingoLearningAudioPlayer
import com.example.audio.audio_player.SalingoSoundEffectsPlayer
import com.example.audio.audio_repository.AudioRepository
import com.example.data.linguistic.SasakLinguisticCatalog
import com.example.data.local.BigDictionaryDatabase
import com.example.data.local.SalingoDatabase
import com.example.data.local.UserPreferencesStore
import com.example.data.remote.FirestoreSyncRepository
import com.example.data.remote.GoogleAuthHelper
import com.example.data.repository.SalingoRepository
import com.example.ui.SalingoViewModel
import com.example.ui.screens.AudioManagementScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DictionaryScreen
import com.example.ui.screens.GuidebookScreen
import com.example.ui.screens.LanguageSelectionScreen
import com.example.ui.screens.LearningPathScreen
import com.example.ui.screens.LessonExerciseScreen
import com.example.ui.screens.OnboardingFlowScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SplashScreenOne
import com.example.ui.screens.SplashScreenTwo
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.DarkBurgundy
import com.example.ui.theme.SalingoTheme
import com.example.ui.theme.TenunGoldSoft
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

object SalingoRoutes {
    const val SPLASH_1 = "splash_1"
    const val SPLASH_2 = "splash_2"
    const val WELCOME = "welcome"
    const val ONBOARDING = "onboarding"
    const val AUTH = "auth/{startInLogin}"
    const val LANGUAGE_SELECTION = "language_selection"
    const val TAB_LEARN = "tab_learn"
    const val TAB_DICTIONARY = "tab_dictionary"
    const val TAB_PROFILE = "tab_profile"
    const val GUIDEBOOK = "guidebook/{unitId}"
    const val LESSON = "lesson/{levelId}"
    const val AUDIO_MANAGEMENT = "audio_management"

    fun auth(startInLogin: Boolean = false) = "auth/$startInLogin"
    fun guidebook(unitId: String) = "guidebook/$unitId"
    fun lesson(levelId: String) = "lesson/$levelId"
}

private data class BottomTabItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SalingoAppRoot()
        }
    }
}

@Composable
fun SalingoAppRoot() {
    val viewModel: SalingoViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = SalingoDatabase.getInstance(app)
                val bigDictDb = BigDictionaryDatabase.getInstance(app)
                val prefsStore = UserPreferencesStore(app)
                val firestoreSync = try {
                    FirestoreSyncRepository(app)
                } catch (_: Exception) {
                    null
                }
                val repository = SalingoRepository(
                    progressDao = db.pathwayProgressDao(),
                    historyDao = db.learningHistoryDao(),
                    dictionaryDao = db.dictionaryDao(),
                    masteryDao = db.vocabularyMasteryDao(),
                    bigDictionaryDb = bigDictDb,
                    prefsStore = prefsStore,
                    firestoreSync = firestoreSync
                )
                val audioStorage = AudioFileStorageManager(app)
                val audioRepository = AudioRepository(
                    audioDao = db.audioAssetDao(),
                    dictionaryDao = db.dictionaryDao(),
                    storageManager = audioStorage
                )
                SalingoViewModel(repository, audioRepository)
            }
        }
    )

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val sfxPlayer = remember(context) { SalingoSoundEffectsPlayer(context) }
    val learningAudioPlayer = remember(context) { SalingoLearningAudioPlayer(context) }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val learningAudioState by learningAudioPlayer.playbackState.collectAsStateWithLifecycle()
    val firebaseUser by remember {
        GoogleAuthHelper.authStateFlow(Firebase.auth)
    }.collectAsStateWithLifecycle(initialValue = try { Firebase.auth.currentUser } catch (_: Exception) { null })

    // Keep audio settings synchronized across both engines
    LaunchedEffect(uiState.prefs.audioSettings) {
        sfxPlayer.updateSettings(uiState.prefs.audioSettings)
        learningAudioPlayer.updateSettings(uiState.prefs.audioSettings)
    }

    // Stop learning audio when app moves to background and release engines on dispose
    DisposableEffect(lifecycleOwner, sfxPlayer, learningAudioPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                learningAudioPlayer.stop()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            learningAudioPlayer.release()
            sfxPlayer.release()
        }
    }

    // Sync local progress when an authenticated Google user is present
    LaunchedEffect(firebaseUser?.uid) {
        val user = firebaseUser
        if (user != null && uiState.isPrefsLoaded && uiState.prefs.hasCompletedOnboarding) {
            viewModel.onGoogleAuthenticated(user.uid, user.displayName, user.email)
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(uiState.statusBannerMessage) {
        val msg = uiState.statusBannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissBanner()
        }
    }

    LaunchedEffect(learningAudioState.errorMessage) {
        val err = learningAudioState.errorMessage
        if (!err.isNullOrBlank()) {
            snackbarHostState.showSnackbar(err)
            learningAudioPlayer.clearError()
        }
    }

    CompositionLocalProvider(
        LocalSalingoSfx provides sfxPlayer,
        LocalLearningAudio provides learningAudioPlayer
    ) {
        SalingoTheme(darkTheme = uiState.prefs.darkModeEnabled) {
            val navController = rememberNavController()
            val backStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = backStackEntry?.destination?.route

            // Ensure no learning audio bleeds across screen transitions
            LaunchedEffect(currentRoute) {
                learningAudioPlayer.stop()
            }

            val tabs = remember {
                listOf(
                    BottomTabItem(
                        route = SalingoRoutes.TAB_LEARN,
                        labelRes = R.string.nav_learn,
                        selectedIcon = Icons.Rounded.Route,
                        unselectedIcon = Icons.Outlined.Route,
                        testTag = "nav_tab_learn"
                    ),
                    BottomTabItem(
                        route = SalingoRoutes.TAB_DICTIONARY,
                        labelRes = R.string.nav_dictionary,
                        selectedIcon = Icons.Rounded.Book,
                        unselectedIcon = Icons.Outlined.Book,
                        testTag = "nav_tab_dictionary"
                    ),
                    BottomTabItem(
                        route = SalingoRoutes.TAB_PROFILE,
                        labelRes = R.string.nav_profile,
                        selectedIcon = Icons.Rounded.Person,
                        unselectedIcon = Icons.Outlined.Person,
                        testTag = "nav_tab_profile"
                    )
                )
            }

            val showMainNav = currentRoute in setOf(
                SalingoRoutes.TAB_LEARN,
                SalingoRoutes.TAB_DICTIONARY,
                SalingoRoutes.TAB_PROFILE
            )

            val navigateToTab: (String) -> Unit = { route ->
                if (currentRoute != route) {
                    sfxPlayer.playSheetToggle()
                }
                navController.navigate(route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = showMainNav && maxWidth >= 720.dp

            Scaffold(
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (showMainNav && !useNavRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 4.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            tabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(tab.labelRes),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = DarkBurgundy,
                                        selectedTextColor = DarkBurgundy,
                                        indicatorColor = TenunGoldSoft,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            tabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = DarkBurgundy,
                                        selectedTextColor = DarkBurgundy,
                                        indicatorColor = TenunGoldSoft
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        NavHost(
                            navController = navController,
                            startDestination = SalingoRoutes.SPLASH_1,
                            enterTransition = {
                                slideInHorizontally(tween(260)) { it / 5 } + fadeIn(tween(240))
                            },
                            exitTransition = {
                                fadeOut(tween(180))
                            },
                            popEnterTransition = {
                                slideInHorizontally(tween(260)) { -it / 5 } + fadeIn(tween(240))
                            },
                            popExitTransition = {
                                slideOutHorizontally(tween(220)) { it / 5 } + fadeOut(tween(180))
                            }
                        ) {
                            composable(
                                route = SalingoRoutes.SPLASH_1,
                                enterTransition = { fadeIn(tween(220)) },
                                exitTransition = { fadeOut(tween(260)) }
                            ) {
                                val isReturning = uiState.isPrefsLoaded &&
                                    !uiState.prefs.isSignedOutSession &&
                                    uiState.prefs.hasCompletedOnboarding &&
                                    uiState.prefs.hasSelectedPathway

                                SplashScreenOne(
                                    isReturningUser = isReturning,
                                    onFinished = {
                                        val nextRoute = when {
                                            uiState.prefs.isSignedOutSession ->
                                                SalingoRoutes.WELCOME
                                            uiState.prefs.hasCompletedOnboarding && uiState.prefs.hasSelectedPathway ->
                                                SalingoRoutes.TAB_LEARN
                                            uiState.prefs.hasCompletedOnboarding ->
                                                SalingoRoutes.LANGUAGE_SELECTION
                                            else ->
                                                SalingoRoutes.SPLASH_2
                                        }
                                        navController.navigate(nextRoute) {
                                            popUpTo(SalingoRoutes.SPLASH_1) { inclusive = true }
                                        }
                                    }
                                )
                            }

                            composable(
                                route = SalingoRoutes.SPLASH_2,
                                enterTransition = { fadeIn(tween(300)) },
                                exitTransition = { fadeOut(tween(220)) }
                            ) {
                                SplashScreenTwo(
                                    onContinue = {
                                        navController.navigate(SalingoRoutes.WELCOME) {
                                            popUpTo(SalingoRoutes.SPLASH_2) { inclusive = true }
                                        }
                                    }
                                )
                            }

                            composable(SalingoRoutes.WELCOME) {
                                WelcomeScreen(
                                    onStartOnboarding = {
                                        navController.navigate(SalingoRoutes.ONBOARDING)
                                    },
                                    onExistingAccount = {
                                        navController.navigate(SalingoRoutes.auth(startInLogin = true))
                                    }
                                )
                            }

                            composable(SalingoRoutes.ONBOARDING) {
                                OnboardingFlowScreen(
                                    onBackToWelcome = { navController.popBackStack() },
                                    onContinueToAuth = {
                                        navController.navigate(SalingoRoutes.auth(startInLogin = false))
                                    }
                                )
                            }

                            composable(
                                route = SalingoRoutes.AUTH,
                                arguments = listOf(navArgument("startInLogin") { type = NavType.BoolType })
                            ) { entry ->
                                val startInLogin = entry.arguments?.getBoolean("startInLogin") ?: false
                                val postAuthDestination = if (uiState.prefs.hasSelectedPathway) {
                                    SalingoRoutes.TAB_LEARN
                                } else {
                                    SalingoRoutes.LANGUAGE_SELECTION
                                }
                                AuthScreen(
                                    startInLoginMode = startInLogin,
                                    onBack = { navController.popBackStack() },
                                    onGoogleAuthSuccess = { user ->
                                        viewModel.onGoogleAuthenticated(user.uid, user.displayName, user.email)
                                        navController.navigate(postAuthDestination) {
                                            popUpTo(SalingoRoutes.WELCOME) { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    },
                                    onLocalProfileContinue = { name, email ->
                                        viewModel.completeOnboarding(
                                            displayName = name,
                                            localEmail = email,
                                            isGuest = false
                                        )
                                        navController.navigate(postAuthDestination) {
                                            popUpTo(SalingoRoutes.WELCOME) { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    },
                                    onContinueAsGuest = {
                                        val preservedName = uiState.prefs.displayName.ifBlank { "Pembelajar Sasak" }
                                        viewModel.completeOnboarding(
                                            displayName = preservedName,
                                            isGuest = true
                                        )
                                        navController.navigate(postAuthDestination) {
                                            popUpTo(SalingoRoutes.WELCOME) { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    }
                                )
                            }

                            composable(SalingoRoutes.LANGUAGE_SELECTION) {
                                val canGoBack = navController.previousBackStackEntry != null
                                LanguageSelectionScreen(
                                    currentActivePathwayId = uiState.activePathway.id,
                                    allProgress = uiState.allProgress,
                                    canNavigateBack = canGoBack,
                                    corpusCountsByPathway = uiState.dictionaryStats.learningCountByPathway,
                                    unmappedEntriesCount = uiState.dictionaryStats.unmappedEntries,
                                    resolvePathwayAudio = viewModel::findAudioForPathway,
                                    onNavigateBack = { navController.popBackStack() },
                                    onConfirmPathway = { pathwayId ->
                                        viewModel.selectPathway(pathwayId)
                                        navController.navigate(SalingoRoutes.TAB_LEARN) {
                                            popUpTo(SalingoRoutes.LANGUAGE_SELECTION) { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    }
                                )
                            }

                            composable(
                                route = SalingoRoutes.TAB_LEARN,
                                enterTransition = { fadeIn(tween(200)) },
                                exitTransition = { fadeOut(tween(150)) }
                            ) {
                                LearningPathScreen(
                                    activePathway = uiState.activePathway,
                                    sections = uiState.sections,
                                    progress = uiState.activeProgress,
                                    streak = uiState.prefs.streak,
                                    recentHistory = uiState.recentHistory,
                                    onSwitchPathwayClick = {
                                        navController.navigate(SalingoRoutes.LANGUAGE_SELECTION)
                                    },
                                    onOpenGuidebook = { unitId ->
                                        navController.navigate(SalingoRoutes.guidebook(unitId))
                                    },
                                    onStartLevel = { levelId ->
                                        navController.navigate(SalingoRoutes.lesson(levelId))
                                    },
                                    onOpenProfileStreak = {
                                        navigateToTab(SalingoRoutes.TAB_PROFILE)
                                    }
                                )
                            }

                            composable(
                                route = SalingoRoutes.TAB_DICTIONARY,
                                enterTransition = { fadeIn(tween(200)) },
                                exitTransition = { fadeOut(tween(150)) }
                            ) {
                                DictionaryScreen(
                                    searchResult = uiState.dictionarySearchResult,
                                    stats = uiState.dictionaryStats,
                                    filter = uiState.dictionaryFilter,
                                    isLoading = uiState.isDictionaryLoading,
                                    resolveAudio = { dictEntry ->
                                        viewModel.findAudioForVocabulary(
                                            entry = dictEntry,
                                            pathwayId = uiState.dictionaryFilter.selectedPathwayId
                                        )
                                    },
                                    onQueryChange = viewModel::updateSearchQuery,
                                    onDirectionChange = viewModel::updateSearchDirection,
                                    onPathwayFilterChange = viewModel::updatePathwayFilter,
                                    onToggleUnmapped = viewModel::toggleUnmappedFilter,
                                    onRegisterFilterChange = viewModel::updateRegisterFilter,
                                    onPosFilterChange = viewModel::updatePosFilter,
                                    onSourceFilterChange = viewModel::updateSourceFilter,
                                    onValidationFilterChange = viewModel::updateValidationFilter,
                                    onToggleOnlyWithAudio = viewModel::toggleOnlyWithAudioFilter,
                                    onLoadMore = viewModel::loadMoreDictionaryEntries,
                                    onClearFilters = viewModel::clearDictionaryFilters,
                                    onImportData = viewModel::importDictionaryData
                                )
                            }

                            composable(
                                route = SalingoRoutes.TAB_PROFILE,
                                enterTransition = { fadeIn(tween(200)) },
                                exitTransition = { fadeOut(tween(150)) }
                            ) {
                                val verifiedAudioCount = remember(uiState.audioAssets) {
                                    uiState.audioAssets.count { it.isVerifiedNative && viewModel.isAudioPlayable(it) }
                                }
                                ProfileScreen(
                                    prefs = uiState.prefs,
                                    firebaseUser = firebaseUser,
                                    allProgress = uiState.allProgress,
                                    recentHistory = uiState.recentHistory,
                                    savedAudioCount = uiState.audioAssets.size,
                                    verifiedAudioCount = verifiedAudioCount,
                                    onUpdateProfile = viewModel::updateProfile,
                                    onSelectPathway = { pid ->
                                        viewModel.selectPathway(pid)
                                        navigateToTab(SalingoRoutes.TAB_LEARN)
                                    },
                                    onOpenLanguageSelection = {
                                        navController.navigate(SalingoRoutes.LANGUAGE_SELECTION)
                                    },
                                    onStartLearning = {
                                        navigateToTab(SalingoRoutes.TAB_LEARN)
                                    },
                                    onToggleDarkMode = viewModel::setDarkMode,
                                    onToggleSoundEffects = viewModel::setSoundEffectsEnabled,
                                    onToggleLearningAudio = viewModel::setLearningAudioEnabled,
                                    onToggleVibration = viewModel::setVibrationFeedbackEnabled,
                                    onOpenAudioManagement = {
                                        navController.navigate(SalingoRoutes.AUDIO_MANAGEMENT)
                                    },
                                    onGoogleAuthSuccess = { user ->
                                        viewModel.onGoogleAuthenticated(user.uid, user.displayName, user.email)
                                    },
                                    onLogout = { isGoogleUser ->
                                        viewModel.logoutSession(isGoogleUser)
                                        navController.navigate(SalingoRoutes.WELCOME) {
                                            popUpTo(navController.graph.id) { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    }
                                )
                            }

                            composable(SalingoRoutes.AUDIO_MANAGEMENT) {
                                val validatedLevels = remember(uiState.sections) {
                                    uiState.sections
                                        .flatMap { it.units }
                                        .flatMap { it.levels }
                                        .filter { it.isContentValidated }
                                }
                                AudioManagementScreen(
                                    savedAssets = uiState.audioAssets,
                                    dictionaryEntries = uiState.activePathwayVocabById.values.toList(),
                                    validatedLevels = validatedLevels,
                                    isFilePlayable = viewModel::isAudioPlayable,
                                    onSaveNewAudio = viewModel::saveNewAudioAsset,
                                    onUpdateAudio = viewModel::updateExistingAudioAsset,
                                    onDeleteAudio = viewModel::deleteAudioAsset,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(
                                route = SalingoRoutes.GUIDEBOOK,
                                arguments = listOf(navArgument("unitId") { type = NavType.StringType })
                            ) { entry ->
                                val unitId = entry.arguments?.getString("unitId").orEmpty()
                                val unit = viewModel.findUnitById(unitId)
                                if (unit != null) {
                                    val vocab = unit.vocabularyEntryIds.mapNotNull { id ->
                                        uiState.activePathwayVocabById[id]
                                            ?: uiState.allDictionaryEntries.firstOrNull { it.entryId == id }
                                            ?: SasakLinguisticCatalog.entryById[id]
                                    }
                                    GuidebookScreen(
                                        unit = unit,
                                        vocabulary = vocab,
                                        resolveAudio = { dictEntry ->
                                            viewModel.findAudioForVocabulary(
                                                entry = dictEntry,
                                                pathwayId = uiState.activePathway.id
                                            )
                                        },
                                        onBack = { navController.popBackStack() }
                                    )
                                } else {
                                    LaunchedEffect(Unit) { navController.popBackStack() }
                                }
                            }

                            composable(
                                route = SalingoRoutes.LESSON,
                                arguments = listOf(navArgument("levelId") { type = NavType.StringType })
                            ) { entry ->
                                val levelId = entry.arguments?.getString("levelId").orEmpty()
                                val level = viewModel.findLevelById(levelId)
                                if (level != null) {
                                    val parentUnit = uiState.sections
                                        .flatMap { it.units }
                                        .firstOrNull { u -> u.levels.any { it.id == level.id } }
                                    val willCompleteUnit = remember(parentUnit, uiState.activeProgress.completedLevelIds, level.id) {
                                        if (parentUnit == null) {
                                            false
                                        } else {
                                            val remaining = parentUnit.levels
                                                .map { it.id }
                                                .filter { it !in uiState.activeProgress.completedLevelIds && it != level.id }
                                            remaining.isEmpty()
                                        }
                                    }
                                    LessonExerciseScreen(
                                        level = level,
                                        activePathwayId = uiState.activePathway.id,
                                        currentStreak = uiState.prefs.streak,
                                        willCompleteUnit = willCompleteUnit,
                                        resolveExerciseAudio = { lessonId, highlight, correct, vocabEntryId, pathwayId ->
                                            viewModel.findAudioForExercise(
                                                lessonId = lessonId,
                                                highlightText = highlight,
                                                correctAnswer = correct,
                                                vocabularyEntryId = vocabEntryId,
                                                activePathwayId = pathwayId
                                            )
                                        },
                                        onQuestionEvaluated = { vocabEntryId, isCorrect ->
                                            viewModel.recordQuestionOutcome(
                                                pathwayId = uiState.activePathway.id,
                                                vocabularyEntryId = vocabEntryId,
                                                isCorrect = isCorrect
                                            )
                                        },
                                        onLessonFinished = { correct, total ->
                                            viewModel.recordLessonCompletion(
                                                pathwayId = uiState.activePathway.id,
                                                level = level,
                                                correctCount = correct,
                                                totalCount = total
                                            )
                                        },
                                        onExit = { navController.popBackStack() }
                                    )
                                } else {
                                    LaunchedEffect(Unit) { navController.popBackStack() }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }
}

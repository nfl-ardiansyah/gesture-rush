package com.nopalarip.gesturerush

import android.content.pm.ActivityInfo
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.ImageLoader
import coil3.request.ImageRequest
import com.nopalarip.gesturerush.data.CatalogRepository
import com.nopalarip.gesturerush.data.SettingsStore
import com.nopalarip.gesturerush.domain.model.MatchState
import com.nopalarip.gesturerush.ui.MatchViewModel
import com.nopalarip.gesturerush.ui.SetupStep
import com.nopalarip.gesturerush.ui.audio.LobbyMusicPlayer
import com.nopalarip.gesturerush.ui.audio.SoundEffectPlayer
import com.nopalarip.gesturerush.ui.components.CreditsDialog
import com.nopalarip.gesturerush.ui.components.LocalUiSfx
import com.nopalarip.gesturerush.ui.screens.ActiveTurnScreen
import com.nopalarip.gesturerush.ui.screens.CategoryPickerScreen
import com.nopalarip.gesturerush.ui.screens.MatchSummaryScreen
import com.nopalarip.gesturerush.ui.screens.RoleSwapScreen
import com.nopalarip.gesturerush.ui.screens.SetupScreen
import com.nopalarip.gesturerush.ui.screens.SplashScreen
import com.nopalarip.gesturerush.ui.theme.TebakGayaTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MatchViewModel by viewModels {
        MatchViewModel.factory(
            catalogRepository = CatalogRepository(applicationContext),
            settingsStore = SettingsStore(applicationContext),
            sfxPlayer = SoundEffectPlayer(applicationContext)
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            TebakGayaTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val snackbarHostState = remember { SnackbarHostState() }
                val context = LocalContext.current
                val lifecycleOwner = LocalLifecycleOwner.current
                val lobbyMusic = remember { LobbyMusicPlayer(applicationContext) }
                var isAppResumed by remember { mutableStateOf(true) }
                var showSplash by remember { mutableStateOf(true) }

                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_RESUME -> isAppResumed = true
                            Lifecycle.Event.ON_PAUSE -> isAppResumed = false
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                        lobbyMusic.release()
                    }
                }

                // Play casual playful BGM only while on Home/Setup after splash finishes
                LaunchedEffect(uiState.matchState, uiState.isMuted, isAppResumed, showSplash) {
                    val shouldPlayBgm = uiState.matchState is MatchState.Setup && !uiState.isMuted && isAppResumed && !showSplash
                    lobbyMusic.update(shouldPlayBgm)
                }

                // Switch between fullscreen landscape (active gameplay) and portrait (splash/setup/swap/summary)
                LaunchedEffect(uiState.isLandscapeGameplay, showSplash) {
                    val controller = WindowCompat.getInsetsController(window, window.decorView)
                    if (uiState.isLandscapeGameplay) {
                        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        controller.systemBarsBehavior =
                            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                        controller.hide(WindowInsetsCompat.Type.systemBars())
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                        controller.show(WindowInsetsCompat.Type.systemBars())
                        controller.isAppearanceLightStatusBars = !showSplash
                        controller.isAppearanceLightNavigationBars = !showSplash
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                }

                // Preload next card's WebP illustration for instant transitions
                LaunchedEffect(uiState.nextCardToPreload?.assetPath) {
                    val path = uiState.nextCardToPreload?.assetPath ?: return@LaunchedEffect
                    val request = ImageRequest.Builder(context)
                        .data("file:///android_asset/$path")
                        .build()
                    ImageLoader(context).enqueue(request)
                }

                // Show non-blocking deck reshuffle notice
                LaunchedEffect(uiState.snackbarMessage) {
                    val msg = uiState.snackbarMessage ?: return@LaunchedEffect
                    snackbarHostState.showSnackbar(msg)
                    viewModel.consumeSnackbar()
                }

                // Guard system Back press during an active match or step 2 of setup
                val inActiveMatch = uiState.matchState !is MatchState.Setup
                BackHandler(enabled = inActiveMatch || uiState.setupStep == SetupStep.MATCH_CONFIG) {
                    if (inActiveMatch) {
                        viewModel.setShowEndMatchDialog(true)
                    } else {
                        viewModel.backToCategoryPicker()
                    }
                }

                CompositionLocalProvider(LocalUiSfx provides viewModel::playUiSfx) {
                Box(modifier = Modifier.fillMaxSize()) {
                    when (val state = uiState.matchState) {
                        MatchState.Setup -> when (uiState.setupStep) {
                            SetupStep.CATEGORY_PICKER -> CategoryPickerScreen(
                                form = uiState.setup,
                                categoryCardCounts = uiState.categoryCardCounts,
                                isMuted = uiState.isMuted,
                                onMixModeChange = viewModel::setMixMode,
                                onCategoryClick = viewModel::selectCategoryInPicker,
                                onSurpriseMe = viewModel::pickSurpriseCategories,
                                onRollSurprise = { isMix -> viewModel.rollSurpriseTargets(isMix) },
                                onConfirmSurprise = viewModel::applySurpriseResult,
                                onRouletteTick = viewModel::playRouletteTick,
                                onRouletteReveal = viewModel::playRouletteReveal,
                                onContinueMix = viewModel::proceedToMatchConfig,
                                onToggleMute = viewModel::toggleMute,
                                onOpenCredits = { viewModel.setShowCreditsDialog(true) }
                            )

                            SetupStep.MATCH_CONFIG -> SetupScreen(
                                form = uiState.setup,
                                availableCardCount = uiState.availableCardCount,
                                isMuted = uiState.isMuted,
                                onBackToCategories = viewModel::backToCategoryPicker,
                                onTeam1Change = viewModel::updateTeam1Name,
                                onTeam2Change = viewModel::updateTeam2Name,
                                onMaxPassesChange = viewModel::updateMaxPassesText,
                                onDifficultySelect = viewModel::selectDifficulty,
                                onToggleMute = viewModel::toggleMute,
                                onOpenCredits = { viewModel.setShowCreditsDialog(true) },
                                onStartMatch = viewModel::startMatch
                            )
                        }

                        is MatchState.TurnActive -> ActiveTurnScreen(
                            state = state,
                            flashOutcome = uiState.flashOutcome,
                            onMarkCorrect = viewModel::onMarkCorrect,
                            onMarkPass = viewModel::onMarkPass,
                            onRequestExit = { viewModel.setShowEndMatchDialog(true) }
                        )

                        is MatchState.RoleSwap -> RoleSwapScreen(
                            state = state,
                            onStartHalf2 = viewModel::onStartHalf2
                        )

                        is MatchState.MatchSummary -> MatchSummaryScreen(
                            state = state,
                            onPlayAgain = viewModel::onPlayAgain,
                            onNewSetup = viewModel::onReturnToSetup
                        )
                    }

                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 16.dp)
                    )

                    AnimatedVisibility(
                        visible = showSplash,
                        exit = fadeOut(animationSpec = tween(durationMillis = 300))
                    ) {
                        SplashScreen(onFinished = { showSplash = false })
                    }
                }
                }

                if (uiState.showEndMatchDialog) {
                    AlertDialog(
                        onDismissRequest = { viewModel.setShowEndMatchDialog(false) },
                        title = { Text("End current match?") },
                        text = { Text("Current scores and progress will be lost if you return to setup.") },
                        confirmButton = {
                            TextButton(onClick = viewModel::onReturnToSetup) {
                                Text("End Match")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { viewModel.setShowEndMatchDialog(false) }) {
                                Text("Cancel")
                            }
                        }
                    )
                }

                if (uiState.showCreditsDialog) {
                    CreditsDialog(
                        attributions = uiState.attributions,
                        onDismiss = { viewModel.setShowCreditsDialog(false) }
                    )
                }
            }
        }
    }
}

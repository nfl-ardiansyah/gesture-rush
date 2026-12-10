package com.nopalarip.gesturerush

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.ImageLoader
import coil3.request.ImageRequest
import com.nopalarip.gesturerush.data.CatalogRepository
import com.nopalarip.gesturerush.data.SettingsStore
import com.nopalarip.gesturerush.domain.model.MatchState
import com.nopalarip.gesturerush.ui.MatchViewModel
import com.nopalarip.gesturerush.ui.audio.SoundEffectPlayer
import com.nopalarip.gesturerush.ui.components.CreditsDialog
import com.nopalarip.gesturerush.ui.screens.ActiveTurnScreen
import com.nopalarip.gesturerush.ui.screens.MatchSummaryScreen
import com.nopalarip.gesturerush.ui.screens.RoleSwapScreen
import com.nopalarip.gesturerush.ui.screens.SetupScreen
import com.nopalarip.gesturerush.ui.screens.TurnHandoffScreen
import com.nopalarip.gesturerush.ui.screens.TurnResultScreen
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

                // Keep screen awake strictly during active unpaused turns
                LaunchedEffect(uiState.keepScreenOn) {
                    if (uiState.keepScreenOn) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                }

                // Auto-pause and show privacy curtain if backgrounded
                LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
                    viewModel.onAppBackgrounded()
                }

                // Preload next card's WebP illustration for <100ms skip transitions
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

                // Guard system Back press during an active match
                val inActiveMatch = uiState.matchState !is MatchState.Setup
                BackHandler(enabled = inActiveMatch) {
                    viewModel.setShowEndMatchDialog(true)
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    when (val state = uiState.matchState) {
                        MatchState.Setup -> SetupScreen(
                            form = uiState.setup,
                            availableCardCount = uiState.availableCardCount,
                            isMuted = uiState.isMuted,
                            onTeam1Change = viewModel::updateTeam1Name,
                            onTeam2Change = viewModel::updateTeam2Name,
                            onTimerChange = viewModel::updateTimerText,
                            onRoundsChange = viewModel::updateRoundsText,
                            onDifficultySelect = viewModel::selectDifficulty,
                            onMixModeChange = viewModel::setMixMode,
                            onCategoryToggle = viewModel::toggleCategory,
                            onToggleMute = viewModel::toggleMute,
                            onOpenCredits = { viewModel.setShowCreditsDialog(true) },
                            onStartMatch = viewModel::startMatch
                        )

                        is MatchState.TurnHandoff -> TurnHandoffScreen(
                            state = state,
                            onActorReady = viewModel::onActorReady
                        )

                        is MatchState.TurnActive -> ActiveTurnScreen(
                            state = state,
                            isMuted = uiState.isMuted,
                            onMarkCorrect = viewModel::onMarkCorrect,
                            onSkip = viewModel::onSkip,
                            onPause = viewModel::onPause,
                            onResume = viewModel::onResume,
                            onToggleMute = viewModel::toggleMute
                        )

                        is MatchState.TurnResult -> TurnResultScreen(
                            state = state,
                            onProceedNext = viewModel::onProceedNext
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

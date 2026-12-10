package com.nopalarip.gesturerush.ui

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.nopalarip.gesturerush.data.AssetAttribution
import com.nopalarip.gesturerush.data.CatalogRepository
import com.nopalarip.gesturerush.data.SettingsStore
import com.nopalarip.gesturerush.domain.engine.MatchEngine
import com.nopalarip.gesturerush.domain.model.Category
import com.nopalarip.gesturerush.domain.model.DeckMode
import com.nopalarip.gesturerush.domain.model.Difficulty
import com.nopalarip.gesturerush.domain.model.MatchConfig
import com.nopalarip.gesturerush.domain.model.MatchEvent
import com.nopalarip.gesturerush.domain.model.MatchState
import com.nopalarip.gesturerush.domain.model.SetupValidationError
import com.nopalarip.gesturerush.domain.model.WordCard
import com.nopalarip.gesturerush.ui.audio.SfxPlayer
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SetupFormState(
    val team1Name: String = "Team 1",
    val team2Name: String = "Team 2",
    val timerText: String = "60",
    val roundsText: String = "5",
    val difficulty: Difficulty = Difficulty.EASY,
    val isMixMode: Boolean = false,
    val selectedCategories: List<Category> = listOf(Category.ANIMAL)
) {
    fun toMatchConfigOrNull(): MatchConfig? {
        val timer = timerText.toIntOrNull() ?: return null
        val rounds = roundsText.toIntOrNull() ?: return null
        val mode = if (!isMixMode) {
            val cat = selectedCategories.firstOrNull() ?: return null
            DeckMode.Single(cat)
        } else {
            if (selectedCategories.size != 2) return null
            DeckMode.Mix(selectedCategories[0], selectedCategories[1])
        }
        return MatchConfig(
            team1Name = team1Name,
            team2Name = team2Name,
            turnDurationSeconds = timer,
            roundsPerTeam = rounds,
            difficulty = difficulty,
            deckMode = mode
        )
    }

    fun validationErrors(): List<SetupValidationError> {
        val cfg = toMatchConfigOrNull()
        if (cfg != null) return cfg.validate()
        return buildList {
            if (team1Name.trim().isEmpty()) add(SetupValidationError.TEAM_1_BLANK)
            if (team2Name.trim().isEmpty()) add(SetupValidationError.TEAM_2_BLANK)
            val t = timerText.toIntOrNull()
            if (t == null || t !in MatchConfig.MIN_TIMER_SECONDS..MatchConfig.MAX_TIMER_SECONDS) {
                add(SetupValidationError.TIMER_OUT_OF_RANGE)
            }
            val r = roundsText.toIntOrNull()
            if (r == null || r !in MatchConfig.MIN_ROUNDS_PER_TEAM..MatchConfig.MAX_ROUNDS_PER_TEAM) {
                add(SetupValidationError.ROUNDS_OUT_OF_RANGE)
            }
            if (isMixMode && selectedCategories.size != 2) {
                add(SetupValidationError.MIX_CATEGORIES_NOT_DISTINCT)
            }
        }
    }
}

data class MatchUiState(
    val setup: SetupFormState = SetupFormState(),
    val availableCardCount: Int = 15,
    val matchState: MatchState = MatchState.Setup,
    val isMuted: Boolean = false,
    val nextCardToPreload: WordCard? = null,
    val snackbarMessage: String? = null,
    val showEndMatchDialog: Boolean = false,
    val showCreditsDialog: Boolean = false,
    val attributions: List<AssetAttribution> = emptyList()
) {
    val keepScreenOn: Boolean
        get() = matchState is MatchState.TurnActive && !matchState.isPaused
}

class MatchViewModel(
    private val cardsForMode: (DeckMode, Difficulty) -> List<WordCard>,
    private val attributionsProvider: () -> List<AssetAttribution>,
    private val settingsStore: SettingsStore?,
    private val sfxPlayer: SfxPlayer,
    private val clockMillis: () -> Long = { SystemClock.elapsedRealtime() }
) : ViewModel() {

    private val engine = MatchEngine(
        deckProvider = { config -> cardsForMode(config.deckMode, config.difficulty) }
    )

    private val _uiState = MutableStateFlow(
        MatchUiState(
            availableCardCount = computeCardCount(SetupFormState()),
            attributions = attributionsProvider()
        )
    )
    val uiState: StateFlow<MatchUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var deadlineElapsedMs: Long = 0L
    private var lastTickWholeSecond: Int = -1
    private var lastDebouncedActionMs: Long = -10_000L

    init {
        settingsStore?.let { store ->
            viewModelScope.launch {
                val saved = store.settingsFlow.first()
                _uiState.update { current ->
                    val updatedSetup = current.setup.copy(
                        timerText = saved.turnDurationSeconds.toString(),
                        roundsText = saved.roundsPerTeam.toString(),
                        difficulty = saved.difficulty
                    )
                    current.copy(
                        setup = updatedSetup,
                        availableCardCount = computeCardCount(updatedSetup),
                        isMuted = saved.isMuted
                    )
                }
            }
        }
    }

    fun updateTeam1Name(value: String) = updateSetup { copy(team1Name = value.take(28)) }
    fun updateTeam2Name(value: String) = updateSetup { copy(team2Name = value.take(28)) }

    fun updateTimerText(value: String) {
        val digits = value.filter { it.isDigit() }.take(3)
        updateSetup { copy(timerText = digits) }
    }

    fun updateRoundsText(value: String) {
        val digits = value.filter { it.isDigit() }.take(2)
        updateSetup { copy(roundsText = digits) }
    }

    fun selectDifficulty(difficulty: Difficulty) = updateSetup { copy(difficulty = difficulty) }

    fun setMixMode(isMix: Boolean) = updateSetup {
        val adjusted = if (!isMix) {
            listOf(selectedCategories.firstOrNull() ?: Category.ANIMAL)
        } else {
            selectedCategories.take(2)
        }
        copy(isMixMode = isMix, selectedCategories = adjusted)
    }

    fun toggleCategory(category: Category) = updateSetup {
        val next = if (!isMixMode) {
            listOf(category)
        } else {
            when {
                category in selectedCategories -> selectedCategories - category
                selectedCategories.size < 2 -> selectedCategories + category
                else -> listOf(selectedCategories.last(), category)
            }
        }
        copy(selectedCategories = next)
    }

    fun toggleMute() {
        val nextMuted = !_uiState.value.isMuted
        _uiState.update { it.copy(isMuted = nextMuted) }
        settingsStore?.let { store ->
            viewModelScope.launch { store.setMuted(nextMuted) }
        }
    }

    fun setShowCreditsDialog(show: Boolean) {
        _uiState.update { it.copy(showCreditsDialog = show) }
    }

    fun setShowEndMatchDialog(show: Boolean) {
        _uiState.update { it.copy(showEndMatchDialog = show) }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun startMatch() {
        val config = _uiState.value.setup.toMatchConfigOrNull() ?: return
        if (config.validate().isNotEmpty()) return

        settingsStore?.let { store ->
            viewModelScope.launch {
                store.saveSetupDefaults(
                    turnDurationSeconds = config.turnDurationSeconds,
                    roundsPerTeam = config.roundsPerTeam,
                    difficulty = config.difficulty
                )
            }
        }

        val step = engine.reduce(_uiState.value.matchState, MatchEvent.StartMatch(config))
        _uiState.update {
            it.copy(
                matchState = step.state,
                nextCardToPreload = engine.peekNextCard(),
                showEndMatchDialog = false
            )
        }
    }

    fun onActorReady() {
        if (!passDebounce()) return
        val step = engine.reduce(_uiState.value.matchState, MatchEvent.ActorReady)
        applyEngineStep(step.state, step.deckReshuffled)
        val active = step.state as? MatchState.TurnActive ?: return
        startCountdown(active.turnId, active.remainingMillis)
    }

    fun onSkip() {
        if (!passDebounce()) return
        val active = _uiState.value.matchState as? MatchState.TurnActive ?: return
        if (active.isPaused || active.skipsRemaining <= 0) return

        val remainingNow = currentRemainingMillis(active)
        val step = engine.reduce(active.copy(remainingMillis = remainingNow), MatchEvent.Skip(active.turnId))
        if (step.state != active) {
            sfxPlayer.playSkip(_uiState.value.isMuted)
            applyEngineStep(step.state, step.deckReshuffled)
        }
    }

    fun onMarkCorrect() {
        val active = _uiState.value.matchState as? MatchState.TurnActive ?: return
        if (active.isPaused) return
        stopCountdown()
        val step = engine.reduce(active, MatchEvent.MarkCorrect(active.turnId))
        if (step.state is MatchState.TurnResult) {
            sfxPlayer.playCorrect(_uiState.value.isMuted)
        }
        applyEngineStep(step.state, step.deckReshuffled)
    }

    fun onPause() {
        val active = _uiState.value.matchState as? MatchState.TurnActive ?: return
        if (active.isPaused) return
        val remainingNow = currentRemainingMillis(active)
        stopCountdown()
        val step = engine.reduce(active, MatchEvent.Pause(active.turnId, remainingNow))
        applyEngineStep(step.state, step.deckReshuffled)
    }

    fun onResume() {
        val active = _uiState.value.matchState as? MatchState.TurnActive ?: return
        if (!active.isPaused) return
        val step = engine.reduce(active, MatchEvent.Resume(active.turnId))
        applyEngineStep(step.state, step.deckReshuffled)
        val resumed = step.state as? MatchState.TurnActive ?: return
        startCountdown(resumed.turnId, resumed.remainingMillis)
    }

    fun onAppBackgrounded() {
        onPause()
    }

    fun onProceedNext() {
        val step = engine.reduce(_uiState.value.matchState, MatchEvent.ProceedNext)
        applyEngineStep(step.state, step.deckReshuffled)
    }

    fun onStartHalf2() {
        val step = engine.reduce(_uiState.value.matchState, MatchEvent.StartHalf2)
        applyEngineStep(step.state, step.deckReshuffled)
    }

    fun onPlayAgain() {
        stopCountdown()
        val step = engine.reduce(_uiState.value.matchState, MatchEvent.PlayAgain)
        applyEngineStep(step.state, step.deckReshuffled)
    }

    fun onReturnToSetup() {
        stopCountdown()
        val step = engine.reduce(_uiState.value.matchState, MatchEvent.ReturnToSetup)
        _uiState.update {
            it.copy(
                matchState = step.state,
                showEndMatchDialog = false,
                nextCardToPreload = null
            )
        }
    }

    private fun startCountdown(turnId: Int, durationMillis: Long) {
        stopCountdown()
        deadlineElapsedMs = clockMillis() + durationMillis
        lastTickWholeSecond = ((durationMillis + 999L) / 1_000L).toInt()

        timerJob = viewModelScope.launch {
            while (true) {
                val remaining = (deadlineElapsedMs - clockMillis()).coerceAtLeast(0L)
                val wholeSec = ((remaining + 999L) / 1_000L).toInt()

                if (wholeSec in 1..5 && wholeSec != lastTickWholeSecond) {
                    lastTickWholeSecond = wholeSec
                    sfxPlayer.playTick(_uiState.value.isMuted)
                }

                val current = _uiState.value.matchState
                if (current !is MatchState.TurnActive || current.turnId != turnId || current.isPaused) {
                    break
                }

                if (remaining <= 0L) {
                    val step = engine.reduce(current.copy(remainingMillis = 0L), MatchEvent.TimeUp(turnId))
                    if (step.state is MatchState.TurnResult) {
                        sfxPlayer.playTimeUp(_uiState.value.isMuted)
                    }
                    applyEngineStep(step.state, step.deckReshuffled)
                    break
                } else {
                    _uiState.update { ui ->
                        val s = ui.matchState
                        if (s is MatchState.TurnActive && s.turnId == turnId && !s.isPaused) {
                            ui.copy(matchState = s.copy(remainingMillis = remaining))
                        } else {
                            ui
                        }
                    }
                }
                delay(100L)
            }
        }
    }

    private fun stopCountdown() {
        timerJob?.cancel()
        timerJob = null
    }

    private fun currentRemainingMillis(active: MatchState.TurnActive): Long =
        if (active.isPaused) active.remainingMillis
        else (deadlineElapsedMs - clockMillis()).coerceAtLeast(0L)

    private fun passDebounce(): Boolean {
        val now = clockMillis()
        if (now - lastDebouncedActionMs < DEBOUNCE_MILLIS) return false
        lastDebouncedActionMs = now
        return true
    }

    private fun applyEngineStep(newState: MatchState, deckReshuffled: Boolean) {
        _uiState.update { ui ->
            ui.copy(
                matchState = newState,
                nextCardToPreload = engine.peekNextCard(),
                snackbarMessage = if (deckReshuffled) {
                    "All cards used — deck reshuffled!"
                } else {
                    ui.snackbarMessage
                }
            )
        }
    }

    private fun updateSetup(transform: SetupFormState.() -> SetupFormState) {
        _uiState.update { ui ->
            val updated = ui.setup.transform()
            ui.copy(
                setup = updated,
                availableCardCount = computeCardCount(updated)
            )
        }
    }

    private fun computeCardCount(form: SetupFormState): Int {
        val mode = if (!form.isMixMode) {
            val cat = form.selectedCategories.firstOrNull() ?: return 0
            DeckMode.Single(cat)
        } else {
            if (form.selectedCategories.size != 2) return 0
            DeckMode.Mix(form.selectedCategories[0], form.selectedCategories[1])
        }
        return cardsForMode(mode, form.difficulty).size
    }

    override fun onCleared() {
        stopCountdown()
        sfxPlayer.release()
        super.onCleared()
    }

    companion object {
        const val DEBOUNCE_MILLIS = 500L

        fun factory(
            catalogRepository: CatalogRepository,
            settingsStore: SettingsStore,
            sfxPlayer: SfxPlayer
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return MatchViewModel(
                    cardsForMode = catalogRepository::cardsFor,
                    attributionsProvider = catalogRepository::attributions,
                    settingsStore = settingsStore,
                    sfxPlayer = sfxPlayer
                ) as T
            }
        }
    }
}

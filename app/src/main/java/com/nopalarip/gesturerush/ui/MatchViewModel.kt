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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SetupFormState(
    val team1Name: String = "Team 1",
    val team2Name: String = "Team 2",
    val roundsText: String = "5",
    val difficulty: Difficulty = Difficulty.EASY,
    val isMixMode: Boolean = false,
    val selectedCategories: List<Category> = listOf(Category.ANIMAL)
) {
    fun toMatchConfigOrNull(): MatchConfig? {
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
    val isLandscapeGameplay: Boolean
        get() = matchState is MatchState.TurnActive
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

    private var lastDebouncedActionMs: Long = -10_000L

    init {
        settingsStore?.let { store ->
            viewModelScope.launch {
                val saved = store.settingsFlow.first()
                _uiState.update { current ->
                    val updatedSetup = current.setup.copy(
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
    }

    fun onMarkCorrect() {
        val active = _uiState.value.matchState as? MatchState.TurnActive ?: return
        val step = engine.reduce(active, MatchEvent.MarkCorrect(active.turnId))
        if (step.state is MatchState.TurnResult) {
            sfxPlayer.playCorrect(_uiState.value.isMuted)
        }
        applyEngineStep(step.state, step.deckReshuffled)
    }

    fun onMarkPass() {
        val active = _uiState.value.matchState as? MatchState.TurnActive ?: return
        val step = engine.reduce(active, MatchEvent.MarkPass(active.turnId))
        if (step.state is MatchState.TurnResult) {
            sfxPlayer.playSkip(_uiState.value.isMuted)
        }
        applyEngineStep(step.state, step.deckReshuffled)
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
        val step = engine.reduce(_uiState.value.matchState, MatchEvent.PlayAgain)
        applyEngineStep(step.state, step.deckReshuffled)
    }

    fun onReturnToSetup() {
        val step = engine.reduce(_uiState.value.matchState, MatchEvent.ReturnToSetup)
        _uiState.update {
            it.copy(
                matchState = step.state,
                showEndMatchDialog = false,
                nextCardToPreload = null
            )
        }
    }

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

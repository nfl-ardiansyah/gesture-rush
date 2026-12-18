package com.nopalarip.gesturerush.ui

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
import com.nopalarip.gesturerush.domain.model.TurnOutcome
import com.nopalarip.gesturerush.domain.model.WordCard
import com.nopalarip.gesturerush.ui.audio.SfxPlayer
import com.nopalarip.gesturerush.ui.audio.UiSfx
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

data class SetupFormState(
    val team1Name: String = "Team 1",
    val team2Name: String = "Team 2",
    val maxPassesText: String = "3",
    val difficulty: Difficulty = Difficulty.EASY,
    val isMixMode: Boolean = false,
    val selectedCategories: List<Category> = listOf(Category.ANIMAL)
) {
    fun toMatchConfigOrNull(): MatchConfig? {
        val passes = maxPassesText.toIntOrNull() ?: return null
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
            maxPasses = passes,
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
            val p = maxPassesText.toIntOrNull()
            if (p == null || p !in MatchConfig.MIN_PASSES..MatchConfig.MAX_PASSES) {
                add(SetupValidationError.MAX_PASSES_OUT_OF_RANGE)
            }
            if (isMixMode && selectedCategories.size != 2) {
                add(SetupValidationError.MIX_CATEGORIES_NOT_DISTINCT)
            }
        }
    }
}

enum class SetupStep {
    CATEGORY_PICKER,
    MATCH_CONFIG
}

data class MatchUiState(
    val setup: SetupFormState = SetupFormState(),
    val setupStep: SetupStep = SetupStep.CATEGORY_PICKER,
    val availableCardCount: Int = 15,
    val matchState: MatchState = MatchState.Setup,
    val flashOutcome: TurnOutcome? = null,
    val isMuted: Boolean = false,
    val nextCardToPreload: WordCard? = null,
    val snackbarMessage: String? = null,
    val showEndMatchDialog: Boolean = false,
    val showCreditsDialog: Boolean = false,
    val attributions: List<AssetAttribution> = emptyList(),
    val categoryCardCounts: Map<Category, Int> = emptyMap()
) {
    val isLandscapeGameplay: Boolean
        get() = matchState is MatchState.TurnActive
}

class MatchViewModel(
    private val cardsForMode: (DeckMode, Difficulty) -> List<WordCard>,
    private val attributionsProvider: () -> List<AssetAttribution>,
    private val settingsStore: SettingsStore?,
    private val sfxPlayer: SfxPlayer,
    private val flashDurationMillis: Long = DEFAULT_FLASH_MILLIS,
    private val categoryTotalsProvider: () -> Map<Category, Int> = { emptyMap() }
) : ViewModel() {

    private val engine = MatchEngine(
        deckProvider = { config -> cardsForMode(config.deckMode, config.difficulty) }
    )

    private val _uiState = MutableStateFlow(
        MatchUiState(
            availableCardCount = computeCardCount(SetupFormState()),
            attributions = attributionsProvider(),
            categoryCardCounts = categoryTotalsProvider()
        )
    )
    val uiState: StateFlow<MatchUiState> = _uiState.asStateFlow()

    private var flashJob: Job? = null

    init {
        settingsStore?.let { store ->
            viewModelScope.launch {
                val saved = store.settingsFlow.first()
                _uiState.update { current ->
                    val updatedSetup = current.setup.copy(
                        maxPassesText = saved.maxPasses.toString(),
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

    fun updateMaxPassesText(value: String) {
        val digits = value.filter { it.isDigit() }.take(2)
        updateSetup { copy(maxPassesText = digits) }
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

    fun selectCategoryInPicker(category: Category) {
        val isMix = _uiState.value.setup.isMixMode
        toggleCategory(category)
        if (!isMix) {
            _uiState.update { it.copy(setupStep = SetupStep.MATCH_CONFIG) }
        }
    }

    fun pickSurpriseCategories(random: Random = Random.Default) {
        val current = _uiState.value.setup
        if (!current.isMixMode) {
            val picked = rollSurpriseTargets(isMixMode = false, random = random).first()
            updateSetup { copy(selectedCategories = listOf(picked)) }
            _uiState.update { it.copy(setupStep = SetupStep.MATCH_CONFIG) }
        } else {
            val pickedPair = rollSurpriseTargets(isMixMode = true, random = random)
            updateSetup { copy(selectedCategories = pickedPair) }
        }
    }

    fun rollSurpriseTargets(
        isMixMode: Boolean = _uiState.value.setup.isMixMode,
        random: Random = Random.Default
    ): List<Category> {
        val currentSelected = _uiState.value.setup.selectedCategories
        return if (!isMixMode) {
            val pool = Category.entries.filterNot { it in currentSelected }
                .ifEmpty { Category.entries }
            listOf(pool.random(random))
        } else {
            Category.entries.shuffled(random).take(2)
        }
    }

    fun applySurpriseResult(categories: List<Category>) {
        if (categories.isEmpty()) return
        val isMix = _uiState.value.setup.isMixMode
        val validSelection = if (isMix) categories.distinct().take(2) else categories.take(1)
        if ((isMix && validSelection.size != 2) || (!isMix && validSelection.size != 1)) return
        updateSetup { copy(selectedCategories = validSelection) }
        _uiState.update { it.copy(setupStep = SetupStep.MATCH_CONFIG) }
    }

    fun playRouletteTick() {
        sfxPlayer.playTick(_uiState.value.isMuted)
    }

    fun playRouletteReveal() {
        sfxPlayer.playCorrect(_uiState.value.isMuted)
    }

    fun playUiSfx(sfx: UiSfx) {
        val muted = _uiState.value.isMuted
        when (sfx) {
            UiSfx.NONE -> Unit
            UiSfx.CLICK -> sfxPlayer.playClick(muted)
            UiSfx.BACK -> sfxPlayer.playBack(muted)
            UiSfx.START -> sfxPlayer.playStart(muted)
        }
    }

    fun proceedToMatchConfig() {
        val form = _uiState.value.setup
        val ready = if (form.isMixMode) form.selectedCategories.size == 2 else form.selectedCategories.size == 1
        if (ready) {
            _uiState.update { it.copy(setupStep = SetupStep.MATCH_CONFIG) }
        }
    }

    fun backToCategoryPicker() {
        _uiState.update { it.copy(setupStep = SetupStep.CATEGORY_PICKER) }
    }

    fun toggleMute() {
        val nextMuted = !_uiState.value.isMuted
        _uiState.update { it.copy(isMuted = nextMuted) }
        if (!nextMuted) {
            sfxPlayer.playClick(muted = false)
        }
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
                    maxPasses = config.maxPasses,
                    difficulty = config.difficulty
                )
            }
        }

        flashJob?.cancel()
        val step = engine.reduce(_uiState.value.matchState, MatchEvent.StartMatch(config))
        _uiState.update {
            it.copy(
                matchState = step.state,
                flashOutcome = null,
                nextCardToPreload = engine.peekNextCard(),
                showEndMatchDialog = false
            )
        }
    }

    fun onMarkCorrect() = triggerOutcome(TurnOutcome.CORRECT)

    fun onMarkPass() = triggerOutcome(TurnOutcome.PASSED)

    private fun triggerOutcome(outcome: TurnOutcome) {
        val current = _uiState.value
        val active = current.matchState as? MatchState.TurnActive ?: return
        if (current.flashOutcome != null) return

        when (outcome) {
            TurnOutcome.CORRECT -> sfxPlayer.playCorrect(current.isMuted)
            TurnOutcome.PASSED -> sfxPlayer.playSkip(current.isMuted)
        }

        _uiState.update { it.copy(flashOutcome = outcome) }
        flashJob?.cancel()
        flashJob = viewModelScope.launch {
            if (flashDurationMillis > 0L) {
                delay(flashDurationMillis)
            }
            val event = when (outcome) {
                TurnOutcome.CORRECT -> MatchEvent.MarkCorrect(active.turnId)
                TurnOutcome.PASSED -> MatchEvent.MarkPass(active.turnId)
            }
            val latestState = _uiState.value.matchState
            val step = engine.reduce(latestState, event)
            applyEngineStep(step.state)
        }
    }

    fun onStartHalf2() {
        flashJob?.cancel()
        val step = engine.reduce(_uiState.value.matchState, MatchEvent.StartHalf2)
        applyEngineStep(step.state)
    }

    fun onPlayAgain() {
        flashJob?.cancel()
        val step = engine.reduce(_uiState.value.matchState, MatchEvent.PlayAgain)
        applyEngineStep(step.state)
    }

    fun onReturnToSetup() {
        flashJob?.cancel()
        val step = engine.reduce(_uiState.value.matchState, MatchEvent.ReturnToSetup)
        _uiState.update {
            it.copy(
                matchState = step.state,
                setupStep = SetupStep.CATEGORY_PICKER,
                flashOutcome = null,
                showEndMatchDialog = false,
                nextCardToPreload = null
            )
        }
    }

    private fun applyEngineStep(newState: MatchState) {
        _uiState.update { ui ->
            ui.copy(
                matchState = newState,
                flashOutcome = null,
                nextCardToPreload = engine.peekNextCard()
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
        flashJob?.cancel()
        sfxPlayer.release()
        super.onCleared()
    }

    companion object {
        const val DEFAULT_FLASH_MILLIS = 600L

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
                    sfxPlayer = sfxPlayer,
                    categoryTotalsProvider = catalogRepository::totalCardsByCategory
                ) as T
            }
        }
    }
}

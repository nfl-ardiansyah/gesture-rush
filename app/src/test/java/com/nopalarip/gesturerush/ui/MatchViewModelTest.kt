package com.nopalarip.gesturerush.ui

import com.nopalarip.gesturerush.domain.model.AssetType
import com.nopalarip.gesturerush.domain.model.Category
import com.nopalarip.gesturerush.domain.model.Difficulty
import com.nopalarip.gesturerush.domain.model.MatchState
import com.nopalarip.gesturerush.domain.model.WordCard
import com.nopalarip.gesturerush.ui.audio.NoOpSfxPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MatchViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private fun sampleDeck(): List<WordCard> = (1..3).map { i ->
        WordCard(
            id = "animal_easy_%02d".format(i),
            word = "Animal $i",
            category = Category.ANIMAL,
            difficulty = Difficulty.EASY,
            assetPath = "cards/animal/animal_easy_%02d.webp".format(i),
            assetType = AssetType.ILLUSTRATION,
            license = "CC0-1.0",
            attribution = "Test"
        )
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `maxPasses ends Half 1 and fresh deck runs Half 2 until deck cleared`() = runTest(testDispatcher) {
        val vm = MatchViewModel(
            cardsForMode = { _, _ -> sampleDeck() },
            attributionsProvider = { emptyList() },
            settingsStore = null,
            sfxPlayer = NoOpSfxPlayer,
            flashDurationMillis = 0L
        )

        vm.updateMaxPassesText("1")
        vm.startMatch()
        assertTrue(vm.uiState.value.isLandscapeGameplay)

        // Half 1: 1 Correct, then 1 Pass -> out of lives -> RoleSwap
        vm.onMarkCorrect()
        advanceUntilIdle()
        vm.onMarkPass()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isLandscapeGameplay)
        assertTrue(vm.uiState.value.matchState is MatchState.RoleSwap)

        // Half 2: Team 2 clears all 3 cards -> MatchSummary
        vm.onStartHalf2()
        assertTrue(vm.uiState.value.isLandscapeGameplay)
        repeat(3) {
            vm.onMarkCorrect()
            advanceUntilIdle()
        }

        val summary = vm.uiState.value.matchState as MatchState.MatchSummary
        assertEquals(1, summary.scores.team1Score)
        assertEquals(3, summary.scores.team2Score)
        assertEquals(5, summary.playedCards.size)
    }

    @Test
    fun `category picker advances immediately in regular mode and requires two in mix mode`() = runTest(testDispatcher) {
        val vm = MatchViewModel(
            cardsForMode = { _, _ -> sampleDeck() },
            attributionsProvider = { emptyList() },
            settingsStore = null,
            sfxPlayer = NoOpSfxPlayer,
            flashDurationMillis = 0L
        )

        assertEquals(SetupStep.CATEGORY_PICKER, vm.uiState.value.setupStep)

        // Regular mode: tapping a category immediately moves to MATCH_CONFIG
        vm.selectCategoryInPicker(Category.FOODS)
        assertEquals(SetupStep.MATCH_CONFIG, vm.uiState.value.setupStep)
        assertEquals(listOf(Category.FOODS), vm.uiState.value.setup.selectedCategories)

        // Back returns to CATEGORY_PICKER
        vm.backToCategoryPicker()
        assertEquals(SetupStep.CATEGORY_PICKER, vm.uiState.value.setupStep)

        // Mix mode: selecting 1 stays on CATEGORY_PICKER; 2 allows proceeding
        vm.setMixMode(true)
        vm.proceedToMatchConfig()
        assertEquals(SetupStep.CATEGORY_PICKER, vm.uiState.value.setupStep)

        vm.selectCategoryInPicker(Category.ANIMAL)
        assertEquals(SetupStep.CATEGORY_PICKER, vm.uiState.value.setupStep)
        assertEquals(2, vm.uiState.value.setup.selectedCategories.size)

        vm.proceedToMatchConfig()
        assertEquals(SetupStep.MATCH_CONFIG, vm.uiState.value.setupStep)
    }

    @Test
    fun `surprise me picks hobby or random category in regular mode and two distinct in mix mode`() = runTest(testDispatcher) {
        val vm = MatchViewModel(
            cardsForMode = { _, _ -> sampleDeck() },
            attributionsProvider = { emptyList() },
            settingsStore = null,
            sfxPlayer = NoOpSfxPlayer,
            flashDurationMillis = 0L,
            categoryTotalsProvider = { mapOf(Category.HOBBY to 45) }
        )

        assertEquals(45, vm.uiState.value.categoryCardCounts[Category.HOBBY])

        // Regular mode: selects 1 random category and advances directly to MATCH_CONFIG
        vm.pickSurpriseCategories(kotlin.random.Random(42))
        assertEquals(SetupStep.MATCH_CONFIG, vm.uiState.value.setupStep)
        assertEquals(1, vm.uiState.value.setup.selectedCategories.size)

        // Mix mode: selects 2 distinct categories and stays on CATEGORY_PICKER
        vm.backToCategoryPicker()
        vm.setMixMode(true)
        vm.pickSurpriseCategories(kotlin.random.Random(7))
        assertEquals(SetupStep.CATEGORY_PICKER, vm.uiState.value.setupStep)
        val mixSelection = vm.uiState.value.setup.selectedCategories
        assertEquals(2, mixSelection.size)
        assertEquals(2, mixSelection.toSet().size)
    }

    @Test
    fun `rollSurpriseTargets and applySurpriseResult support roulette confirmation flow`() = runTest(testDispatcher) {
        val vm = MatchViewModel(
            cardsForMode = { _, _ -> sampleDeck() },
            attributionsProvider = { emptyList() },
            settingsStore = null,
            sfxPlayer = NoOpSfxPlayer,
            flashDurationMillis = 0L
        )

        // Regular mode roll + confirm
        val singleRoll = vm.rollSurpriseTargets(isMixMode = false, random = kotlin.random.Random(11))
        assertEquals(1, singleRoll.size)
        vm.applySurpriseResult(singleRoll)
        assertEquals(SetupStep.MATCH_CONFIG, vm.uiState.value.setupStep)
        assertEquals(singleRoll, vm.uiState.value.setup.selectedCategories)

        // Mix mode roll + confirm
        vm.backToCategoryPicker()
        vm.setMixMode(true)
        val mixRoll = vm.rollSurpriseTargets(isMixMode = true, random = kotlin.random.Random(22))
        assertEquals(2, mixRoll.size)
        assertEquals(2, mixRoll.toSet().size)
        vm.applySurpriseResult(mixRoll)
        assertEquals(SetupStep.MATCH_CONFIG, vm.uiState.value.setupStep)
        assertEquals(mixRoll, vm.uiState.value.setup.selectedCategories)
    }
}

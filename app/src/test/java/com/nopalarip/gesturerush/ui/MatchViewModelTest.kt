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

    private fun sampleDeck(): List<WordCard> = (1..15).map { i ->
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
    fun `startMatch enters landscape directly and advances card-to-card on tilt`() = runTest(testDispatcher) {
        val vm = MatchViewModel(
            cardsForMode = { _, _ -> sampleDeck() },
            attributionsProvider = { emptyList() },
            settingsStore = null,
            sfxPlayer = NoOpSfxPlayer,
            flashDurationMillis = 0L
        )

        vm.updateRoundsText("1")
        vm.startMatch()
        assertTrue(vm.uiState.value.isLandscapeGameplay)
        assertTrue(vm.uiState.value.matchState is MatchState.TurnActive)

        // Tilt UP -> Correct -> RoleSwap
        vm.onMarkCorrect()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isLandscapeGameplay)
        assertTrue(vm.uiState.value.matchState is MatchState.RoleSwap)

        // StartHalf2 enters landscape directly -> Tilt DOWN -> Pass -> MatchSummary
        vm.onStartHalf2()
        assertTrue(vm.uiState.value.isLandscapeGameplay)
        vm.onMarkPass()
        advanceUntilIdle()

        val summary = vm.uiState.value.matchState as MatchState.MatchSummary
        assertEquals(2, summary.playedCards.size)
        assertEquals(1, summary.scores.totalCorrect)
    }
}

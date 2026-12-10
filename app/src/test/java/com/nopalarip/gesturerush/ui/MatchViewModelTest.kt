package com.nopalarip.gesturerush.ui

import com.nopalarip.gesturerush.domain.model.AssetType
import com.nopalarip.gesturerush.domain.model.Category
import com.nopalarip.gesturerush.domain.model.Difficulty
import com.nopalarip.gesturerush.domain.model.MatchState
import com.nopalarip.gesturerush.domain.model.TurnOutcome
import com.nopalarip.gesturerush.domain.model.WordCard
import com.nopalarip.gesturerush.ui.audio.NoOpSfxPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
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
    fun `active turn switches to landscape gameplay and records tilt outcomes`() = runTest(testDispatcher) {
        var fakeClock = 1_000L
        val vm = MatchViewModel(
            cardsForMode = { _, _ -> sampleDeck() },
            attributionsProvider = { emptyList() },
            settingsStore = null,
            sfxPlayer = NoOpSfxPlayer,
            clockMillis = { fakeClock }
        )

        vm.updateRoundsText("1")
        vm.startMatch()
        assertFalse(vm.uiState.value.isLandscapeGameplay)

        vm.onActorReady()
        assertTrue(vm.uiState.value.isLandscapeGameplay)

        // Tilt UP -> Correct
        vm.onMarkCorrect()
        assertFalse(vm.uiState.value.isLandscapeGameplay)
        val res1 = vm.uiState.value.matchState as MatchState.TurnResult
        assertEquals(TurnOutcome.CORRECT, res1.outcome)
        assertEquals(1, res1.scores.team1Score)

        // Role swap -> Half 2 -> Tilt DOWN -> Pass
        vm.onProceedNext()
        vm.onStartHalf2()
        fakeClock += 1_000L
        vm.onActorReady()
        vm.onMarkPass()
        val res2 = vm.uiState.value.matchState as MatchState.TurnResult
        assertEquals(TurnOutcome.PASSED, res2.outcome)
        assertEquals(0, res2.scores.team2Score)

        // Summary has both played cards
        vm.onProceedNext()
        val summary = vm.uiState.value.matchState as MatchState.MatchSummary
        assertEquals(2, summary.playedCards.size)
        assertEquals(1, summary.scores.totalCorrect)
    }
}

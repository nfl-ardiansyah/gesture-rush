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
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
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
    fun `skip debounce blocks rapid double-tap within 500ms`() = runTest(testDispatcher) {
        var fakeClock = 1_000L
        val vm = MatchViewModel(
            cardsForMode = { _, _ -> sampleDeck() },
            attributionsProvider = { emptyList() },
            settingsStore = null,
            sfxPlayer = NoOpSfxPlayer,
            clockMillis = { fakeClock }
        )

        vm.startMatch()
        vm.onActorReady()
        runCurrent()

        val initial = vm.uiState.value.matchState as MatchState.TurnActive
        assertEquals(5, initial.skipsRemaining)

        // Immediate skip within 500ms of ActorReady is debounced
        fakeClock += 200L
        vm.onSkip()
        assertEquals(5, (vm.uiState.value.matchState as MatchState.TurnActive).skipsRemaining)

        // Skip after 500ms succeeds
        fakeClock += 400L
        vm.onSkip()
        assertEquals(4, (vm.uiState.value.matchState as MatchState.TurnActive).skipsRemaining)

        // Rapid second skip 100ms later is blocked
        fakeClock += 100L
        vm.onSkip()
        assertEquals(4, (vm.uiState.value.matchState as MatchState.TurnActive).skipsRemaining)

        vm.onReturnToSetup()
    }

    @Test
    fun `backgrounding auto-pauses and preserves remaining time without drift`() = runTest(testDispatcher) {
        var fakeClock = 10_000L
        val vm = MatchViewModel(
            cardsForMode = { _, _ -> sampleDeck() },
            attributionsProvider = { emptyList() },
            settingsStore = null,
            sfxPlayer = NoOpSfxPlayer,
            clockMillis = { fakeClock }
        )

        vm.updateTimerText("10")
        vm.startMatch()
        vm.onActorReady()
        runCurrent()

        // Advance 3 seconds
        fakeClock += 3_000L
        advanceTimeBy(3_000L)
        runCurrent()

        // App backgrounded -> auto-pause
        vm.onAppBackgrounded()
        val paused = vm.uiState.value.matchState as MatchState.TurnActive
        assertTrue(paused.isPaused)
        assertEquals(7_000L, paused.remainingMillis)

        // Wall clock advances 30 seconds while backgrounded; remaining time MUST stay 7s
        fakeClock += 30_000L
        advanceTimeBy(5_000L)
        runCurrent()
        assertEquals(7_000L, (vm.uiState.value.matchState as MatchState.TurnActive).remainingMillis)

        // Resume and advance 7 seconds -> TimeUp
        vm.onResume()
        assertFalse((vm.uiState.value.matchState as MatchState.TurnActive).isPaused)
        fakeClock += 7_000L
        advanceTimeBy(7_200L)
        runCurrent()

        val result = vm.uiState.value.matchState as MatchState.TurnResult
        assertEquals(TurnOutcome.TIME_UP, result.outcome)
    }
}

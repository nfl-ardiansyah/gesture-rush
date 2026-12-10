package com.nopalarip.gesturerush.domain

import com.nopalarip.gesturerush.domain.engine.MatchEngine
import com.nopalarip.gesturerush.domain.model.AssetType
import com.nopalarip.gesturerush.domain.model.Category
import com.nopalarip.gesturerush.domain.model.DeckMode
import com.nopalarip.gesturerush.domain.model.Difficulty
import com.nopalarip.gesturerush.domain.model.HalfEndReason
import com.nopalarip.gesturerush.domain.model.MatchConfig
import com.nopalarip.gesturerush.domain.model.MatchEvent
import com.nopalarip.gesturerush.domain.model.MatchState
import com.nopalarip.gesturerush.domain.model.TeamId
import com.nopalarip.gesturerush.domain.model.TurnOutcome
import com.nopalarip.gesturerush.domain.model.WordCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MatchEngineTest {

    private fun testCards(count: Int = 5): List<WordCard> = (1..count).map { i ->
        WordCard(
            id = "verb_easy_%02d".format(i),
            word = "Action $i",
            category = Category.VERB,
            difficulty = Difficulty.EASY,
            assetPath = "cards/verb/verb_easy_%02d.webp".format(i),
            assetType = AssetType.ILLUSTRATION,
            license = "CC0-1.0",
            attribution = "Test"
        )
    }

    @Test
    fun `half 1 ends on maxPasses and half 2 gets fresh full deck and ends on deck clear`() {
        val engine = MatchEngine(deckProvider = { testCards(4) }, random = Random(1))
        val config = MatchConfig(
            team1Name = "Eagles",
            team2Name = "Tigers",
            maxPasses = 2,
            difficulty = Difficulty.EASY,
            deckMode = DeckMode.Single(Category.VERB)
        )

        // Half 1: Correct, Pass (1/2), Pass (2/2 -> OUT_OF_LIVES -> RoleSwap)
        var state: MatchState = engine.reduce(MatchState.Setup, MatchEvent.StartMatch(config)).state
        val c1 = state as MatchState.TurnActive
        assertEquals(2, c1.livesRemaining)

        val c2 = engine.reduce(c1, MatchEvent.MarkCorrect(c1.turnId)).state as MatchState.TurnActive
        assertEquals(1, c2.scores.team1Score)
        assertEquals(2, c2.livesRemaining)

        val c3 = engine.reduce(c2, MatchEvent.MarkPass(c2.turnId)).state as MatchState.TurnActive
        assertEquals(1, c3.livesRemaining)

        val swap = engine.reduce(c3, MatchEvent.MarkPass(c3.turnId)).state as MatchState.RoleSwap
        assertEquals(HalfEndReason.OUT_OF_LIVES, swap.half1EndReason)
        assertEquals(1, swap.scores.team1Score)

        // Half 2: Team 2 gets a fresh 4-card deck and clears all 4 cards!
        state = engine.reduce(swap, MatchEvent.StartHalf2).state
        repeat(4) {
            val active = state as MatchState.TurnActive
            state = engine.reduce(active, MatchEvent.MarkCorrect(active.turnId)).state
        }

        val summary = state as MatchState.MatchSummary
        assertEquals(1, summary.scores.team1Score)
        assertEquals(4, summary.scores.team2Score)
        assertEquals(5, summary.scores.totalCorrect)
        assertEquals(TeamId.TEAM_2, summary.scores.winner)
        assertEquals(7, summary.playedCards.size)
        assertEquals(5, summary.playedCards.count { it.outcome == TurnOutcome.CORRECT })
        assertEquals(2, summary.playedCards.count { it.outcome == TurnOutcome.PASSED })
    }

    @Test
    fun `atomic turnId guard ignores stale pass for previous card`() {
        val engine = MatchEngine(deckProvider = { testCards(5) }, random = Random(5))
        val turn1 = engine.reduce(MatchState.Setup, MatchEvent.StartMatch(MatchConfig())).state as MatchState.TurnActive
        val turn2 = engine.reduce(turn1, MatchEvent.MarkCorrect(turn1.turnId)).state as MatchState.TurnActive

        val afterStale = engine.reduce(turn2, MatchEvent.MarkPass(turn1.turnId)).state
        assertEquals(turn2, afterStale)
        assertTrue(afterStale is MatchState.TurnActive)
    }
}

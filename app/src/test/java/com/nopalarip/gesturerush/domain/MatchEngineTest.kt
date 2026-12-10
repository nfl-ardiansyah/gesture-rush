package com.nopalarip.gesturerush.domain

import com.nopalarip.gesturerush.domain.engine.MatchEngine
import com.nopalarip.gesturerush.domain.model.AssetType
import com.nopalarip.gesturerush.domain.model.Category
import com.nopalarip.gesturerush.domain.model.DeckMode
import com.nopalarip.gesturerush.domain.model.Difficulty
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

    private fun testCards(): List<WordCard> = (1..15).map { i ->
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
    fun `full two-half match tracks played cards with correct and passed outcomes`() {
        val engine = MatchEngine(deckProvider = { testCards() }, random = Random(1))
        val config = MatchConfig(
            team1Name = "Eagles",
            team2Name = "Tigers",
            roundsPerTeam = 2,
            difficulty = Difficulty.EASY,
            deckMode = DeckMode.Single(Category.VERB)
        )

        // Start -> Half 1, Turn 1 (Team 1 guesses, Team 2 acts)
        val h1t1 = engine.reduce(MatchState.Setup, MatchEvent.StartMatch(config)).state as MatchState.TurnHandoff
        assertEquals(TeamId.TEAM_1, h1t1.guesserTeam)
        assertEquals(TeamId.TEAM_2, h1t1.actorTeam)

        // Half 1 Turn 1 -> Correct (+1 Team 1)
        val active1 = engine.reduce(h1t1, MatchEvent.ActorReady).state as MatchState.TurnActive
        val res1 = engine.reduce(active1, MatchEvent.MarkCorrect(active1.turnId)).state as MatchState.TurnResult
        assertEquals(TurnOutcome.CORRECT, res1.outcome)
        assertEquals(1, res1.scores.team1Score)

        // Half 1 Turn 2 -> Pass (0 pts)
        val h1t2 = engine.reduce(res1, MatchEvent.ProceedNext).state as MatchState.TurnHandoff
        val active2 = engine.reduce(h1t2, MatchEvent.ActorReady).state as MatchState.TurnActive
        val res2 = engine.reduce(active2, MatchEvent.MarkPass(active2.turnId)).state as MatchState.TurnResult
        assertEquals(TurnOutcome.PASSED, res2.outcome)
        assertEquals(1, res2.scores.team1Score)

        // RoleSwap -> Half 2
        val swap = engine.reduce(res2, MatchEvent.ProceedNext).state as MatchState.RoleSwap
        assertEquals(TeamId.TEAM_2, swap.nextGuesserTeam)
        assertEquals(TeamId.TEAM_1, swap.nextActorTeam)

        val h2t1 = engine.reduce(swap, MatchEvent.StartHalf2).state as MatchState.TurnHandoff
        val active3 = engine.reduce(h2t1, MatchEvent.ActorReady).state as MatchState.TurnActive
        val res3 = engine.reduce(active3, MatchEvent.MarkCorrect(active3.turnId)).state as MatchState.TurnResult

        val h2t2 = engine.reduce(res3, MatchEvent.ProceedNext).state as MatchState.TurnHandoff
        val active4 = engine.reduce(h2t2, MatchEvent.ActorReady).state as MatchState.TurnActive
        val res4 = engine.reduce(active4, MatchEvent.MarkCorrect(active4.turnId)).state as MatchState.TurnResult

        val summary = engine.reduce(res4, MatchEvent.ProceedNext).state as MatchState.MatchSummary
        assertEquals(1, summary.scores.team1Score)
        assertEquals(2, summary.scores.team2Score)
        assertEquals(3, summary.scores.totalCorrect)
        assertEquals(TeamId.TEAM_2, summary.scores.winner)
        assertEquals(4, summary.playedCards.size)
        assertEquals(3, summary.playedCards.count { it.outcome == TurnOutcome.CORRECT })
        assertEquals(1, summary.playedCards.count { it.outcome == TurnOutcome.PASSED })
    }

    @Test
    fun `atomic turnId guard ignores duplicate pass after correct`() {
        val engine = MatchEngine(deckProvider = { testCards() }, random = Random(5))
        val handoff = engine.reduce(MatchState.Setup, MatchEvent.StartMatch(MatchConfig())).state
        val active = engine.reduce(handoff, MatchEvent.ActorReady).state as MatchState.TurnActive

        val afterCorrect = engine.reduce(active, MatchEvent.MarkCorrect(active.turnId)).state
        assertTrue(afterCorrect is MatchState.TurnResult)

        val afterStalePass = engine.reduce(afterCorrect, MatchEvent.MarkPass(active.turnId)).state
        assertEquals(afterCorrect, afterStalePass)
    }
}

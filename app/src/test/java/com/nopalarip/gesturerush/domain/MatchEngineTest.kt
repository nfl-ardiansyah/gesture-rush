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
    fun `full two-half cross-team match scores guessing team and swaps roles`() {
        val engine = MatchEngine(deckProvider = { testCards() }, random = Random(1))
        val config = MatchConfig(
            team1Name = "Eagles",
            team2Name = "Tigers",
            turnDurationSeconds = 45,
            roundsPerTeam = 2,
            difficulty = Difficulty.EASY,
            deckMode = DeckMode.Single(Category.VERB)
        )

        // Start -> Half 1, Turn 1 (Team 1 guesses, Team 2 acts)
        var state: MatchState = engine.reduce(MatchState.Setup, MatchEvent.StartMatch(config)).state
        val h1t1 = state as MatchState.TurnHandoff
        assertEquals(1, h1t1.half)
        assertEquals(1, h1t1.turnInHalf)
        assertEquals(TeamId.TEAM_1, h1t1.guesserTeam)
        assertEquals(TeamId.TEAM_2, h1t1.actorTeam)

        // Half 1 Turn 1 -> Correct (+1 Team 1)
        val active1 = engine.reduce(h1t1, MatchEvent.ActorReady).state as MatchState.TurnActive
        val res1 = engine.reduce(active1, MatchEvent.MarkCorrect(active1.turnId)).state as MatchState.TurnResult
        assertEquals(TurnOutcome.CORRECT, res1.outcome)
        assertEquals(1, res1.scores.team1Score)
        assertEquals(0, res1.scores.team2Score)

        // Half 1 Turn 2 -> TimeUp (0 pts)
        val h1t2 = engine.reduce(res1, MatchEvent.ProceedNext).state as MatchState.TurnHandoff
        assertEquals(1, h1t2.half)
        assertEquals(2, h1t2.turnInHalf)
        assertEquals(TeamId.TEAM_1, h1t2.guesserTeam)
        val active2 = engine.reduce(h1t2, MatchEvent.ActorReady).state as MatchState.TurnActive
        val res2 = engine.reduce(active2, MatchEvent.TimeUp(active2.turnId)).state as MatchState.TurnResult
        assertEquals(TurnOutcome.TIME_UP, res2.outcome)
        assertEquals(1, res2.scores.team1Score)

        // After Half 1 Turn 2 -> RoleSwap!
        val swap = engine.reduce(res2, MatchEvent.ProceedNext).state as MatchState.RoleSwap
        assertEquals(TeamId.TEAM_2, swap.nextGuesserTeam)
        assertEquals(TeamId.TEAM_1, swap.nextActorTeam)

        // Half 2 Turn 1 -> Correct (+1 Team 2)
        val h2t1 = engine.reduce(swap, MatchEvent.StartHalf2).state as MatchState.TurnHandoff
        assertEquals(2, h2t1.half)
        assertEquals(1, h2t1.turnInHalf)
        assertEquals(TeamId.TEAM_2, h2t1.guesserTeam)
        assertEquals(TeamId.TEAM_1, h2t1.actorTeam)
        val active3 = engine.reduce(h2t1, MatchEvent.ActorReady).state as MatchState.TurnActive
        val res3 = engine.reduce(active3, MatchEvent.MarkCorrect(active3.turnId)).state as MatchState.TurnResult
        assertEquals(1, res3.scores.team1Score)
        assertEquals(1, res3.scores.team2Score)

        // Half 2 Turn 2 -> Correct (+1 Team 2 -> Team 2 wins 2-1)
        val h2t2 = engine.reduce(res3, MatchEvent.ProceedNext).state as MatchState.TurnHandoff
        val active4 = engine.reduce(h2t2, MatchEvent.ActorReady).state as MatchState.TurnActive
        val res4 = engine.reduce(active4, MatchEvent.MarkCorrect(active4.turnId)).state as MatchState.TurnResult
        val summary = engine.reduce(res4, MatchEvent.ProceedNext).state as MatchState.MatchSummary
        assertEquals(1, summary.scores.team1Score)
        assertEquals(2, summary.scores.team2Score)
        assertEquals(TeamId.TEAM_2, summary.scores.winner)
    }

    @Test
    fun `skip is capped at 5 per turn and ignores 6th skip`() {
        val engine = MatchEngine(deckProvider = { testCards() }, random = Random(99))
        val handoff = engine.reduce(MatchState.Setup, MatchEvent.StartMatch(MatchConfig())).state
        var active = engine.reduce(handoff, MatchEvent.ActorReady).state as MatchState.TurnActive
        assertEquals(5, active.skipsRemaining)

        repeat(5) { expectedStep ->
            val beforeCard = active.currentCard
            active = engine.reduce(active, MatchEvent.Skip(active.turnId)).state as MatchState.TurnActive
            assertEquals(4 - expectedStep, active.skipsRemaining)
            assertTrue(active.currentCard.id != beforeCard.id)
        }

        val cardAtZero = active.currentCard
        val afterExtraSkip = engine.reduce(active, MatchEvent.Skip(active.turnId)).state as MatchState.TurnActive
        assertEquals(0, afterExtraSkip.skipsRemaining)
        assertEquals(cardAtZero.id, afterExtraSkip.currentCard.id)
    }

    @Test
    fun `atomic turnId guard ignores stale TimeUp after Correct`() {
        val engine = MatchEngine(deckProvider = { testCards() }, random = Random(5))
        val handoff = engine.reduce(MatchState.Setup, MatchEvent.StartMatch(MatchConfig())).state
        val active = engine.reduce(handoff, MatchEvent.ActorReady).state as MatchState.TurnActive

        val afterCorrect = engine.reduce(active, MatchEvent.MarkCorrect(active.turnId)).state
        assertTrue(afterCorrect is MatchState.TurnResult)

        // Stale TimeUp for the same turnId must be a no-op
        val afterStaleTimeUp = engine.reduce(afterCorrect, MatchEvent.TimeUp(active.turnId)).state
        assertEquals(afterCorrect, afterStaleTimeUp)
    }
}

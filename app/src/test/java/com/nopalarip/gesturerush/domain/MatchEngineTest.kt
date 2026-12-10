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
import org.junit.Assert.assertNotEquals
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
    fun `direct card-to-card two-half match tracks played cards without handoff screens`() {
        val engine = MatchEngine(deckProvider = { testCards() }, random = Random(1))
        val config = MatchConfig(
            team1Name = "Eagles",
            team2Name = "Tigers",
            roundsPerTeam = 2,
            difficulty = Difficulty.EASY,
            deckMode = DeckMode.Single(Category.VERB)
        )

        // StartMatch enters Half 1 Turn 1 directly
        val h1t1 = engine.reduce(MatchState.Setup, MatchEvent.StartMatch(config)).state as MatchState.TurnActive
        assertEquals(1, h1t1.half)
        assertEquals(1, h1t1.turnInHalf)
        assertEquals(TeamId.TEAM_1, h1t1.guesserTeam)

        // Tilt UP -> immediately advances to Half 1 Turn 2 with a new card
        val h1t2 = engine.reduce(h1t1, MatchEvent.MarkCorrect(h1t1.turnId)).state as MatchState.TurnActive
        assertEquals(1, h1t2.half)
        assertEquals(2, h1t2.turnInHalf)
        assertEquals(1, h1t2.scores.team1Score)
        assertNotEquals(h1t1.currentCard.id, h1t2.currentCard.id)

        // Tilt DOWN on Turn 2 -> RoleSwap
        val swap = engine.reduce(h1t2, MatchEvent.MarkPass(h1t2.turnId)).state as MatchState.RoleSwap
        assertEquals(TeamId.TEAM_2, swap.nextGuesserTeam)
        assertEquals(TeamId.TEAM_1, swap.nextActorTeam)

        // StartHalf2 enters Half 2 Turn 1 directly
        val h2t1 = engine.reduce(swap, MatchEvent.StartHalf2).state as MatchState.TurnActive
        assertEquals(2, h2t1.half)
        assertEquals(1, h2t1.turnInHalf)
        assertEquals(TeamId.TEAM_2, h2t1.guesserTeam)

        val h2t2 = engine.reduce(h2t1, MatchEvent.MarkCorrect(h2t1.turnId)).state as MatchState.TurnActive
        val summary = engine.reduce(h2t2, MatchEvent.MarkCorrect(h2t2.turnId)).state as MatchState.MatchSummary

        assertEquals(1, summary.scores.team1Score)
        assertEquals(2, summary.scores.team2Score)
        assertEquals(3, summary.scores.totalCorrect)
        assertEquals(TeamId.TEAM_2, summary.scores.winner)
        assertEquals(4, summary.playedCards.size)
        assertEquals(3, summary.playedCards.count { it.outcome == TurnOutcome.CORRECT })
        assertEquals(1, summary.playedCards.count { it.outcome == TurnOutcome.PASSED })
    }

    @Test
    fun `atomic turnId guard ignores stale event for previous card`() {
        val engine = MatchEngine(deckProvider = { testCards() }, random = Random(5))
        val turn1 = engine.reduce(MatchState.Setup, MatchEvent.StartMatch(MatchConfig())).state as MatchState.TurnActive
        val turn2 = engine.reduce(turn1, MatchEvent.MarkCorrect(turn1.turnId)).state as MatchState.TurnActive

        // Stale Pass for turn1.turnId must be ignored
        val afterStale = engine.reduce(turn2, MatchEvent.MarkPass(turn1.turnId)).state
        assertEquals(turn2, afterStale)
        assertTrue(afterStale is MatchState.TurnActive)
    }
}

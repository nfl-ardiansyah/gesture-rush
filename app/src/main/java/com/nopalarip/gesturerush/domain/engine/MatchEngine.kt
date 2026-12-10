package com.nopalarip.gesturerush.domain.engine

import com.nopalarip.gesturerush.domain.model.MatchConfig
import com.nopalarip.gesturerush.domain.model.MatchEvent
import com.nopalarip.gesturerush.domain.model.MatchState
import com.nopalarip.gesturerush.domain.model.PlayedCardRecord
import com.nopalarip.gesturerush.domain.model.ScoreBoard
import com.nopalarip.gesturerush.domain.model.TeamId
import com.nopalarip.gesturerush.domain.model.TurnOutcome
import com.nopalarip.gesturerush.domain.model.WordCard
import kotlin.random.Random

data class EngineStepResult(
    val state: MatchState,
    val deckReshuffled: Boolean = false
)

/**
 * Deterministic state machine for Gesture Rush's direct-flow cross-team tilt charades.
 *
 * - StartMatch enters Half 1 Turn 1 directly (no intermediate "I'm Ready" screen).
 * - Tilt UP (Correct) or Tilt DOWN (Pass) immediately advances to the next card.
 * - After Half 1 Turn N -> RoleSwap -> StartHalf2 enters Half 2 Turn 1 directly.
 * - After Half 2 Turn N -> MatchSummary with total score and full word-by-word history.
 */
class MatchEngine(
    private val deckProvider: (MatchConfig) -> List<WordCard>,
    private val random: Random = Random.Default
) {
    private var deckManager: DeckManager? = null

    fun peekNextCard(): WordCard? = deckManager?.peekNext()

    fun reduce(current: MatchState, event: MatchEvent): EngineStepResult = when (event) {
        is MatchEvent.StartMatch -> startNewMatch(event.config)

        is MatchEvent.MarkCorrect -> resolveTurn(current, event.turnId, TurnOutcome.CORRECT)

        is MatchEvent.MarkPass -> resolveTurn(current, event.turnId, TurnOutcome.PASSED)

        MatchEvent.StartHalf2 -> {
            if (current !is MatchState.RoleSwap) {
                EngineStepResult(current)
            } else {
                val deck = requireNotNull(deckManager) { "DeckManager not initialized." }
                val draw = deck.drawNext()
                EngineStepResult(
                    state = MatchState.TurnActive(
                        config = current.config,
                        turnId = current.nextTurnId,
                        half = 2,
                        turnInHalf = 1,
                        guesserTeam = current.nextGuesserTeam,
                        actorTeam = current.nextActorTeam,
                        scores = current.scores,
                        playedCards = current.playedCards,
                        currentCard = draw.card
                    ),
                    deckReshuffled = draw.deckReshuffled
                )
            }
        }

        MatchEvent.PlayAgain -> {
            val config = when (current) {
                is MatchState.MatchSummary -> current.config
                else -> return EngineStepResult(current)
            }
            startNewMatch(config)
        }

        MatchEvent.ReturnToSetup -> {
            deckManager = null
            EngineStepResult(MatchState.Setup)
        }
    }

    private fun startNewMatch(config: MatchConfig): EngineStepResult {
        val cards = deckProvider(config)
        require(cards.isNotEmpty()) { "Cannot start match with an empty deck." }
        val deck = DeckManager(cards, random)
        deckManager = deck
        val draw = deck.drawNext()
        return EngineStepResult(
            state = MatchState.TurnActive(
                config = config,
                turnId = 1,
                half = 1,
                turnInHalf = 1,
                guesserTeam = TeamId.TEAM_1,
                actorTeam = TeamId.TEAM_2,
                scores = ScoreBoard(),
                playedCards = emptyList(),
                currentCard = draw.card
            ),
            deckReshuffled = draw.deckReshuffled
        )
    }

    private fun resolveTurn(
        current: MatchState,
        turnId: Int,
        outcome: TurnOutcome
    ): EngineStepResult {
        if (current !is MatchState.TurnActive || current.turnId != turnId) {
            return EngineStepResult(current)
        }
        val deck = requireNotNull(deckManager) { "DeckManager not initialized." }
        deck.resolveCard(current.currentCard)

        val updatedScores = when (outcome) {
            TurnOutcome.CORRECT -> current.scores.increment(current.guesserTeam)
            TurnOutcome.PASSED -> current.scores
        }
        val updatedHistory = current.playedCards + PlayedCardRecord(
            card = current.currentCard,
            guesserTeam = current.guesserTeam,
            outcome = outcome
        )

        return when {
            current.turnInHalf < current.config.roundsPerTeam -> {
                val draw = deck.drawNext(avoidCardId = current.currentCard.id)
                EngineStepResult(
                    state = current.copy(
                        turnId = current.turnId + 1,
                        turnInHalf = current.turnInHalf + 1,
                        scores = updatedScores,
                        playedCards = updatedHistory,
                        currentCard = draw.card
                    ),
                    deckReshuffled = draw.deckReshuffled
                )
            }

            current.half == 1 -> EngineStepResult(
                state = MatchState.RoleSwap(
                    config = current.config,
                    scores = updatedScores,
                    playedCards = updatedHistory,
                    nextGuesserTeam = TeamId.TEAM_2,
                    nextActorTeam = TeamId.TEAM_1,
                    nextTurnId = current.turnId + 1
                )
            )

            else -> EngineStepResult(
                state = MatchState.MatchSummary(
                    config = current.config,
                    scores = updatedScores,
                    playedCards = updatedHistory
                )
            )
        }
    }
}

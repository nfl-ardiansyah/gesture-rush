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
 * Deterministic state machine for Gesture Rush's cross-team, two-half tilt charades match.
 *
 * - Half 1 (turns 1..N): Team 1 guesses (+1 pt, holds phone), Team 2 acts.
 * - RoleSwap interstitial.
 * - Half 2 (turns 1..N): Team 2 guesses (+1 pt, holds phone), Team 1 acts.
 * - No timer: Tilt UP = Correct (+1), Tilt DOWN = Pass (0).
 */
class MatchEngine(
    private val deckProvider: (MatchConfig) -> List<WordCard>,
    private val random: Random = Random.Default
) {
    private var deckManager: DeckManager? = null

    fun peekNextCard(): WordCard? = deckManager?.peekNext()

    fun reduce(current: MatchState, event: MatchEvent): EngineStepResult = when (event) {
        is MatchEvent.StartMatch -> startNewMatch(event.config)

        MatchEvent.ActorReady -> {
            if (current !is MatchState.TurnHandoff) {
                EngineStepResult(current)
            } else {
                val deck = requireNotNull(deckManager) { "DeckManager not initialized." }
                val draw = deck.drawNext()
                EngineStepResult(
                    state = MatchState.TurnActive(
                        config = current.config,
                        turnId = current.nextTurnId,
                        half = current.half,
                        turnInHalf = current.turnInHalf,
                        guesserTeam = current.guesserTeam,
                        actorTeam = current.actorTeam,
                        scores = current.scores,
                        playedCards = current.playedCards,
                        currentCard = draw.card
                    ),
                    deckReshuffled = draw.deckReshuffled
                )
            }
        }

        is MatchEvent.MarkCorrect -> resolveTurn(current, event.turnId, TurnOutcome.CORRECT)

        is MatchEvent.MarkPass -> resolveTurn(current, event.turnId, TurnOutcome.PASSED)

        MatchEvent.ProceedNext -> {
            if (current !is MatchState.TurnResult) {
                EngineStepResult(current)
            } else {
                val totalTurnsInHalf = current.config.roundsPerTeam
                when {
                    current.turnInHalf < totalTurnsInHalf -> EngineStepResult(
                        state = MatchState.TurnHandoff(
                            config = current.config,
                            half = current.half,
                            turnInHalf = current.turnInHalf + 1,
                            guesserTeam = current.guesserTeam,
                            actorTeam = current.actorTeam,
                            scores = current.scores,
                            playedCards = current.playedCards,
                            nextTurnId = current.nextTurnId
                        )
                    )

                    current.half == 1 -> EngineStepResult(
                        state = MatchState.RoleSwap(
                            config = current.config,
                            scores = current.scores,
                            playedCards = current.playedCards,
                            nextGuesserTeam = TeamId.TEAM_2,
                            nextActorTeam = TeamId.TEAM_1,
                            nextTurnId = current.nextTurnId
                        )
                    )

                    else -> EngineStepResult(
                        state = MatchState.MatchSummary(
                            config = current.config,
                            scores = current.scores,
                            playedCards = current.playedCards
                        )
                    )
                }
            }
        }

        MatchEvent.StartHalf2 -> {
            if (current !is MatchState.RoleSwap) {
                EngineStepResult(current)
            } else {
                EngineStepResult(
                    state = MatchState.TurnHandoff(
                        config = current.config,
                        half = 2,
                        turnInHalf = 1,
                        guesserTeam = current.nextGuesserTeam,
                        actorTeam = current.nextActorTeam,
                        scores = current.scores,
                        playedCards = current.playedCards,
                        nextTurnId = current.nextTurnId
                    )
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
        deckManager = DeckManager(cards, random)
        return EngineStepResult(
            state = MatchState.TurnHandoff(
                config = config,
                half = 1,
                turnInHalf = 1,
                guesserTeam = TeamId.TEAM_1,
                actorTeam = TeamId.TEAM_2,
                scores = ScoreBoard(),
                playedCards = emptyList(),
                nextTurnId = 1
            )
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
        deckManager?.resolveCard(current.currentCard)
        val updatedScores = when (outcome) {
            TurnOutcome.CORRECT -> current.scores.increment(current.guesserTeam)
            TurnOutcome.PASSED -> current.scores
        }
        val updatedHistory = current.playedCards + PlayedCardRecord(
            card = current.currentCard,
            guesserTeam = current.guesserTeam,
            outcome = outcome
        )
        return EngineStepResult(
            state = MatchState.TurnResult(
                config = current.config,
                half = current.half,
                turnInHalf = current.turnInHalf,
                guesserTeam = current.guesserTeam,
                actorTeam = current.actorTeam,
                scores = updatedScores,
                playedCards = updatedHistory,
                resolvedCard = current.currentCard,
                outcome = outcome,
                nextTurnId = current.turnId + 1
            )
        )
    }
}

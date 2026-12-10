package com.nopalarip.gesturerush.domain.engine

import com.nopalarip.gesturerush.domain.model.HalfEndReason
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
 * Deterministic state machine for Gesture Rush's Lives (Max Pass) + Full-Deck Clear mode.
 *
 * - Half 1 (Team 1 guesses, Team 2 acts): guesses as many cards as possible from the shuffled
 *   deck until either `passesUsedInHalf >= config.maxPasses` (out of lives) OR all cards in
 *   the deck are cleared (`DECK_CLEARED`).
 * - RoleSwap interstitial: announces Half 1 result and resets a fresh shuffled deck for Half 2.
 * - Half 2 (Team 2 guesses, Team 1 acts): same fair full-deck pool and lives.
 * - MatchSummary: winner/tie, total correct count, and word-by-word results list.
 */
class MatchEngine(
    private val deckProvider: (MatchConfig) -> List<WordCard>,
    private val random: Random = Random.Default
) {
    private var halfDeck: ArrayDeque<WordCard> = ArrayDeque()

    fun peekNextCard(): WordCard? = halfDeck.firstOrNull()

    fun reduce(current: MatchState, event: MatchEvent): EngineStepResult = when (event) {
        is MatchEvent.StartMatch -> startHalf1(event.config)

        is MatchEvent.MarkCorrect -> resolveCard(current, event.turnId, TurnOutcome.CORRECT)

        is MatchEvent.MarkPass -> resolveCard(current, event.turnId, TurnOutcome.PASSED)

        MatchEvent.StartHalf2 -> {
            if (current !is MatchState.RoleSwap) {
                EngineStepResult(current)
            } else {
                val cards = deckProvider(current.config)
                require(cards.isNotEmpty()) { "Cannot start Half 2 with an empty deck." }
                halfDeck = ArrayDeque(cards.shuffled(random))
                val firstCard = halfDeck.removeFirst()
                EngineStepResult(
                    state = MatchState.TurnActive(
                        config = current.config,
                        turnId = current.nextTurnId,
                        half = 2,
                        cardsPlayedInHalf = 1,
                        totalDeckSize = cards.size,
                        passesUsedInHalf = 0,
                        guesserTeam = current.nextGuesserTeam,
                        actorTeam = current.nextActorTeam,
                        scores = current.scores,
                        playedCards = current.playedCards,
                        currentCard = firstCard
                    )
                )
            }
        }

        MatchEvent.PlayAgain -> {
            val config = when (current) {
                is MatchState.MatchSummary -> current.config
                else -> return EngineStepResult(current)
            }
            startHalf1(config)
        }

        MatchEvent.ReturnToSetup -> {
            halfDeck.clear()
            EngineStepResult(MatchState.Setup)
        }
    }

    private fun startHalf1(config: MatchConfig): EngineStepResult {
        val cards = deckProvider(config)
        require(cards.isNotEmpty()) { "Cannot start match with an empty deck." }
        halfDeck = ArrayDeque(cards.shuffled(random))
        val firstCard = halfDeck.removeFirst()
        return EngineStepResult(
            state = MatchState.TurnActive(
                config = config,
                turnId = 1,
                half = 1,
                cardsPlayedInHalf = 1,
                totalDeckSize = cards.size,
                passesUsedInHalf = 0,
                guesserTeam = TeamId.TEAM_1,
                actorTeam = TeamId.TEAM_2,
                scores = ScoreBoard(),
                playedCards = emptyList(),
                currentCard = firstCard
            )
        )
    }

    private fun resolveCard(
        current: MatchState,
        turnId: Int,
        outcome: TurnOutcome
    ): EngineStepResult {
        if (current !is MatchState.TurnActive || current.turnId != turnId) {
            return EngineStepResult(current)
        }

        val updatedScores = when (outcome) {
            TurnOutcome.CORRECT -> current.scores.increment(current.guesserTeam)
            TurnOutcome.PASSED -> current.scores
        }
        val updatedPasses = when (outcome) {
            TurnOutcome.CORRECT -> current.passesUsedInHalf
            TurnOutcome.PASSED -> current.passesUsedInHalf + 1
        }
        val updatedHistory = current.playedCards + PlayedCardRecord(
            card = current.currentCard,
            guesserTeam = current.guesserTeam,
            outcome = outcome
        )

        val outOfLives = updatedPasses >= current.config.maxPasses
        val deckCleared = halfDeck.isEmpty()

        return when {
            !outOfLives && !deckCleared -> {
                val nextCard = halfDeck.removeFirst()
                EngineStepResult(
                    state = current.copy(
                        turnId = current.turnId + 1,
                        cardsPlayedInHalf = current.cardsPlayedInHalf + 1,
                        passesUsedInHalf = updatedPasses,
                        scores = updatedScores,
                        playedCards = updatedHistory,
                        currentCard = nextCard
                    )
                )
            }

            current.half == 1 -> EngineStepResult(
                state = MatchState.RoleSwap(
                    config = current.config,
                    scores = updatedScores,
                    playedCards = updatedHistory,
                    half1EndReason = if (outOfLives) HalfEndReason.OUT_OF_LIVES else HalfEndReason.DECK_CLEARED,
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

package com.nopalarip.gesturerush.domain.model

enum class TeamId {
    TEAM_1,
    TEAM_2;

    fun opposite(): TeamId = when (this) {
        TEAM_1 -> TEAM_2
        TEAM_2 -> TEAM_1
    }
}

enum class TurnOutcome {
    CORRECT,
    PASSED
}

enum class HalfEndReason {
    OUT_OF_LIVES,
    DECK_CLEARED
}

data class PlayedCardRecord(
    val card: WordCard,
    val guesserTeam: TeamId,
    val outcome: TurnOutcome
)

data class ScoreBoard(
    val team1Score: Int = 0,
    val team2Score: Int = 0
) {
    fun scoreOf(teamId: TeamId): Int = when (teamId) {
        TeamId.TEAM_1 -> team1Score
        TeamId.TEAM_2 -> team2Score
    }

    fun increment(teamId: TeamId): ScoreBoard = when (teamId) {
        TeamId.TEAM_1 -> copy(team1Score = team1Score + 1)
        TeamId.TEAM_2 -> copy(team2Score = team2Score + 1)
    }

    val totalCorrect: Int get() = team1Score + team2Score

    val winner: TeamId?
        get() = when {
            team1Score > team2Score -> TeamId.TEAM_1
            team2Score > team1Score -> TeamId.TEAM_2
            else -> null
        }
}

sealed interface MatchState {
    data object Setup : MatchState

    data class TurnActive(
        val config: MatchConfig,
        val turnId: Int,
        val half: Int,
        val cardsPlayedInHalf: Int,
        val totalDeckSize: Int,
        val passesUsedInHalf: Int,
        val guesserTeam: TeamId,
        val actorTeam: TeamId,
        val scores: ScoreBoard,
        val playedCards: List<PlayedCardRecord>,
        val currentCard: WordCard
    ) : MatchState {
        val livesRemaining: Int
            get() = (config.maxPasses - passesUsedInHalf).coerceAtLeast(0)
    }

    data class RoleSwap(
        val config: MatchConfig,
        val scores: ScoreBoard,
        val playedCards: List<PlayedCardRecord>,
        val half1EndReason: HalfEndReason,
        val nextGuesserTeam: TeamId,
        val nextActorTeam: TeamId,
        val nextTurnId: Int
    ) : MatchState

    data class MatchSummary(
        val config: MatchConfig,
        val scores: ScoreBoard,
        val playedCards: List<PlayedCardRecord>
    ) : MatchState
}

sealed interface MatchEvent {
    data class StartMatch(val config: MatchConfig) : MatchEvent
    data class MarkCorrect(val turnId: Int) : MatchEvent
    data class MarkPass(val turnId: Int) : MatchEvent
    data object StartHalf2 : MatchEvent
    data object PlayAgain : MatchEvent
    data object ReturnToSetup : MatchEvent
}

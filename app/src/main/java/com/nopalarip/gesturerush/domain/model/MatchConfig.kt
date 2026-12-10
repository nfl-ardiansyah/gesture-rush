package com.nopalarip.gesturerush.domain.model

sealed interface DeckMode {
    data class Single(val category: Category) : DeckMode
    data class Mix(val first: Category, val second: Category) : DeckMode
}

enum class SetupValidationError(val message: String) {
    TEAM_1_BLANK("Team 1 name cannot be empty."),
    TEAM_1_TOO_LONG("Team 1 name must be at most 24 characters."),
    TEAM_2_BLANK("Team 2 name cannot be empty."),
    TEAM_2_TOO_LONG("Team 2 name must be at most 24 characters."),
    TIMER_OUT_OF_RANGE("Turn timer must be between 10 and 300 seconds."),
    ROUNDS_OUT_OF_RANGE("Rounds per team must be between 1 and 20."),
    MIX_CATEGORIES_NOT_DISTINCT("Mix Mode requires 2 different categories.")
}

data class MatchConfig(
    val team1Name: String = "Team 1",
    val team2Name: String = "Team 2",
    val turnDurationSeconds: Int = 60,
    val roundsPerTeam: Int = 5,
    val difficulty: Difficulty = Difficulty.EASY,
    val deckMode: DeckMode = DeckMode.Single(Category.ANIMAL)
) {
    val trimmedTeam1Name: String get() = team1Name.trim()
    val trimmedTeam2Name: String get() = team2Name.trim()

    fun teamName(teamId: TeamId): String = when (teamId) {
        TeamId.TEAM_1 -> trimmedTeam1Name.ifBlank { "Team 1" }
        TeamId.TEAM_2 -> trimmedTeam2Name.ifBlank { "Team 2" }
    }

    fun validate(): List<SetupValidationError> = buildList {
        val t1 = team1Name.trim()
        val t2 = team2Name.trim()
        if (t1.isEmpty()) add(SetupValidationError.TEAM_1_BLANK)
        else if (t1.length > MAX_TEAM_NAME_LENGTH) add(SetupValidationError.TEAM_1_TOO_LONG)

        if (t2.isEmpty()) add(SetupValidationError.TEAM_2_BLANK)
        else if (t2.length > MAX_TEAM_NAME_LENGTH) add(SetupValidationError.TEAM_2_TOO_LONG)

        if (turnDurationSeconds !in MIN_TIMER_SECONDS..MAX_TIMER_SECONDS) {
            add(SetupValidationError.TIMER_OUT_OF_RANGE)
        }
        if (roundsPerTeam !in MIN_ROUNDS_PER_TEAM..MAX_ROUNDS_PER_TEAM) {
            add(SetupValidationError.ROUNDS_OUT_OF_RANGE)
        }
        if (deckMode is DeckMode.Mix && deckMode.first == deckMode.second) {
            add(SetupValidationError.MIX_CATEGORIES_NOT_DISTINCT)
        }
    }

    companion object {
        const val MAX_TEAM_NAME_LENGTH = 24
        const val MIN_TIMER_SECONDS = 10
        const val MAX_TIMER_SECONDS = 300
        const val MIN_ROUNDS_PER_TEAM = 1
        const val MAX_ROUNDS_PER_TEAM = 20
        const val MAX_SKIPS_PER_TURN = 5
    }
}

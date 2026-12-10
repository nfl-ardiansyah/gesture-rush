package com.nopalarip.gesturerush.domain

import com.nopalarip.gesturerush.domain.model.Category
import com.nopalarip.gesturerush.domain.model.DeckMode
import com.nopalarip.gesturerush.domain.model.MatchConfig
import com.nopalarip.gesturerush.domain.model.SetupValidationError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchConfigValidationTest {

    @Test
    fun `default config is valid`() {
        assertTrue(MatchConfig().validate().isEmpty())
    }

    @Test
    fun `blank or overlong team names fail validation`() {
        val errors = MatchConfig(
            team1Name = "   ",
            team2Name = "A".repeat(25)
        ).validate()
        assertTrue(SetupValidationError.TEAM_1_BLANK in errors)
        assertTrue(SetupValidationError.TEAM_2_TOO_LONG in errors)
    }

    @Test
    fun `out of range timer and rounds fail validation`() {
        val low = MatchConfig(turnDurationSeconds = 5, roundsPerTeam = 0).validate()
        assertTrue(SetupValidationError.TIMER_OUT_OF_RANGE in low)
        assertTrue(SetupValidationError.ROUNDS_OUT_OF_RANGE in low)

        val high = MatchConfig(turnDurationSeconds = 301, roundsPerTeam = 21).validate()
        assertTrue(SetupValidationError.TIMER_OUT_OF_RANGE in high)
        assertTrue(SetupValidationError.ROUNDS_OUT_OF_RANGE in high)
    }

    @Test
    fun `mix mode requires two distinct categories`() {
        val same = MatchConfig(deckMode = DeckMode.Mix(Category.ANIMAL, Category.ANIMAL)).validate()
        assertEquals(listOf(SetupValidationError.MIX_CATEGORIES_NOT_DISTINCT), same)

        val distinct = MatchConfig(deckMode = DeckMode.Mix(Category.ANIMAL, Category.FOODS)).validate()
        assertTrue(distinct.isEmpty())
    }
}

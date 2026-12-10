package com.nopalarip.gesturerush.domain

import com.nopalarip.gesturerush.domain.engine.DeckManager
import com.nopalarip.gesturerush.domain.model.AssetType
import com.nopalarip.gesturerush.domain.model.Category
import com.nopalarip.gesturerush.domain.model.Difficulty
import com.nopalarip.gesturerush.domain.model.WordCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class DeckManagerTest {

    private fun sampleCards(count: Int): List<WordCard> = (1..count).map { i ->
        WordCard(
            id = "animal_easy_%02d".format(i),
            word = "Word $i",
            category = Category.ANIMAL,
            difficulty = Difficulty.EASY,
            assetPath = "cards/animal/animal_easy_%02d.webp".format(i),
            assetType = AssetType.ILLUSTRATION,
            license = "CC0-1.0",
            attribution = "Test"
        )
    }

    @Test
    fun `skipped cards recycle before any resolved card repeats`() {
        val deck = DeckManager(sampleCards(3), Random(42))

        val first = deck.drawNext()
        assertFalse(first.deckReshuffled)

        // Skip first card -> gets second card
        val second = deck.skipAndDraw(first.card)
        assertFalse(second.deckReshuffled)
        assertNotEquals(first.card.id, second.card.id)

        // Resolve second card
        deck.resolveCard(second.card)

        // Draw third fresh card and resolve it
        val third = deck.drawNext()
        assertFalse(third.deckReshuffled)
        deck.resolveCard(third.card)

        // Next draw MUST recycle the skipped first card without triggering full reshuffle
        val recycled = deck.drawNext()
        assertFalse(recycled.deckReshuffled)
        assertEquals(first.card.id, recycled.card.id)
        deck.resolveCard(recycled.card)

        // Only now that all 3 cards are resolved should full reshuffle occur
        val afterAllResolved = deck.drawNext()
        assertTrue(afterAllResolved.deckReshuffled)
    }

    @Test
    fun `skip does not immediately redraw same card when deck has multiple cards`() {
        val deck = DeckManager(sampleCards(2), Random(7))
        val first = deck.drawNext().card
        val afterSkip = deck.skipAndDraw(first).card
        assertNotEquals(first.id, afterSkip.id)
    }
}

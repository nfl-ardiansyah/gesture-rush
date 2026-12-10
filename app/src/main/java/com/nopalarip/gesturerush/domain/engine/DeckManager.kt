package com.nopalarip.gesturerush.domain.engine

import com.nopalarip.gesturerush.domain.model.WordCard
import kotlin.random.Random

data class DrawResult(
    val card: WordCard,
    val deckReshuffled: Boolean
)

/**
 * Two-queue recycle deck manager.
 *
 * Skipped (unguessed) cards always re-enter the fresh deck before any previously
 * resolved card is repeated. When the entire deck has been resolved, resolved cards
 * are reshuffled and [DrawResult.deckReshuffled] is set to true.
 */
class DeckManager(
    initialCards: List<WordCard>,
    private val random: Random = Random.Default
) {
    private val freshDeck = ArrayDeque<WordCard>()
    private val skippedRecycleQueue = ArrayDeque<WordCard>()
    private val resolvedCards = mutableListOf<WordCard>()

    init {
        require(initialCards.isNotEmpty()) { "DeckManager requires at least 1 card." }
        freshDeck.addAll(initialCards.shuffled(random))
    }

    val totalCardCount: Int
        get() = freshDeck.size + skippedRecycleQueue.size + resolvedCards.size

    fun peekNext(): WordCard? = freshDeck.firstOrNull()

    fun drawNext(avoidCardId: String? = null): DrawResult {
        var reshuffled = false

        if (freshDeck.isEmpty()) {
            if (skippedRecycleQueue.isNotEmpty()) {
                val recycled = skippedRecycleQueue.toList().shuffled(random)
                skippedRecycleQueue.clear()
                freshDeck.addAll(recycled)
            } else if (resolvedCards.isNotEmpty()) {
                val recycled = resolvedCards.toList().shuffled(random)
                resolvedCards.clear()
                freshDeck.addAll(recycled)
                reshuffled = true
            }
        }

        if (freshDeck.size > 1 && avoidCardId != null && freshDeck.first().id == avoidCardId) {
            val first = freshDeck.removeFirst()
            freshDeck.addLast(first)
        }

        return DrawResult(
            card = freshDeck.removeFirst(),
            deckReshuffled = reshuffled
        )
    }

    fun skipAndDraw(currentCard: WordCard): DrawResult {
        skippedRecycleQueue.addLast(currentCard)
        return drawNext(avoidCardId = currentCard.id)
    }

    fun resolveCard(card: WordCard) {
        resolvedCards.add(card)
    }
}

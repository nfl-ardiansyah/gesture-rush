package com.nopalarip.gesturerush.data

import android.content.Context
import com.nopalarip.gesturerush.domain.model.AssetType
import com.nopalarip.gesturerush.domain.model.Category
import com.nopalarip.gesturerush.domain.model.DeckMode
import com.nopalarip.gesturerush.domain.model.Difficulty
import com.nopalarip.gesturerush.domain.model.WordCard
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class CatalogFileDto(
    val schemaVersion: Int,
    val cards: List<WordCardDto>
)

@Serializable
private data class WordCardDto(
    val id: String,
    val word: String,
    val category: String,
    val difficulty: String,
    val assetPath: String,
    val assetType: String,
    val license: String,
    val attribution: String
)

data class AssetAttribution(
    val license: String,
    val attribution: String,
    val cardCount: Int
)

class CatalogRepository(
    private val context: Context
) {
    private val json = Json { ignoreUnknownKeys = true }

    private val allCards: List<WordCard> by lazy {
        val raw = context.assets.open("catalog.json").bufferedReader().use { it.readText() }
        val dto = json.decodeFromString<CatalogFileDto>(raw)
        dto.cards.map { c ->
            WordCard(
                id = c.id,
                word = c.word,
                category = Category.valueOf(c.category),
                difficulty = Difficulty.valueOf(c.difficulty),
                assetPath = c.assetPath,
                assetType = AssetType.valueOf(c.assetType),
                license = c.license,
                attribution = c.attribution
            )
        }
    }

    private val indexed: Map<Pair<Category, Difficulty>, List<WordCard>> by lazy {
        allCards.groupBy { it.category to it.difficulty }
    }

    fun cardsFor(deckMode: DeckMode, difficulty: Difficulty): List<WordCard> = when (deckMode) {
        is DeckMode.Single -> indexed[deckMode.category to difficulty].orEmpty()
        is DeckMode.Mix -> indexed[deckMode.first to difficulty].orEmpty() +
            indexed[deckMode.second to difficulty].orEmpty()
    }

    fun cardCountFor(deckMode: DeckMode, difficulty: Difficulty): Int =
        cardsFor(deckMode, difficulty).size

    fun totalCardsByCategory(): Map<Category, Int> =
        allCards.groupingBy { it.category }.eachCount()

    fun attributions(): List<AssetAttribution> = allCards
        .groupBy { it.license to it.attribution }
        .map { (key, list) ->
            AssetAttribution(
                license = key.first,
                attribution = key.second,
                cardCount = list.size
            )
        }
        .sortedByDescending { it.cardCount }
}

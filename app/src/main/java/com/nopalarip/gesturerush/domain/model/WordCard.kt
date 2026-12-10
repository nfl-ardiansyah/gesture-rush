package com.nopalarip.gesturerush.domain.model

enum class AssetType {
    ILLUSTRATION,
    PHOTO_FAILOVER
}

data class WordCard(
    val id: String,
    val word: String,
    val category: Category,
    val difficulty: Difficulty,
    val assetPath: String,
    val assetType: AssetType,
    val license: String,
    val attribution: String
)

package com.nopalarip.gesturerush.domain.model

enum class Difficulty(
    val displayName: String,
    val ageHint: String
) {
    EASY("Easy", "Ages 6–9"),
    MEDIUM("Medium", "Ages 10–14"),
    HARD("Hard", "Ages 15–18")
}

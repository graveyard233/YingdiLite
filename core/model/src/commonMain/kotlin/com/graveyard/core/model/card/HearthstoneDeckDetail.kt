package com.graveyard.core.model.card

data class HearthstoneDeckDetail(
    val id: Long,
    val name: String,
    val player: String,
    val faction: String,
    val format: String,
    val runes: HearthstoneDeckRunes,
    val price: Int?,
    val goldPrice: Int?,
    val remark: String,
    val code: String?,
    val mainDeck: List<HearthstoneDeckCard>,
    val manaCurve: List<Int>,
    val cardTypes: Map<String, Int>,
    val likes: Int,
    val dislikes: Int,
    val vote: HearthstoneDeckVote,
) : DeckDetail

data class HearthstoneDeckCard(
    val count: Int,
    val card: HearthstoneCard,
    val thumbnailUrl: String?,
    val runes: HearthstoneDeckRunes,
)

data class HearthstoneDeckRunes(
    val blood: Int = 0,
    val frost: Int = 0,
    val unholy: Int = 0,
)

enum class HearthstoneDeckVote {
    None,
    Like,
    Dislike,
}

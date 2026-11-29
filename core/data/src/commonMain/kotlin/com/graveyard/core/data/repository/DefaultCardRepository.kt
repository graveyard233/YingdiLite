package com.graveyard.core.data.repository

import com.graveyard.core.data.mapper.toHearthstoneCard
import com.graveyard.core.data.mapper.toHearthstoneDeckDetail
import com.graveyard.core.data.network.YingdiData
import com.graveyard.core.data.result.DataError
import com.graveyard.core.data.result.DataException
import com.graveyard.core.data.result.DataResult
import com.graveyard.core.data.result.toDataException
import com.graveyard.core.model.card.CardDetail
import com.graveyard.core.model.card.DeckDetail
import com.graveyard.core.model.card.Game
import com.graveyard.core.model.card.HearthstoneCard
import com.graveyard.core.model.card.normalizeCardId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

internal class DefaultCardRepository(
    private val remoteDataSource: YingdiData,
) : CardRepository {
    override suspend fun getDeck(game: Game, deckId: Long): DataResult<DeckDetail> {
        return try {
            if (deckId <= 0L) throw DataException(DataError.Parsing)
            val detail = when (game) {
                Game.Hearthstone -> {
                    val response = remoteDataSource.getHearthstoneDeck(deckId)
                    val deck = response.deck ?: throw DataException(DataError.Parsing)
                    val cards = response.cards ?: throw DataException(DataError.Parsing)
                    deck.toHearthstoneDeckDetail(cards, response.likeOrHate)
                }
            }
            DataResult.Success(detail)
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            currentCoroutineContext().ensureActive()
            DataResult.Failure(exception.toDataException().error)
        }
    }

    override suspend fun getCard(game: Game, cardId: String): DataResult<CardDetail> {
        val normalizedId = game.normalizeCardId(cardId) ?: return DataResult.Failure(DataError.Parsing)
        return when (game) {
            Game.Hearthstone -> getHearthstoneCard(normalizedId.toLong())
        }
    }

    override suspend fun getHearthstoneCard(cardId: Long): DataResult<HearthstoneCard> {
        return try {
            if (cardId <= 0L) throw DataException(DataError.Parsing)
            val response = remoteDataSource.getHearthstoneCard(cardId)
            val card = response.card ?: throw DataException(DataError.Parsing)
            val details = withContext(Dispatchers.Default) {
                card.toHearthstoneCard(includeRuleFormatting = true).copy(
                    relatedCards = response.relatedCards.map { it.toHearthstoneCard(includeRuleFormatting = true) },
                )
            }
            currentCoroutineContext().ensureActive()
            DataResult.Success(details)
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            currentCoroutineContext().ensureActive()
            DataResult.Failure(exception.toDataException().error)
        }
    }
}

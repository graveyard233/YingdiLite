package com.graveyard.core.data.repository

import com.graveyard.core.data.mapper.toHearthstoneDeckDetail
import com.graveyard.core.data.network.YingdiData
import com.graveyard.core.data.result.DataError
import com.graveyard.core.data.result.DataException
import com.graveyard.core.data.result.DataResult
import com.graveyard.core.data.result.toDataException
import com.graveyard.core.model.card.DeckDetail
import com.graveyard.core.model.card.Game
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal class DefaultDeckRepository(
    private val remoteDataSource: YingdiData,
) : DeckRepository {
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
}

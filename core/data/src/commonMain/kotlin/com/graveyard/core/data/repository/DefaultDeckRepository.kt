package com.graveyard.core.data.repository

import com.graveyard.core.data.network.YingdiData
import com.graveyard.core.data.result.DataError
import com.graveyard.core.data.result.DataException
import com.graveyard.core.data.result.DataResult
import com.graveyard.core.data.result.toDataException
import com.graveyard.core.model.card.DeckDetail
import com.graveyard.core.model.card.DeckGame
import com.graveyard.core.model.card.HearthstoneDeckDetail
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal class DefaultDeckRepository(
    private val remoteDataSource: YingdiData,
) : DeckRepository {
    override suspend fun getDeck(game: DeckGame, deckId: Long): DataResult<DeckDetail> {
        return try {
            if (deckId <= 0L) throw DataException(DataError.Parsing)
            val detail = when (game) {
                DeckGame.Hearthstone -> {
                    val response = remoteDataSource.getHearthstoneDeck(deckId)
                    val deck = response.deck ?: throw DataException(DataError.Parsing)
                    HearthstoneDeckDetail(id = deck.id, name = deck.name.orEmpty())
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

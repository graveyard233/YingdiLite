package com.graveyard.core.data.repository

import com.graveyard.core.data.network.YingdiData
import com.graveyard.core.data.result.DataError
import com.graveyard.core.data.result.DataResult
import com.graveyard.core.data.result.toDataException
import com.graveyard.core.model.post.PostVote
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal class PostInteractionWriter(private val remote: YingdiData) {
    suspend fun setVote(postId: Long, vote: PostVote, userId: Long): DataResult<Unit> = write(postId, userId) {
        remote.setPostVote(postId, vote.action, expectedUserId = userId)
    }

    /** The caller compares the confirmed server state with the target before toggling. */
    suspend fun toggleCollection(postId: Long, userId: Long): DataResult<Unit> = write(postId, userId) {
        remote.togglePostCollection(postId, expectedUserId = userId)
    }

    private suspend fun write(postId: Long, userId: Long, operation: suspend () -> Unit): DataResult<Unit> {
        if (postId <= 0 || userId <= 0) return DataResult.Failure(DataError.Parsing)
        return try {
            operation()
            currentCoroutineContext().ensureActive()
            DataResult.Success(Unit)
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            currentCoroutineContext().ensureActive()
            DataResult.Failure(exception.toDataException().error)
        }
    }
}

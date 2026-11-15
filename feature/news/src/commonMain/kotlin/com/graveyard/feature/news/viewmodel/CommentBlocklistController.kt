package com.graveyard.feature.news.viewmodel

import com.graveyard.core.data.repository.UserSettingRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** A completed local block or unblock. A null error means the write has committed. */
data class CommentBlocklistFeedback(
    val id: Long,
    val userId: Long,
    val error: Throwable? = null,
    val isBlocked: Boolean = false,
)

data class CommentBlocklistActionState(
    val pendingUserIds: Set<Long> = emptySet(),
    val feedback: CommentBlocklistFeedback? = null,
)

/** UI actions belong to the page; confirmed membership comes from shared settings. */
internal class CommentBlocklistController(
    private val scope: CoroutineScope,
    private val userSettingRepository: UserSettingRepository,
) {
    val state = userSettingRepository.localBlocklistState

    // No initial empty membership: consumers must wait for the first successful read.
    val blockedUserIds: Flow<Set<Long>> = state
        .map { it.snapshot?.blockedUserIds }
        .filterNotNull()
        .distinctUntilChanged()

    private val mutableActions = MutableStateFlow(CommentBlocklistActionState())
    val actions = mutableActions.asStateFlow()
    private var feedbackId = 0L

    fun retry() = userSettingRepository.retryLocalBlocklist()

    fun blockUser(userId: Long, username: String, avatarUrl: String) =
        changeBlock(userId, isBlocked = true) {
            userSettingRepository.blockUser(userId, username, avatarUrl)
        }

    fun unblockUser(userId: Long) = changeBlock(userId, isBlocked = false) {
        userSettingRepository.unblockUser(userId)
    }

    private fun changeBlock(userId: Long, isBlocked: Boolean, write: suspend () -> Unit) {
        if (userId <= 0L || !state.value.isLoaded) return
        val previous = mutableActions.getAndUpdate {
            if (userId in it.pendingUserIds) it
            else it.copy(pendingUserIds = it.pendingUserIds + userId, feedback = null)
        }
        if (userId in previous.pendingUserIds) return
        scope.launch {
            try {
                write()
                currentCoroutineContext().ensureActive()
                val feedback = CommentBlocklistFeedback(++feedbackId, userId, isBlocked = isBlocked)
                mutableActions.update { it.copy(feedback = feedback) }
            } catch (exception: Exception) {
                if (exception is CancellationException) throw exception
                val feedback = CommentBlocklistFeedback(++feedbackId, userId, exception, isBlocked)
                mutableActions.update { it.copy(feedback = feedback) }
            } finally {
                mutableActions.update { it.copy(pendingUserIds = it.pendingUserIds - userId) }
            }
        }
    }

    fun consumeFeedback(id: Long) {
        mutableActions.update {
            if (it.feedback?.id == id) it.copy(feedback = null) else it
        }
    }
}

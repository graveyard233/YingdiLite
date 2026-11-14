package com.graveyard.feature.mine.auth

import com.graveyard.core.data.auth.AuthState
import com.graveyard.core.data.auth.LoginTrace
import com.graveyard.core.data.repository.AuthRepository
import com.graveyard.core.data.result.DataError
import com.graveyard.core.data.result.DataResult
import com.graveyard.core.utils.logging.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Application-scoped submission; removing a login NavEntry does not cancel it. */
class MineLoginCoordinator(
    private val authRepository: AuthRepository,
    private val scope: CoroutineScope,
) {
    private val mutableState = MutableStateFlow(MineLoginState())
    val state = mutableState.asStateFlow()
    val authState = authRepository.state

    internal fun loginWithPhone(countryCode: String, phone: String, password: String): Boolean =
        submit("Phone") { authRepository.loginWithPhone(countryCode, phone, password) }

    internal fun loginWithAccount(account: String, password: String): Boolean =
        submit("Account") { authRepository.loginWithAccount(account, password) }

    /** Acknowledge only the failure that the feedback host is about to display. */
    internal fun consumeFailure(attemptId: Long): Boolean {
        val current = mutableState.value
        return current.attemptId == attemptId && current.error != null &&
            mutableState.compareAndSet(current, current.copy(error = null))
    }

    private fun submit(method: String, request: suspend () -> DataResult<Unit>): Boolean {
        val submission = reserveSubmission()
        if (submission == null) {
            Logger.w(
                LoginTrace.TAG,
                "event=submit_rejected currentAttempt=${state.value.attemptId} method=$method " +
                    "isSubmitting=${state.value.isSubmitting} auth=${authState.value::class.simpleName} " +
                    "scopeActive=${scope.isActive}",
            )
            return false
        }
        val trace = LoginTrace(submission.attemptId)
        trace.stage("reserved", "method=$method scopeActive=${scope.isActive}")
        // The captured credentials belong only to this operation, never to observable/saved state.
        val job = scope.launch(trace) {
            try {
                trace.stage("coroutine_started")
                val error = when (val result = request()) {
                    is DataResult.Success -> null
                    is DataResult.Failure -> result.error
                }
                if (error != null) trace.failure(error)
                trace.stage("repository_returned", "success=${error == null}")
                mutableState.update { current ->
                    if (current.attemptId == submission.attemptId) {
                        current.copy(isSubmitting = false, error = error)
                    } else current
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                trace.warning("unexpected_failure", "exception=${exception::class.simpleName}")
                mutableState.update { current ->
                    if (current.attemptId == submission.attemptId) {
                        current.copy(isSubmitting = false, error = DataError.Unknown)
                    } else current
                }
            }
        }
        // A sibling monitor does not keep the request Job alive and never cancels the request.
        val monitor = scope.launch {
            delay(10_000L)
            if (!job.isCompleted) {
                trace.warning(
                    "still_pending",
                    "jobActive=${job.isActive} jobCancelled=${job.isCancelled} scopeActive=${scope.isActive}",
                )
            }
        }
        // Also runs if DEFAULT launch was cancelled before entering its body (and its try/finally).
        job.invokeOnCompletion { cause ->
            monitor.cancel()
            mutableState.update { current ->
                if (current.attemptId == submission.attemptId) current.copy(isSubmitting = false) else current
            }
            val details = "cancelled=${job.isCancelled} exception=${cause?.let { it::class.simpleName }} " +
                "cause=${cause?.cause?.let { it::class.simpleName }} scopeActive=${scope.isActive} " +
                "scopeCancelled=${scope.coroutineContext[Job]?.isCancelled} " +
                "currentAttempt=${state.value.attemptId} isSubmitting=${state.value.isSubmitting}"
            if (cause == null) trace.event("job_completed", details)
            else trace.warning("job_completed", details)
        }
        return true
    }

    private fun reserveSubmission(): MineLoginState? {
        while (true) {
            val current = mutableState.value
            if (current.isSubmitting || authState.value != AuthState.Guest || !scope.isActive) return null
            val next = MineLoginState(attemptId = current.attemptId + 1, isSubmitting = true)
            if (mutableState.compareAndSet(current, next)) return next
        }
    }
}

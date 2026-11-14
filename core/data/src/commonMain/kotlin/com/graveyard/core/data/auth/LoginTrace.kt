package com.graveyard.core.data.auth

import com.graveyard.core.data.result.DataError
import com.graveyard.core.utils.logging.Logger
import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext
import kotlin.random.Random
import kotlin.time.TimeSource
import kotlinx.coroutines.flow.MutableStateFlow

/** Per-submission diagnostics, propagated without adding credentials or tracing arguments to APIs. */
class LoginTrace(val attemptId: Long) : AbstractCoroutineContextElement(Key) {
    companion object Key : CoroutineContext.Key<LoginTrace> {
        const val TAG = "LoginFlow"
    }

    // attemptId can restart when the coordinator is recreated; traceId distinguishes those runs.
    private val traceId = Random.nextLong().toULong().toString(16)
    private val started = TimeSource.Monotonic.markNow()
    private val lastStage = MutableStateFlow("reserved")

    /** Only pass fixed stage names and safe metadata, never request/response bodies or credentials. */
    fun stage(name: String, details: String = "") {
        lastStage.value = name
        Logger.i(TAG, format("stage=$name $details"))
    }

    fun event(name: String, details: String = "") {
        Logger.i(TAG, format("event=$name lastStage=${lastStage.value} $details"))
    }

    fun warning(name: String, details: String = "") {
        Logger.w(TAG, format("event=$name lastStage=${lastStage.value} $details"))
    }

    fun failure(error: DataError) {
        // Business messages and exception messages can echo credentials; log only safe categories/codes.
        val details = when (error) {
            is DataError.Http -> "kind=Http status=${error.statusCode}"
            is DataError.Business -> {
                val code = error.retCode?.takeIf { it.length in 1..16 && it.all { c -> c in '0'..'9' } }
                "kind=Business code=${code ?: "omitted"}"
            }
            else -> "kind=${error::class.simpleName}"
        }
        warning("request_failed", details)
    }

    private fun format(details: String): String =
        "[trace=$traceId attempt=$attemptId] $details elapsedMs=${started.elapsedNow().inWholeMilliseconds}"
}

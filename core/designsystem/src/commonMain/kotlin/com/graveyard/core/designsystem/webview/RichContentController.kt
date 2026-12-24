package com.graveyard.core.designsystem.webview

import com.graveyard.core.designsystem.webview.platform.ParentScrollResult

/** Commands target the mounted content view; calls after unmount do nothing. */
class RichContentController {
    internal var scrollToTopCommand: (() -> Unit)? = null
    internal var scrollToBottomCommand: (() -> Unit)? = null
    internal var stopScrollCommand: (() -> Unit)? = null
    internal var findInPageCommand: ((String, Boolean) -> Unit)? = null
    internal var clearFindInPageCommand: (() -> Unit)? = null
    internal var scrollFromParentCommand: ((Float) -> ParentScrollResult)? = null

    /** Consume a signed parent delta in Compose pixels without starting another fling. */
    fun scrollFromParent(delta: Float): Float = scrollFromParentWithResult(delta).consumed

    /** Only a mounted view that handled this frame can confirm the document is at the top. */
    fun scrollFromParentWithResult(delta: Float): ParentScrollResult {
        if (!delta.isFinite() || delta == 0f) return ParentScrollResult.Unavailable
        return scrollFromParentCommand?.invoke(delta) ?: ParentScrollResult.Unavailable
    }

    /** Stop an ongoing gesture or fling without changing the document position. */
    fun stopScroll() {
        stopScrollCommand?.invoke()
    }

    fun findInPage(query: String, forward: Boolean = true) {
        if (query.isNotBlank()) findInPageCommand?.invoke(query, forward)
    }

    fun clearFindInPage() {
        clearFindInPageCommand?.invoke()
    }

    fun scrollToTop() {
        scrollToTopCommand?.invoke()
    }

    /** Move the mounted document to its current bottom without starting a fling. */
    fun scrollToBottom() {
        scrollToBottomCommand?.invoke()
    }
}

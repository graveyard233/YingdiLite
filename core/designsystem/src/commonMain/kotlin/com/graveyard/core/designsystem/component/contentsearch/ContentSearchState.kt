package com.graveyard.core.designsystem.component.contentsearch

import androidx.compose.runtime.*
import androidx.compose.ui.text.input.TextFieldValue

@Composable
fun rememberContentSearchState(contentId: Any): ContentSearchState = remember(contentId) { ContentSearchState() }

/** 一次输入沿用同一个阅读起点。切换结果、手动拖动或清空后才重新取起点。 */
class ContentSearchState(private val onResetAnchor: () -> Unit = {}) {
    class Request(val query: String, val index: Int? = null, val immediate: Boolean = false)

    var active by mutableStateOf(false)
        private set
    var input by mutableStateOf(TextFieldValue())
        private set
    var request by mutableStateOf<Request?>(null)
        private set
    var pending by mutableStateOf(false)
        private set
    var count by mutableIntStateOf(0)
        private set
    var index by mutableIntStateOf(0)
        private set
    internal var webAnchor: Double? = null
    internal var webOffset = 0.0
        private set

    fun onScrollPositionChanged(offset: Double) {
        webOffset = offset
    }

    var readingManually = false
        private set

    // 退出时立即终止查找和高亮，底栏只保留最后一帧显示数据。
    internal data class Display(val input: TextFieldValue, val hasQuery: Boolean, val pending: Boolean, val count: Int, val index: Int)
    private var outgoing: Display? = null
    internal val display: Display get() = outgoing ?: Display(input, request != null, pending, count, index)

    fun open() {
        outgoing = null
        active = true
    }

    internal fun finishExit() {
        if (!active) outgoing = null
    }

    fun close() {
        outgoing = display
        active = false
        readingManually = false
        input = TextFieldValue()
        request = null
        resetAnchor()
        complete(0, 0)
    }

    fun onDrag() {
        readingManually = true
        resetAnchor()
    }

    private fun resetAnchor() {
        onResetAnchor()
        webAnchor = null
    }

    fun edit(value: TextFieldValue) {
        val changed = value.text != input.text || value.composition != input.composition
        input = value
        if (!changed) return
        readingManually = false
        if (value.text.isBlank()) resetAnchor()
        complete(0, 0)
        request = if (value.composition == null && value.text.isNotBlank()) Request(value.text) else null
        pending = request != null
    }

    fun submit() {
        if (input.composition != null) edit(input.copy(composition = null))
        if (pending) request = Request(input.text, immediate = true)
    }

    fun move(delta: Int) {
        if (count <= 1 || pending) return
        readingManually = false
        resetAnchor()
        index = (index + delta + count) % count
        request = Request(input.text, index, immediate = true)
    }

    fun complete(total: Int, selected: Int) {
        count = total
        index = selected
        pending = false
    }
}

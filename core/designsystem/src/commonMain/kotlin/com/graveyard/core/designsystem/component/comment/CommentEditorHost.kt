package com.graveyard.core.designsystem.component.comment

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.graveyard.core.designsystem.navigation.auth.AuthContinuation
import com.graveyard.core.designsystem.navigation.auth.AuthResult

/** 由应用层绑定控制器和评论类型。提示宿主独立于可关闭的面板。 */
typealias CommentEditorHost<C, T> = @Composable (
    controller: C,
    interactive: Boolean,
    result: AuthResult?,
    takeResult: (AuthResult) -> AuthResult?,
    canInteract: () -> Boolean,
    login: (AuthContinuation, String) -> Unit,
) -> CommentEditorBinding<T>

class CommentEditorBinding<T>(
    val write: (authorName: String, excerpt: String) -> Unit,
    val reply: (comment: T, rootId: Long) -> Unit,
    val dismiss: () -> Unit,
    val content: @Composable (Modifier) -> Unit,
    val feedbackHost: @Composable () -> Unit,
    val isVisible: Boolean,
)

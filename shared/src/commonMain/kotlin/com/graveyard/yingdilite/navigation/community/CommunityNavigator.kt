package com.graveyard.yingdilite.navigation.community

import androidx.navigation3.runtime.NavKey
import com.graveyard.core.designsystem.navigation.Navigator
import com.graveyard.feature.community.navigation.CommunityPostRepliesRoute
import com.graveyard.feature.community.navigation.CommunityPostRoute
import com.graveyard.feature.community.navigation.CommunityRoute
import kotlin.uuid.Uuid

/** Replaces only the community list's post selection, keeping unrelated child flows intact. */
internal fun Navigator.selectCommunityPost(postId: Long, title: String, rawType: Int) {
    if (postId <= 0L || state.currentTopLevelKey != CommunityRoute) return
    val stack = state.currentSubStack
    if (stack.firstOrNull() != CommunityRoute ||
        stack.drop(1).any { it !is CommunityPostRoute && it !is CommunityPostRepliesRoute }
    ) return
    val top = stack.lastOrNull()
    val current = (top as? CommunityPostRepliesRoute)?.post ?: (top as? CommunityPostRoute)
    if (current?.postId == postId) {
        // 重选当前帖只关闭楼中楼，保留帖子 Entry 及它的两个列表位置。
        if (top is CommunityPostRepliesRoute) stack.removeAt(stack.lastIndex)
        return
    }
    while (stack.size > 1) stack.removeAt(stack.lastIndex)
    stack.add(CommunityPostRoute(postId, title, rawType))
}

/** 仅允许从栈顶帖子打开一次，避免快速连点叠加多个回复页。 */
internal fun Navigator.openCommunityPostReplies(post: CommunityPostRoute, commentId: Long) {
    if (commentId <= 0L || state.currentKey != post) return
    navigate(CommunityPostRepliesRoute(post, commentId, Uuid.random().toString()))
}

/** 调用者还需检查场景可交互性。宽屏右侧显示回复时，左侧父帖仍能打开图片和卡组。 */
internal fun Navigator.isCurrentOrParentPost(source: NavKey): Boolean {
    val top = state.currentKey
    return top == source || (top is CommunityPostRepliesRoute && top.post == source)
}

/** Opens a post from the current tab so back returns to whichever page launched it. */
internal fun Navigator.openCommunityPostFromCurrentStack(postId: Long, title: String, rawType: Int) {
    if (postId <= 0L) return
    state.currentSubStack.add(
        CommunityPostRoute(postId, title, rawType, instanceId = Uuid.random().toString()),
    )
}

internal fun Navigator.openCommunityPostFromCurrentStack(postId: String, title: String) {
    postId.toLongOrNull()?.takeIf { it > 0L }
        ?.let { openCommunityPostFromCurrentStack(it, title, rawType = 0) }
}

internal fun CommunityPostRoute.contentKey(): String =
    "community-post:${instanceId.ifBlank { postId.toString() }}"

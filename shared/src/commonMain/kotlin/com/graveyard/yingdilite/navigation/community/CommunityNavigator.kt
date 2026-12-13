package com.graveyard.yingdilite.navigation.community

import com.graveyard.core.designsystem.navigation.Navigator
import com.graveyard.feature.community.navigation.CommunityPostRoute
import com.graveyard.feature.community.navigation.CommunityRoute
import kotlin.uuid.Uuid

/** Replaces only the community list's post selection, keeping unrelated child flows intact. */
internal fun Navigator.selectCommunityPost(postId: Long, title: String, rawType: Int) {
    if (postId <= 0L || state.currentTopLevelKey != CommunityRoute) return
    val stack = state.currentSubStack
    if (stack.firstOrNull() != CommunityRoute || stack.drop(1).any { it !is CommunityPostRoute }) return
    val current = stack.lastOrNull() as? CommunityPostRoute
    if (current?.postId == postId) return
    while (stack.size > 1) stack.removeAt(stack.lastIndex)
    stack.add(CommunityPostRoute(postId, title, rawType))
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


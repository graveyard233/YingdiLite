package com.graveyard.core.model.user

data class UserRelationship(
    val isFollowed: Boolean = false,
    val isBlocked: Boolean = false,
)

enum class RelationshipAction { Follow, Unfollow, Block, Unblock }

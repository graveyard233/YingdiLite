package com.graveyard.core.model.post

import kotlinx.serialization.Serializable

/** 本人在新闻文章或社区帖子上的表态，对应接口的 action。 */
@Serializable
enum class PostVote(val action: Int) {
    None(0), Like(1), Hate(2);

    companion object {
        fun fromAction(action: Int?): PostVote = entries.firstOrNull { it.action == action } ?: None
    }
}

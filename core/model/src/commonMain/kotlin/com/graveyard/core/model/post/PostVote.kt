package com.graveyard.core.model.post

import kotlinx.serialization.Serializable

/** 点火或点踩成功发出后，两个按钮的冷却时长。新闻和社区共用。 */
const val PostVoteCooldownMillis = 5_000

/** 本人在新闻文章或社区帖子上的表态，对应接口的 action。 */
@Serializable
enum class PostVote(val action: Int) {
    None(0), Like(1), Hate(2);

    companion object {
        fun fromAction(action: Int?): PostVote = entries.firstOrNull { it.action == action } ?: None
    }
}

/** 从 [from] 改为当前表态后，点火数的变化量。 */
fun PostVote.likeDelta(from: PostVote): Int = countDelta(from, PostVote.Like)

/** 从 [from] 改为当前表态后，点踩数的变化量。 */
fun PostVote.hateDelta(from: PostVote): Int = countDelta(from, PostVote.Hate)

private fun PostVote.countDelta(from: PostVote, counted: PostVote): Int =
    (if (this == counted) 1 else 0) - (if (from == counted) 1 else 0)

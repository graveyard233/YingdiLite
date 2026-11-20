package com.graveyard.core.data.network.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** POST /web/user/read-record-list */
@Serializable
internal data class ReadRecordListResponse(
    val data: List<ReadRecordItemResponse>?,
)

@Serializable
internal data class ReadRecordItemResponse(
    val author: ReadRecordAuthorResponse,
    val post: ReadRecordPostResponse,
    @SerialName("created_at")
    val createdAt: Long,
)

@Serializable
internal data class ReadRecordAuthorResponse(
    @SerialName("user_id")
    val userId: Long,
    val nickname: String = "",
    val avatar: String = "",
    @SerialName("credits_score")
    val creditsScore: Long = 0L,
    @SerialName("in_use_medals")
    val inUseMedals: UserMedals = UserMedals(),
)

@Serializable
internal data class ReadRecordPostResponse(
    val id: Long,
    val type: Int,
    val title: String = "",
    @SerialName("simple_content")
    val simpleContent: String = "",
    val cover: String = "",
    val imgs: String = "",
    @SerialName("video_url")
    val videoUrl: String = "",
    val url: String = "",
    @SerialName("reply_num")
    val replyNum: Int = 0,
    @SerialName("like_num")
    val likeNum: Int = 0,
    @SerialName("show_time")
    val showTime: Long = 0L,
)

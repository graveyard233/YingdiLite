package com.graveyard.core.data.network.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * `POST /web/bbs/top-post-list` 的响应体：板块置顶帖。
 *
 * ```
 * { "posts": [ { "id": 5452063, "title": "...", "url": "wanxiu://...", "type": 13, "img": "..." } ] }
 * ```
 *
 * 样本里 `posts` 始终是数组，模型也接受对象中的 `"posts": null`。
 */
@Serializable
internal data class CommunityTopPostListResponse(
    val posts: List<CommunityTopPost>? = null,
)

/** 置顶帖条目，只有标题、封面和跳转信息，没有作者与互动数据。 */
@Serializable
internal data class CommunityTopPost(
    /** 帖子 ID。 */
    val id: Long = 0L,

    val title: String = "",

    /** App 内跳转地址，如 `wanxiu://innerlink?type=bbspost_richtext&id=5452063`。 */
    val url: String = "",

    /** 帖子类型，取值同 [CommunityPost.type]。 */
    val type: Int = 0,

    /** 封面图 URL。 */
    val img: String = "",
)

/**
 * `POST /web/bbs/post-list` 的响应体：板块帖子列表（页码分页）。
 *
 * ```
 * { "posts": [ { "author": {...}, "post": {...}, "hot_comment": null, "user": { "action": 0 } } ] }
 * ```
 *
 * 说明：
 * 响应没有总数或 `has_more`。超页时服务端返回顶层 `null`，请求层将其转为空列表。
 * 对象中的 `"posts": null` 由可空的 [posts] 接收。
 */
@Serializable
internal data class CommunityPostListResponse(
    val posts: List<CommunityPostListItem>? = null,
)

/** 帖子列表中的一项，包含作者、帖子、当前用户状态和可选的热门评论。 */
@Serializable
internal data class CommunityPostListItem(
    val author: CommunityPostAuthor = CommunityPostAuthor(),
    val post: CommunityPost = CommunityPost(),
    val user: CommunityPostUserState = CommunityPostUserState(),
    @SerialName("hot_comment")
    val hotComment: CommunityPostHotComment? = null,
)

/** 热门排序中的单条热门评论摘要。 */
@Serializable
internal data class CommunityPostHotComment(
    val username: String = "",
    val content: String = "",
    val imgs: String = "",
    @SerialName("author_delete")
    val authorDelete: Boolean = false,
    @SerialName("is_visible")
    val isVisible: Int = 0,
)

/**
 * 帖子作者信息。
 *
 * 字段与 [NewsListAuthor]、[CommentUser] 相同，这里独立建模，避免社区接口字段变动影响其他列表的解析。
 */
@Serializable
internal data class CommunityPostAuthor(
    val id: Long = 0L,
    val username: String = "",
    val head: String = "",
    val credits: Long = 0L,

    /** 勋章、头像框、昵称颜色的 JSON 字符串，可二次解析为 [UserBadgeInfo]。 */
    @SerialName("badge_json")
    val badgeJson: String = "",
)

/**
 * 帖子本体。
 *
 * `tag_json`、`deck_info_json`、`vote_option_json` 在接口中是 JSON 字符串，`imgs` 是分隔符字符串，
 * 这里统一保留为 `String`，交由业务层按需二次解析；空串表示无值。
 */
@Serializable
internal data class CommunityPost(
    val id: Long = 0L,
    val title: String = "",

    /**
     * 帖子类型。样本中出现过：
     * - `11` 普通帖，`url` 为 `bbspost_link`，图片在 [imgs]；
     * - `13` 富文本帖，`url` 为 `bbspost_richtext`，带 [cover]，[imgs] 为空；
     * - `17` 带卡组的帖子，`url` 为 `bbspost_link`，[deckInfoJson] 有值。
     */
    val type: Int = 0,

    /** 正文摘要，过长时由服务端截断并以 `...` 结尾。 */
    val content: String = "",

    /** 图片 URL 列表，多张之间用反引号 `` ` `` 分隔。 */
    val imgs: String = "",

    /** 封面图 URL，样本中只有富文本帖有值。 */
    val cover: String = "",

    @SerialName("video_url")
    val videoUrl: String = "",

    /** 标签列表的 JSON 字符串，元素形状为 `{"id": 17, "tag": "炉石传说"}`，可解析为 [NewsArticleTag]。 */
    @SerialName("tag_json")
    val tagJson: String = "",

    @SerialName("reply_num")
    val replyNum: Int = 0,

    @SerialName("like_num")
    val likeNum: Int = 0,

    /** 投票选项的 JSON 字符串，样本中全为空串。 */
    @SerialName("vote_option_json")
    val voteOptionJson: String = "",

    /** 卡组信息的 JSON 字符串，其中 `clazzCount`、`rarityInfo`、`statistic` 还是嵌套的 JSON 字符串。 */
    @SerialName("deck_info_json")
    val deckInfoJson: String = "",

    /** App 内跳转地址，如 `wanxiu://innerlink?type=bbspost_link&id=5835893`。 */
    val url: String = "",

    /** 样本中全为 `0`，含义未确认。 */
    @SerialName("rs_feed_created")
    val rsFeedCreated: Long = 0L,

    /** 样本中全为 `0`，含义未确认。 */
    @SerialName("remuneration_created")
    val remunerationCreated: Long = 0L,

    /** 展示时间，Unix 秒级时间戳。 */
    @SerialName("show_time")
    val showTime: Long = 0L,

    /** IP 属地文案，如 `"浙江"`。 */
    @SerialName("iphome")
    val ipHome: String = "",
)

/** 当前用户对帖子的操作状态，对应列表项中的 `user` 对象。 */
@Serializable
internal data class CommunityPostUserState(
    /** 样本（未登录）中全为 `0`，其他取值的含义未确认。 */
    val action: Int = 0,
)

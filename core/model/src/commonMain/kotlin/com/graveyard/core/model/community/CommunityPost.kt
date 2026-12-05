package com.graveyard.core.model.community

import com.graveyard.core.model.news.NewsAuthor

/** 社区板块帖子列表中的一条帖子，由 `/web/bbs/post-list` 的列表项映射而来。 */
data class CommunityPost(
    val id: Long,
    val author: NewsAuthor,
    val title: String,
    /** 正文摘要，服务端截断后以 `...` 结尾。 */
    val summary: String,
    val kind: CommunityPostKind,
    /** 原始 `type` 值，便于处理 [CommunityPostKind.Other]。 */
    val rawType: Int,
    /** 从反引号分隔的 `imgs` 拆出的图片地址，去掉空项。 */
    val imageUrls: List<String>,
    /** 富文本帖的封面；普通帖通常为空。 */
    val cover: String,
    val videoUrl: String,
    /** 从 `tag_json` 解析出的标签名，去重后保持接口顺序；解析失败时为空列表。 */
    val tags: List<String>,
    val replyNum: Int,
    val likeNum: Int,
    /** `deck_info_json` 解析出的卡组摘要；无卡组或解析失败时为 null。 */
    val deck: CommunityDeckSummary?,
    /** `vote_option_json` 解析出的 PK 投票双选项；仅 `type = 15` 且解析成功时非空。 */
    val voteOptions: List<CommunityVoteOption> = emptyList(),
    /** App 内跳转地址，如 `wanxiu://innerlink?type=bbspost_link&id=5835893`。 */
    val url: String,
    /** 展示时间，Unix 秒。 */
    val showTime: Long,
    val ipHome: String,
    /** 当前登录用户对这条帖子的表态；未登录时为 [CommunityPostVote.None]。 */
    val vote: CommunityPostVote,
)

/**
 * 帖子类型，按接口 `type` 和 `url` 中的 `bbspost_*` 区分。
 *
 * 详情页的打开方式由此决定：[Link] 和 [Deck] 走普通帖详情，[RichText] 走富文本详情。
 */
enum class CommunityPostKind {
    /** `type = 11`，普通帖，图片在 `imgs`。 */
    Link,

    /** `type = 13`，富文本帖，带 `cover`。 */
    RichText,

    /** `type = 17`，带卡组的帖子，`deck_info_json` 有值。 */
    Deck,

    /** 未识别的 `type`。 */
    Other,
}

/** 当前用户对帖子的表态，来自列表项 `user.action`，取值约定与文章一致：0 无、1 赞、2 踩。 */
enum class CommunityPostVote { None, Like, Hate }

/** 帖子列表排序方式。 */
enum class CommunityPostOrder(val apiValue: String) {
    Hot("hot"),
    Created("created"),
}

/** 话题 PK / 投票帖（`type = 15`）中的单个阵营选项。 */
data class CommunityVoteOption(
    val id: Long,
    val faction: Int,
    val content: String,
    val voteCount: Int,
)

/** 卡组稀有度张数统计，由 `deck_info_json.rarityInfo` 二次解析而来。 */
data class CommunityDeckRarityCounts(
    val legendary: Int = 0,
    val epic: Int = 0,
    val rare: Int = 0,
    val common: Int = 0,
) {
    val hasAny: Boolean
        get() = legendary > 0 || epic > 0 || rare > 0 || common > 0
}

/** 从帖子 `deck_info_json` 解析出的卡组摘要，供列表卡片展示和跳转卡组详情。 */
data class CommunityDeckSummary(
    val id: Long,
    val name: String,
    val player: String,
    /** 职业英文标识，如 `warrior`、`hunter`。 */
    val faction: String,
    /** 模式文案，如 `标准`、`狂野`。 */
    val format: String,
    /** 游戏类型标识，样本中为 `hearthstone`。 */
    val deckType: String,
    /** 尘造价；缺失或非法时为 null。 */
    val price: Int?,
    /** 金币造价；缺失或非法时为 null。 */
    val goldPrice: Int?,
    /** 传说/史诗/稀有/普通张数分布；缺失或解析失败时全为 0。 */
    val rarityCounts: CommunityDeckRarityCounts = CommunityDeckRarityCounts(),
    /** 卡组整图。 */
    val deckImg: String,
    /** 代表卡缩略图。 */
    val img: String,
    /** 代表卡名称。 */
    val imgCard: String,
    /** 炉石卡组代码，可直接复制导入。 */
    val code: String,
    val remark: String,
)

/** 板块置顶帖，由 `/web/bbs/top-post-list` 映射而来。 */
data class CommunityTopPost(
    val id: Long,
    val title: String,
    val kind: CommunityPostKind,
    val rawType: Int,
    val url: String,
    val cover: String,
)

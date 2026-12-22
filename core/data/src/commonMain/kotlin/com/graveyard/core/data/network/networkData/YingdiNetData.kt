package com.graveyard.core.data.network.networkData

import com.fleeksoft.ksoup.Ksoup
import com.graveyard.core.data.local.preferences.UserSettings
import com.graveyard.core.data.network.YingdiApiExecutor
import com.graveyard.core.data.network.YingdiData
import com.graveyard.core.data.network.model.ArticleContentResponse
import com.graveyard.core.data.network.model.CommentGroup
import com.graveyard.core.data.network.model.CommentListResponse
import com.graveyard.core.data.network.model.CommentReply
import com.graveyard.core.data.network.model.CommunityPostListResponse
import com.graveyard.core.data.network.model.CommunityTopPostListResponse
import com.graveyard.core.data.network.model.HearthstoneCardResponse
import com.graveyard.core.data.network.model.HearthstoneDeckResponse
import com.graveyard.core.data.network.model.NewsListResponse
import com.graveyard.core.data.network.model.TagDetail
import com.graveyard.core.data.network.model.TopContentResponse
import com.graveyard.core.data.network.sign.YingdiSignedForm
import com.graveyard.core.data.repository.ArticleViewerState
import com.graveyard.core.data.result.DataError
import com.graveyard.core.data.result.DataException
import com.graveyard.core.model.community.CommunityPostDetail
import com.graveyard.core.model.post.PostViewer
import io.ktor.client.HttpClient
import io.ktor.client.request.accept
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/**
 * 营地数据源：PC Web 接口使用签名 form 表单并返回 JSON，移动站文章通过 GET 返回 HTML。
 *
 * 签名表单的请求头、时间戳、签名和不带 charset 的 Content-Type 由 `YingdiSignPlugin` 补齐，
 * HTML 请求单独设置 Accept，这里负责业务参数和响应解析。
 */
internal class YingdiNetData(
    private val client: HttpClient,
    private val json: Json,
    private val requests: YingdiApiExecutor,
    private val settings: UserSettings,
) : YingdiData {

    private val mobileBaseUrl: String = "https://mob.iyingdi.com"
    private val legacyBaseUrl: String = "https://api2.iyingdi.com"

    private val legacyJsonContentType: ContentType = ContentType.parse("text/json")

    /** Card queries have no login/signature and use a separate success/card envelope. */
    override suspend fun getHearthstoneCard(cardId: Long): HearthstoneCardResponse {
        if (cardId <= 0L) throw DataException(DataError.Parsing)
        val response = client.get("$legacyBaseUrl/hearthstone/card/$cardId") {
            // This legacy endpoint returns text/json and rejects an application/json-only Accept with 406.
            accept(legacyJsonContentType)
        }
        if (!response.status.isSuccess()) {
            throw DataException(DataError.Http(statusCode = response.status.value))
        }
        // The legacy endpoint can return text/json, so decode explicitly instead of using body<T>().
        val body = response.bodyAsText()
        currentCoroutineContext().ensureActive()
        val result = json.decodeFromString<HearthstoneCardResponse>(body)
        if (!result.success) {
            throw DataException(DataError.Business(retCode = null, retMsg = result.msg))
        }
        if (result.card == null || result.card.id != cardId) throw DataException(DataError.Parsing)
        return result
    }

    /** @param tagId 标签 id，例如首页运营位用 `99`。 */
    override suspend fun getBannerList(tagId: Int): TopContentResponse {
        return requests.post(
            "/web/feed/top-content",
            YingdiSignedForm.of("tag_id" to tagId.toString()),
            expectedArrayField = "top_content",
        )
    }

    override suspend fun getNewsList(
        page: Int,
        size: Int,
        tagId: Int,
        version: Long,
    ): NewsListResponse {
        return requests.post(
            "/web/feed/tag-content-list",
            YingdiSignedForm.of(
                "tag_id" to tagId.toString(),
                "size" to size.toString(),
                "page" to page.toString(),
                "version" to version.toString(),
            ),
            expectedArrayField = "list",
        )
    }

    override suspend fun getTagList(): List<TagDetail> {
        return requests.post("/web/tag/main-tag-bar", YingdiSignedForm.of())
    }

    /**
     * 移动站文章页是 Nuxt SSR：服务端从 Cookie 读取身份，再用 `yd_token` 作为 `Login-Token`
     * 拉详情，所以登录态下要带上和浏览器一致的三项身份 Cookie，才能拿到当前用户的互动状态。
     *
     * token 过期时 SSR 会静默降级为游客页（不返回 200002），这里不刷新也不重试：
     * 只有 SSR 识别出的 `state.user.user_id` 与本地会话一致时才返回 [ArticleContentResponse.viewer]。
     */
    override suspend fun getArticleContentHtml(postId: Long): ArticleContentResponse {
        val url = "$mobileBaseUrl/post/$postId"
        val session = settings.session.first()
        val response = client.get(url) {
            accept(ContentType.Text.Html)
            if (session != null) {
                // 不带 If-None-Match，避免 304 空 body；埋点 Cookie 与浏览器 Sec-* 头都不需要。
                header(
                    HttpHeaders.Cookie,
                    "yd_token=${session.loginToken}; " +
                        "yd_refresh_token=${session.refreshToken}; " +
                        "userid=${session.userId}",
                )
            }
        }
        if (!response.status.isSuccess()) {
            throw DataException(DataError.Http(statusCode = response.status.value))
        }

        val body = response.bodyAsText()
        currentCoroutineContext().ensureActive()
        return withContext(Dispatchers.Default) {
            currentCoroutineContext().ensureActive()
            val document = Ksoup.parse(html = body, baseUri = url)
            val contentHtml = document.selectFirst(".rich-content")?.html()
                ?: throw DataException(DataError.Parsing)
            val page = parseArticlePage(document, json)
            currentCoroutineContext().ensureActive()
            ArticleContentResponse(
                html = contentHtml,
                newsAuthor = page.author,
                replyNum = page.replyNum,
                likeNum = page.likeNum,
                hateNum = page.hateNum,
                viewer = session?.userId?.takeIf { it == page.ssrUserId }?.let { userId ->
                    val nuxt = page.viewer ?: return@let null
                    ArticleViewerState(
                        viewer = PostViewer(userId, nuxt.interaction),
                        rawAction = nuxt.rawAction,
                        followAuthor = nuxt.followAuthor,
                        isManager = nuxt.isManager,
                        voteFaction = nuxt.voteFaction,
                    )
                },
            )
        }
    }

    /**
     * 评论列表（游标分页）：`POST /web/post/comment-list`。
     *
     * - [lastCommentId] 首页传 `0`；后续游标必须来自上次响应原始 `normal_comments` 末项的
     *   `main_comment.comment.id`，在映射、去重和展示处理之前读取，不能使用热评或回复 id。
     * - 切换 [order] 或 [voteFaction] 时，调用方必须把游标重置为 `0` 并清空已有数据。
     * - 首页返回完整 `hot_comments`；后续页的 `hot_comments` 是占位字段，调用方应忽略。
     * - `hot_num` 和 `normal_num` 是对应评论列表的总量；普通评论累计数量达到 `normal_num` 或返回空列表时结束分页。
     *
     * @param order 排序方式，只接受 `hot`（热门优先）或 `created`（按时间）。
     * @param voteFaction 表态/阵营过滤，`0` 表示不按阵营过滤。
     */
    override suspend fun getCommentList(
        postId: Long,
        lastCommentId: Long,
        order: String,
        size: Int,
        voteFaction: Int,
    ): CommentListResponse {
        return requests.post(
            "/web/post/comment-list",
            YingdiSignedForm.of(
                "post_id" to postId.toString(),
                "last_comment_id" to lastCommentId.toString(),
                "order" to order,
                "size" to size.toString(),
                "vote_faction" to voteFaction.toString(),
            ),
            expectedArrayField = "normal_comments",
            allowNullArray = true,
        )
    }

    /**
     * 获取更多评论
     *
     * @param order `desc` 为时间倒序，`asc` 为时间正序。
     * */
    override suspend fun getCommentMore(
        commentId: Long,
        lastReplyId: Long,
        order: String,
        size: Int
    ): CommentGroup {
        return requests.post(
            "/web/post/comment-more",
            YingdiSignedForm.of(
                "comment_id" to commentId.toString(),
                "last_reply_id" to lastReplyId.toString(),
                "order" to order,
                "size" to size.toString(),
            ),
        )
    }

    override suspend fun createComment(
        postId: Long,
        parentId: Long,
        content: String,
        imageUrls: List<String>,
        expectedUserId: Long?,
    ): CommentReply = requests.post(
        "/web/post/create-comment",
        YingdiSignedForm.of(
            "post_id" to postId.toString(),
            "parent_id" to parentId.toString(),
            "anonymous" to "0",
            "content" to content,
            "imgs" to imageUrls.joinToString("`"),
        ),
        expectedUserId = expectedUserId,
    )

    override suspend fun deleteComment(commentId: Long, expectedUserId: Long?) {
        requests.postNoContent(
            "/web/post/delete-comment",
            YingdiSignedForm.of("comment_id" to commentId.toString()),
            expectedUserId = expectedUserId,
        )
    }

    /**
     * 收藏 / 取消收藏：`POST /web/post/collect`，表单只有 `post_ids`。
     *
     * 服务端按当前状态取反，所以没有单独的收藏/取消收藏接口，也不需要额外参数；
     * 接口无响应体，成功与否只看 HTTP 状态（业务错误信封仍会正常抛出）。
     */
    override suspend fun togglePostCollection(postId: Long, expectedUserId: Long?) {
        requests.postNoContent(
            "/web/post/collect",
            YingdiSignedForm.of("post_ids" to postId.toString()),
            expectedUserId = expectedUserId,
        )
    }

    /**
     * 点赞 / 点踩：`POST /web/post/like`，表单为 `post_id` 与 `action`。
     *
     * `action` 为 `0` 无、`1` 赞、`2` 踩，三种行为共用这个接口；
     * 接口无响应体，成功与否只看 HTTP 状态（业务错误信封仍会正常抛出）。
     */
    override suspend fun setPostVote(postId: Long, action: Int, expectedUserId: Long?) {
        requests.postNoContent(
            "/web/post/like",
            YingdiSignedForm.of(
                "post_id" to postId.toString(),
                "action" to action.toString(),
            ),
            expectedUserId = expectedUserId,
        )
    }

    /**
     * 评论点赞 / 点踩及取消：签名表单提交业务参数，复用无响应体校验与 token 刷新逻辑。
     *
     * @param action `1` 点赞、`-1` 取消点赞、`2` 点踩、`-2` 取消点踩，按原值传递。
     */
    override suspend fun setCommentLike(
        postId: Long,
        commentId: Long,
        action: Int,
        expectedUserId: Long?,
    ) {
        requests.postNoContent(
            "/web/post/like-comment",
            YingdiSignedForm.of(
                "action" to action.toString(),
                "comment_id" to commentId.toString(),
                "post_id" to postId.toString(),
            ),
            expectedUserId = expectedUserId,
        )
    }

    override suspend fun getHearthstoneDeck(deckId: Long): HearthstoneDeckResponse {
        if (deckId <= 0L) throw DataException(DataError.Parsing)
        val token = settings.session.first()?.loginToken
        val response = client.get("$legacyBaseUrl/hearthstone/deck/$deckId") {
            accept(legacyJsonContentType)
            parameter("id", deckId)
            parameter("format", "json")
            if (token != null) parameter("token", token)
        }
        if (!response.status.isSuccess()) {
            throw DataException(DataError.Http(statusCode = response.status.value))
        }

        val body = response.bodyAsText()
        val result = withContext(Dispatchers.Default) {
            json.decodeFromString<HearthstoneDeckResponse>(body)
        }
        if (!result.success) {
            throw DataException(DataError.Business(retCode = null, retMsg = result.msg))
        }
        if (result.deck?.id != deckId || result.cards == null) {
            throw DataException(DataError.Parsing)
        }
        return result
    }

    /** @param tagId 板块标签 id，例如炉石传说是 `17`。 */
    override suspend fun getCommunityTopPostList(tagId: Int): CommunityTopPostListResponse {
        return requests.post(
            "/web/bbs/top-post-list",
            YingdiSignedForm.of("tag_id" to tagId.toString()),
            expectedArrayField = "posts",
            allowNullArray = true,
        )
    }

    /**
     * 板块帖子列表（页码分页）：`POST /web/bbs/post-list`。
     *
     * @param order 排序方式，只接受 `hot`（按热度）或 `created`（按发布时间）。
     */
    override suspend fun getCommunityPostList(
        page: Int,
        size: Int,
        tagId: Int,
        order: String,
    ): CommunityPostListResponse {
        return requests.post(
            "/web/bbs/post-list",
            YingdiSignedForm.of(
                "order" to order,
                "page" to page.toString(),
                "size" to size.toString(),
                "tag_id" to tagId.toString(),
            ),
            expectedArrayField = "posts",
            allowNullArray = true,
            nullBodyFallback = CommunityPostListResponse(posts = emptyList()),
        )
    }

    override suspend fun getCommunityPostDetail(postId: Long): CommunityPostDetail {
        val url = "$mobileBaseUrl/post/$postId"
        val session = settings.session.first()
        val response = client.get(url) {
            accept(ContentType.Text.Html)
            if (session != null) {
                header(
                    HttpHeaders.Cookie,
                    "yd_token=${session.loginToken}; " +
                        "yd_refresh_token=${session.refreshToken}; " +
                        "userid=${session.userId}",
                )
            }
        }
        if (!response.status.isSuccess()) throw DataException(DataError.Http(statusCode = response.status.value))
        val body = response.bodyAsText()
        return withContext(Dispatchers.Default) {
            // 投票帖用 NUL 分段，HTML 分词后这些边界会丢失。脚本中的转义序列仍由 NuxtPageReader 处理。
            val document = Ksoup.parse(html = body.replace('\u0000', '\n'), baseUri = url)
            parseCommunityPostPage(document, postId, json, expectedUserId = session?.userId)
        }
    }
}

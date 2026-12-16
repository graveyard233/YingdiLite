package com.graveyard.core.designsystem.webview.article

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.graveyard.core.designsystem.webview.RichContentController
import com.graveyard.core.designsystem.webview.RichContentEvent
import com.graveyard.core.designsystem.webview.RichContentReadingState
import com.graveyard.core.designsystem.webview.RichContentView
import com.graveyard.core.designsystem.webview.platform.WebNavigationDecision
import com.graveyard.core.designsystem.webview.platform.WebViewInteraction
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** 新闻与社区长文共用模板、阅读位置和卡片消息解析。具体跳转由当前导航条目决定。 */
@Composable
fun ArticleRichContent(
    contentKey: String,
    html: String,
    baseUrl: String,
    author: ArticleAuthor,
    readingState: RichContentReadingState,
    contentVisible: Boolean,
    onImageClick: (List<String>, Int) -> Unit,
    onCopyCode: (String) -> Unit,
    onDeckLinkClick: (String?, String?, String?) -> Unit,
    onCardOpen: (String, String) -> Unit,
    onCommunityPostOpen: (String, String) -> Unit,
    onScanningCardOpen: (ArticleScanningCardOpen) -> Unit,
    onContentRendered: () -> Unit = {},
    contentController: RichContentController? = null,
    bottomContentPadding: Dp = 0.dp,
    onScrollPositionChanged: (Double) -> Unit = {},
) {
    RichContentView(
        template = ArticleDetailTemplate,
        contentKey = contentKey,
        html = html,
        baseUrl = baseUrl,
        readingState = readingState,
        controller = contentController,
        isVisible = contentVisible,
        templateData = buildJsonObject {
            put("typography", ArticleDetailTemplate.typography())
            if (bottomContentPadding > 0.dp) put("bottomContentPadding", bottomContentPadding.value)
            put("author", buildJsonObject {
                put("id", author.id)
                put("username", author.username)
                put("head", author.head)
                put("credits", author.credits)
                put("level", author.level)
                put("badgeJson", author.badgeJson)
            })
        },
        modifier = Modifier.fillMaxSize(),
        interaction = WebViewInteraction.NestedScroll,
        onNavigation = { request ->
            if (request.url.startsWith("https://", true) || request.url.startsWith("http://", true)) {
                WebNavigationDecision.OpenExternal
            } else WebNavigationDecision.Block
        },
        onEvent = { event ->
            when (event) {
                is RichContentEvent.Rendered -> onContentRendered()
                is RichContentEvent.ScrollPositionChanged -> onScrollPositionChanged(event.scrollY)
                is RichContentEvent.ImageClick -> onImageClick(event.urls, event.index)
                is RichContentEvent.TemplateMessage -> {
                    when (event.name) {
                        ARTICLE_DECK_MESSAGE -> event.asArticleDeckMessage()?.let { message ->
                            when (message) {
                                is ArticleDeckMessage.Copy -> onCopyCode(message.code)
                                is ArticleDeckMessage.Link -> onDeckLinkClick(message.type, message.game, message.id)
                            }
                        }
                        ARTICLE_CARD_MESSAGE -> event.asArticleCardOpen()?.let { message ->
                            when (message.type) {
                                ARTICLE_CARD_TYPE_ARTICLE -> onCardOpen(message.id, message.title)
                                ARTICLE_CARD_TYPE_POST -> {
                                    onCommunityPostOpen(message.id, message.title)
                                }
                                else -> Unit
                            }
                        }
                        ARTICLE_SCANNING_CARD_MESSAGE -> event.asArticleScanningCardOpen()?.let { message ->
                            if (contentVisible) onScanningCardOpen(message)
                        }
                        ARTICLE_USER_CARD_MESSAGE -> event.asArticleUserCardOpen()?.let { message ->
                            // TODO: open the user profile using message.id and message.username.
                            Unit
                        }
                        else -> Unit
                    }
                }
                else -> Unit
            }
        }
    )
}

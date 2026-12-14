package com.graveyard.feature.news.ui.articleDetail

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.graveyard.core.designsystem.webview.RichContentController
import com.graveyard.core.designsystem.webview.RichContentEvent
import com.graveyard.core.designsystem.webview.RichContentReadingState
import com.graveyard.core.designsystem.webview.RichContentView
import com.graveyard.core.designsystem.webview.platform.WebNavigationDecision
import com.graveyard.core.designsystem.webview.platform.WebViewInteraction
import com.graveyard.core.model.news.NewsAuthor
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** 新闻与社区长文共用模板、阅读位置和卡片消息解析。具体跳转由当前导航条目决定。 */
@Composable
fun NewsRichContent(
    contentKey: String,
    html: String,
    baseUrl: String,
    newsAuthor: NewsAuthor,
    readingState: RichContentReadingState,
    contentVisible: Boolean,
    onImageClick: (List<String>, Int) -> Unit,
    onCopyCode: (String) -> Unit,
    onDeckLinkClick: (String?, String?, String?) -> Unit,
    onCardOpen: (String, String) -> Unit,
    onCommunityPostOpen: (String, String) -> Unit,
    onScanningCardOpen: (NewsScanningCardOpen) -> Unit,
    onContentRendered: () -> Unit = {},
    contentController: RichContentController? = null,
) {
    RichContentView(
        template = NewsDetailTemplate,
        contentKey = contentKey,
        html = html,
        baseUrl = baseUrl,
        readingState = readingState,
        controller = contentController,
        isVisible = contentVisible,
        templateData = buildJsonObject {
            put("typography", NewsDetailTemplate.typography())
            put("author", buildJsonObject {
                put("id", newsAuthor.id)
                put("username", newsAuthor.username)
                put("head", newsAuthor.head)
                put("credits", newsAuthor.credits)
                put("level", newsAuthor.level)
                put("badgeJson", newsAuthor.badgeJson)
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
                is RichContentEvent.ImageClick -> onImageClick(event.urls, event.index)
                is RichContentEvent.TemplateMessage -> {
                    when (event.name) {
                        NEWS_DECK_MESSAGE -> event.asNewsDeckMessage()?.let { message ->
                            when (message) {
                                is NewsDeckMessage.Copy -> onCopyCode(message.code)
                                is NewsDeckMessage.Link -> onDeckLinkClick(message.type, message.game, message.id)
                            }
                        }
                        NEWS_CARD_MESSAGE -> event.asNewsCardOpen()?.let { message ->
                            when (message.type) {
                                NEWS_CARD_TYPE_ARTICLE -> onCardOpen(message.id, message.title)
                                NEWS_CARD_TYPE_POST -> {
                                    onCommunityPostOpen(message.id, message.title)
                                }
                                else -> Unit
                            }
                        }
                        NEWS_SCANNING_CARD_MESSAGE -> event.asNewsScanningCardOpen()?.let { message ->
                            if (contentVisible) onScanningCardOpen(message)
                        }
                        NEWS_USER_CARD_MESSAGE -> event.asNewsUserCardOpen()?.let { message ->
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

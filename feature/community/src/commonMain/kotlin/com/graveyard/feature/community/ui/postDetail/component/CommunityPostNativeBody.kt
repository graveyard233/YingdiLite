package com.graveyard.feature.community.ui.postDetail.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.dp
import com.graveyard.core.model.card.Game
import com.graveyard.core.model.community.CommunityPostDetail
import com.graveyard.feature.community.ui.component.*
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.community.generated.resources.*
import kotlin.time.Clock

internal enum class NativePostSection(val key: String) {
    Video("post-video"),
    Meta("post-meta"),
    Text("post-text"),
    Images("post-images"),
    Vote("post-vote"),
    Deck("post-deck"),
    Empty("post-empty"),
}

/** 内容顺序与评论标题索引共用这份定义，新增条目时无需再维护一套计数条件。 */
internal fun CommunityPostDetail.nativePostSections(): List<NativePostSection> = buildList {
    if (rawType == 14 && videoUrl.isNotEmpty()) add(NativePostSection.Video)
    add(NativePostSection.Meta)
    if (text.isNotEmpty()) add(NativePostSection.Text)
    if (imageUrls.isNotEmpty()) add(NativePostSection.Images)
    if (rawType == 15 && voteOptions.size == 2) add(NativePostSection.Vote)
    if (deck != null) add(NativePostSection.Deck)
    if (text.isEmpty() && imageUrls.isEmpty() && deck == null && voteOptions.isEmpty() && videoUrl.isEmpty()) {
        add(NativePostSection.Empty)
    }
}

internal fun LazyListScope.communityPostNativeItems(
    sections: List<NativePostSection>,
    search: PostBodySearch,
    text: String,
    exportExpanded: Boolean,
    onToggleExport: (() -> Unit)?,
    post: CommunityPostDetail,
    meta: String,
    tags: String,
    openUrl: (String) -> Unit,
    onImageClick: (List<String>, Int) -> Unit,
    onDeckClick: (Game, Long) -> Unit,
    copyCode: (String) -> Unit,
) {
    items(sections, key = { it.key }, contentType = { it }) { section ->
        val padded = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        when (section) {
            NativePostSection.Video -> {
                val play = stringResource(Res.string.community_play)
                Box(padded.clickable(onClickLabel = play) { openUrl(post.videoUrl) }) {
                    CommunityVideoCover(post.cover, wideLayout = false)
                }
            }
            NativePostSection.Meta -> Column(padded, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CommunityAuthorHeader(post.author, post.created, Clock.System.now().epochSeconds)
                Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (tags.isNotEmpty()) Text(tags, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
            NativePostSection.Text -> Box(padded) { PostText(text, search, exportExpanded, onToggleExport) }
            NativePostSection.Images -> Box(padded) { CommunityPostImageGrid(post.imageUrls, onImageClick) }
            NativePostSection.Vote -> Column(padded) {
                val (first, second) = post.voteOptions
                if (first.voteCount == 0 && second.voteCount == 0) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(first.content + "  " + stringResource(Res.string.community_pk_vs) + "  " + second.content)
                        Text(stringResource(Res.string.community_no_votes), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else CommunityPkVoteBox(first, second, maxOptionLines = Int.MAX_VALUE)
            }
            NativePostSection.Deck -> post.deck?.let { deck ->
                Box(padded) {
                    CommunityDeckPanel(deck, largeText = true, onDeckClick = onDeckClick, onCopyCode = copyCode)
                }
            }
            NativePostSection.Empty -> Text(
                stringResource(Res.string.community_use_original),
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
    }
}

/** 仅折叠有标准导出头、足够多卡牌行和独立代码行的尾段，避免误吞攻略文字。 */
internal fun deckExportStart(text: String): Int? {
    val start = Regex("(?m)^### .+").find(text)?.range?.first ?: return null
    val lines = text.substring(start).lines()
    val code = Regex("[A-Za-z0-9+/]{40,}={0,2}")
    if (lines.count { it.startsWith("# 1x ") || it.startsWith("# 2x ") } < 6) return null
    if (lines.count(code::matches) != 1) return null
    return start.takeIf { lines.all { it.isBlank() || it.startsWith('#') || code.matches(it) } }
}

@Composable
private fun PostText(text: String, search: PostBodySearch, expanded: Boolean, onToggleExport: (() -> Unit)?) {
    Column {
        if (text.isNotEmpty()) SelectionContainer {
            val primary = MaterialTheme.colorScheme.primary
            val matches = search.ranges
            val current = search.state.index
            val annotated = remember(text, matches, current, primary) {
                buildAnnotatedString {
                    append(text)
                    matches.forEachIndexed { index, range ->
                        if (range.last < text.length) {
                            val background = primary.copy(alpha = if (index == current) .32f else .14f)
                            addStyle(SpanStyle(background = background), range.first, range.last + 1)
                        }
                    }
                }
            }
            Text(
                text = annotated,
                style = MaterialTheme.typography.bodyLarge,
                onTextLayout = { search.layout = it },
                modifier = Modifier.drawWithContent {
                    drawContent()
                    val range = matches.getOrNull(current)
                    val layout = search.layout
                    if (range != null && layout != null && range.last < layout.layoutInput.text.length) {
                        drawPath(layout.getPathForRange(range.first, range.last + 1), primary, style = Stroke(1.dp.toPx()))
                    }
                },
            )
        }
        if (onToggleExport != null) TextButton(onClick = onToggleExport) {
            Text(stringResource(if (expanded) Res.string.community_hide_export else Res.string.community_show_export))
        }
    }
}

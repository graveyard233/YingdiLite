package com.graveyard.feature.community.ui.postDetail.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.graveyard.core.model.card.Game
import com.graveyard.core.model.community.CommunityPostDetail
import com.graveyard.feature.community.ui.component.*
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.community.generated.resources.*
import kotlin.time.Clock

@Composable
internal fun CommunityPostNativeBody(
    post: CommunityPostDetail,
    meta: String,
    tags: String,
    list: LazyListState,
    openUrl: (String) -> Unit,
    onImageClick: (List<String>, Int) -> Unit,
    onDeckClick: (Game, Long) -> Unit,
    copyCode: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = list,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (post.rawType == 14 && post.videoUrl.isNotEmpty()) item {
            val play = stringResource(Res.string.community_play)
            Box(Modifier.clickable(onClickLabel = play) { openUrl(post.videoUrl) }) {
                CommunityVideoCover(post.cover, wideLayout = false)
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SelectionContainer {
                    if (post.rawType == 16) CommunityQaTitle(post.title, Int.MAX_VALUE)
                    else if (post.title.isNotBlank()) Text(post.title, style = MaterialTheme.typography.headlineSmall)
                }
                CommunityAuthorHeader(post.author, post.created, Clock.System.now().epochSeconds)
                Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (tags.isNotEmpty()) Text(tags, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
        }
        if (post.text.isNotEmpty()) item { PostText(post) }
        if (post.imageUrls.isNotEmpty()) item { CommunityPostImageGrid(post.imageUrls, onImageClick) }
        if (post.rawType == 15 && post.voteOptions.size == 2) item {
            val (first, second) = post.voteOptions
            if (first.voteCount == 0 && second.voteCount == 0) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(first.content + "  " + stringResource(Res.string.community_pk_vs) + "  " + second.content)
                    Text(stringResource(Res.string.community_no_votes), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else CommunityPkVoteBox(first, second, maxOptionLines = Int.MAX_VALUE)
        }
        post.deck?.let { deck ->
            item { CommunityDeckPanel(deck, largeText = true, onDeckClick = onDeckClick, onCopyCode = copyCode) }
        }
        if (post.text.isEmpty() && post.imageUrls.isEmpty() && post.deck == null &&
            post.voteOptions.isEmpty() && post.videoUrl.isEmpty()
        ) item { Text(stringResource(Res.string.community_use_original)) }
    }
}

/** 仅折叠有标准导出头、足够多卡牌行和独立代码行的尾段，避免误吞攻略文字。 */
private fun deckExportStart(text: String): Int? {
    val start = Regex("(?m)^### .+").find(text)?.range?.first ?: return null
    val lines = text.substring(start).lines()
    val code = Regex("[A-Za-z0-9+/]{40,}={0,2}")
    if (lines.count { it.startsWith("# 1x ") || it.startsWith("# 2x ") } < 6) return null
    if (lines.count(code::matches) != 1) return null
    return start.takeIf { lines.all { it.isBlank() || it.startsWith('#') || code.matches(it) } }
}

@Composable
private fun PostText(post: CommunityPostDetail) {
    // 卡片复制结构化代码，作者粘贴的版本可能不同，始终允许展开和选择整段原文。
    val start = remember(post) { if (post.rawType == 17 && post.deck != null) deckExportStart(post.text) else null }
    var expanded by rememberSaveable(post.id) { mutableStateOf(false) }
    val text = if (start != null && !expanded) post.text.take(start).trimEnd() else post.text
    Column {
        if (text.isNotEmpty()) SelectionContainer { Text(text, style = MaterialTheme.typography.bodyLarge) }
        if (start != null) TextButton(onClick = { expanded = !expanded }) {
            Text(stringResource(if (expanded) Res.string.community_hide_export else Res.string.community_show_export))
        }
    }
}

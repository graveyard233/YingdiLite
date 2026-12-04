package com.graveyard.core.data.mapper

import com.graveyard.core.data.network.model.BannerItem
import com.graveyard.core.data.network.model.NewsArticleTag
import com.graveyard.core.data.network.model.NewsListItem
import com.graveyard.core.model.news.NewsArticle
import com.graveyard.core.model.news.NewsAuthor
import com.graveyard.core.model.news.NewsBanner
import io.ktor.http.URLBuilder
import io.ktor.http.URLProtocol
import io.ktor.http.takeFrom
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json

private val embeddedJson = Json { ignoreUnknownKeys = true }

private const val IYINGDI_BANNER_HOST = "www.iyingdi.com"

/** Parses the API's embedded `tag_json`; malformed payloads degrade to an empty list. */
private fun parseTagLabels(raw: String): List<String> {
    if (raw.isBlank()) return emptyList()
    return runCatching {
        embeddedJson.decodeFromString<List<NewsArticleTag>>(raw)
            .map { it.label.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
    }.getOrDefault(emptyList())
}

internal fun NewsListItem.toNewsArticle(): NewsArticle = NewsArticle(
    id = feed.id,
    author = NewsAuthor(
        id = author.id,
        username = author.username,
        head = author.head,
        credits = author.credits,
        badgeJson = author.badgeJson,
    ),
    title = feed.title,
    content = feed.content,
    type = feed.type,
    style = feed.style,
    imgs = feed.imgs,
    cover = feed.cover,
    url = feed.url,
    tags = parseTagLabels(feed.tagJson),
    likeNum = feed.likeNum,
    replyNum = feed.replyNum,
    deckInfoJson = feed.deckInfoJson,
    voteOptionJson = feed.voteOptionJson,
    videoUrl = feed.videoUrl,
    sourceId = feed.sourceId,
    remunerationCreated = feed.remunerationCreated,
    showTime = feed.showTime,
)

internal fun BannerItem.toNewsBanner(): NewsBanner = NewsBanner(
    adId = adId,
    img = img,
    url = url,
    title = title,
)

/**
 * banner 只有跳转到官网（https + `www.iyingdi.com`）时才展示；
 * `wanxiu://` 之类的 App 内 scheme、第三方外链和脏数据一律丢弃。
 */
internal fun BannerItem.toNewsBannerOrNull(): NewsBanner? =
    takeIf { it.url.isIyingdiBannerUrl() }?.toNewsBanner()

private fun String.isIyingdiBannerUrl(): Boolean = runCatching {
    val url = URLBuilder().takeFrom(trim()).build()
    url.protocolOrNull == URLProtocol.HTTPS &&
        url.host.equals(IYINGDI_BANNER_HOST, ignoreCase = true)
}.getOrDefault(false)

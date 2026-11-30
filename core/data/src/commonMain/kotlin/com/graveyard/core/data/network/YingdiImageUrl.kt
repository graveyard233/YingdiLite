package com.graveyard.core.data.network

import io.ktor.http.URLBuilder
import io.ktor.http.URLProtocol
import io.ktor.http.decodeURLQueryComponent
import io.ktor.http.takeFrom

private const val IMAGE_PROCESS_PARAMETER = "x-tos-process"
private val imageQualityProcess = Regex("(image/format,[A-Za-z0-9]+)/quality,Q_[0-9]+")

/** Removes the explicit quality setting from a supported Yingdi CDN URL, if present. */
fun yingdiOriginalImageUrl(source: String): String? = runCatching {
    if (source.any { it.isWhitespace() }) return@runCatching null
    val url = URLBuilder().takeFrom(source).build()
    if (url.protocolOrNull != URLProtocol.HTTPS && url.protocolOrNull != URLProtocol.HTTP) {
        return@runCatching null
    }
    if (!url.host.equals("pic.iyingdi.com", ignoreCase = true)) return@runCatching null

    // Keep the other query fields and the fragment as they were supplied by the caller.
    val beforeFragment = source.substringBefore('#')
    val query = beforeFragment.substringAfter('?', missingDelimiterValue = "")
    val fields = query.split('&').toMutableList()
    val process = fields.withIndex().singleOrNull { (_, field) ->
        field.substringBefore('=').decodeURLQueryComponent() == IMAGE_PROCESS_PARAMETER
    } ?: return@runCatching null
    val operations = process.value.substringAfter('=', missingDelimiterValue = "").decodeURLQueryComponent()
    val match = imageQualityProcess.matchEntire(operations) ?: return@runCatching null
    fields[process.index] = "${process.value.substringBefore('=')}=${match.groupValues[1]}"

    beforeFragment.substringBefore('?') + "?" + fields.joinToString("&") + source.substring(beforeFragment.length)
}.getOrNull()

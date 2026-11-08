package com.graveyard.core.data.network.networkData

import com.graveyard.core.data.crypto.COMMENT_IMAGE_BUCKET_KEY
import com.graveyard.core.data.crypto.COMMENT_IMAGE_SIGN_KEY
import com.graveyard.core.data.crypto.YingdiSigner
import com.graveyard.core.data.network.model.CommentImageUploadResponse
import com.graveyard.core.data.result.DataError
import com.graveyard.core.data.result.DataException
import io.ktor.client.HttpClient
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlin.time.Clock

private const val COMMENT_IMAGE_UPLOAD_URL = "https://gos.gaeamobile.net/api2/upload"

/**
 * 评论图片上传服务：multipart 表单和独立盐值，不携带 Login-Token / Platform。
 * 请求 key 只传用户目录，完整对象路径和 URL 以服务端返回的 Key / Location 为准。
 */
internal class YingdiCommentImageRemoteData(
    private val client: HttpClient,
    private val json: Json,
) {
    suspend fun uploadImage(
        userId: Long,
        fileName: String,
        bytes: ByteArray,
        mimeType: String,
    ): String {
        val fields = listOf(
            "bucket_key" to COMMENT_IMAGE_BUCKET_KEY,
            "key" to "yingdi_pc/img/$userId",
            "timestamp" to Clock.System.now().epochSeconds.toString(),
        )
        val sign = YingdiSigner.sign(fields, COMMENT_IMAGE_SIGN_KEY)
        val response = client.post(COMMENT_IMAGE_UPLOAD_URL) {
            setBody(
                MultiPartFormDataContent(
                    formData {
                        fields.forEach { (name, value) -> append(name, value) }
                        append("sign", sign)
                        append(
                            "file",
                            bytes,
                            Headers.build {
                                append(HttpHeaders.ContentType, mimeType)
                                append(HttpHeaders.ContentDisposition, "filename=\"$fileName\"")
                            },
                        )
                    },
                ),
            )
        }
        if (!response.status.isSuccess()) {
            throw DataException(DataError.Http(response.status.value))
        }
        val body = response.bodyAsText()
        currentCoroutineContext().ensureActive()
        return withContext(Dispatchers.Default) {
            val payload = json.decodeFromString<CommentImageUploadResponse>(body)
            if (payload.retCode != 0) {
                throw DataException(DataError.Business(payload.retCode.toString(), payload.retMsg))
            }
            val location = payload.data?.location?.takeIf { it.isNotBlank() }
                ?: throw DataException(DataError.Parsing)
            currentCoroutineContext().ensureActive()
            location
        }
    }
}

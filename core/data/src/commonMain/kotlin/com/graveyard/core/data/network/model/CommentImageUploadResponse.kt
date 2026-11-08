package com.graveyard.core.data.network.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** 上传服务使用独立的 retCode 信封，成功时图片地址位于 data.Location。 */
@Serializable
internal data class CommentImageUploadResponse(
    val retCode: Int,
    val retMsg: String? = null,
    val data: CommentImageUploadData? = null,
)

@Serializable
internal data class CommentImageUploadData(
    @SerialName("Key")
    val key: String = "",
    @SerialName("Location")
    val location: String,
)

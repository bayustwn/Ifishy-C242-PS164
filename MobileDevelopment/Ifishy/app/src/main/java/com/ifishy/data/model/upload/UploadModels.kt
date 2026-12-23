package com.ifishy.data.model.upload

import com.google.gson.annotations.SerializedName

data class PresignUploadRequest(
    @field:SerializedName("purpose")
    val purpose: String,
    @field:SerializedName("contentType")
    val contentType: String,
    @field:SerializedName("size")
    val size: Long
)

data class CompleteUploadRequest(
    @field:SerializedName("key")
    val key: String
)

data class PresignUploadResponse(
    @field:SerializedName("success")
    val success: Boolean? = null,
    @field:SerializedName("data")
    val data: UploadPresignData? = null,
    @field:SerializedName("message")
    val message: String? = null
)

data class UploadPresignData(
    @field:SerializedName("key")
    val key: String? = null,
    @field:SerializedName("uploadUrl")
    val uploadUrl: String? = null,
    @field:SerializedName("expiresIn")
    val expiresIn: Int? = null,
    @field:SerializedName("headers")
    val headers: Map<String, String>? = null
)

data class CompleteUploadResponse(
    @field:SerializedName("success")
    val success: Boolean? = null,
    @field:SerializedName("data")
    val data: UploadedFile? = null,
    @field:SerializedName("message")
    val message: String? = null
)

data class UploadedFile(
    @field:SerializedName("key")
    val key: String? = null,
    @field:SerializedName("url")
    val url: String? = null,
    @field:SerializedName("contentType")
    val contentType: String? = null,
    @field:SerializedName("size")
    val size: Long? = null
)

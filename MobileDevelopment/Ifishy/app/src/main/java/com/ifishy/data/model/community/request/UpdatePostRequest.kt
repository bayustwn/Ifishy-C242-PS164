package com.ifishy.data.model.community.request

import com.google.gson.annotations.SerializedName

data class UpdatePostRequest(
    @field:SerializedName("title")
    val title: String? = null,
    @field:SerializedName("content")
    val content: String? = null,
    @field:SerializedName("imageKey")
    val imageKey: String? = null
)

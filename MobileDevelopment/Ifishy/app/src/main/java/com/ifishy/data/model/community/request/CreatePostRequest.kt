package com.ifishy.data.model.community.request

import com.google.gson.annotations.SerializedName

data class CreatePostRequest(
    @field:SerializedName("title")
    val title: String,
    @field:SerializedName("content")
    val content: String,
    @field:SerializedName("imageKey")
    val imageKey: String
)

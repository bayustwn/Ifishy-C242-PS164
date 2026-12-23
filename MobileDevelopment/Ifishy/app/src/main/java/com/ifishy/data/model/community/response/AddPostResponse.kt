package com.ifishy.data.model.community.response

import com.google.gson.annotations.SerializedName

data class AddPostResponse(
	@field:SerializedName("success")
	val success: Boolean? = null,
	@field:SerializedName("data")
	val data: AddPostData? = null,
	@field:SerializedName("message")
	val message: String? = null
)

data class AddPostData(
	@field:SerializedName("postId")
	val postId: String? = null
)

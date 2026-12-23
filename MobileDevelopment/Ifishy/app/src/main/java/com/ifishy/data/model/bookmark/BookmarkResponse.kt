package com.ifishy.data.model.bookmark

import com.google.gson.annotations.SerializedName

data class BookmarkResponse(

	@field:SerializedName("data")
	val bookmarks: List<BookmarksItem>? = null,

	@field:SerializedName("success")
	val success: Boolean? = null,

	@field:SerializedName("message")
	val message: String? = null
)

data class BookmarksItem(

	@field:SerializedName("item_id")
	val itemId: String? = null,

	@field:SerializedName("created_at")
	val createdAt: String? = null,

	@field:SerializedName("id")
	val id: String? = null,

	@field:SerializedName("type")
	val type: String? = null,

	@field:SerializedName("title")
	val title: String? = null
)

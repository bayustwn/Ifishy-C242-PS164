package com.ifishy.data.model.community.response

import com.google.gson.annotations.SerializedName

data class CommunityResponse(

	@field:SerializedName("success")
	val success: Boolean? = null,

	@field:SerializedName("data")
	val posts: List<PostsItem>? = null,

	@field:SerializedName("message")
	val message: String? = null
)

data class CommentsItem(

	@field:SerializedName("post_id")
	val postId: String? = null,

	@field:SerializedName("created_at")
	val createdAt: String? = null,

	@field:SerializedName("id")
	val id: String? = null,

	@field:SerializedName("content")
	val content: String? = null,

	@field:SerializedName("username")
	val username: String? = null,

	@field:SerializedName("timeSinceCommented")
	val timeSinceCommented: String? = null
)

data class PostsItem(

	@field:SerializedName("comments")
	val comments: List<CommentsItem?>? = null,

	@field:SerializedName("image_url")
	val imageUrl: String? = null,

	@field:SerializedName("created_at")
	val createdAt: String? = null,

	@field:SerializedName("likeCount")
	val likeCount: Int? = null,

	@field:SerializedName("voteStatus")
	val voteStatus: String? = null,

	@field:SerializedName("title")
	val title: String? = null,

	@field:SerializedName("content")
	val content: String? = null,

	@field:SerializedName("shareCount")
	val shareCount: Int? = null,

	@field:SerializedName("user_id")
	val userId: String? = null,

	@field:SerializedName("id")
	val id: String? = null,

	@field:SerializedName("voteCount")
	val voteCount: Int? = null,

	@field:SerializedName("timeSincePosted")
	val timeSincePosted: String? = null,

	@field:SerializedName("username")
	val username: String? = null
)

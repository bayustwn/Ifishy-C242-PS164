package com.ifishy.data.model.history

import com.google.gson.annotations.SerializedName

data class ResponseHistory(

	@field:SerializedName("success")
	val success: Boolean? = null,

	@field:SerializedName("data")
	val data: Data? = null,

	@field:SerializedName("message")
	val message: String? = null
)

data class Data(

	@field:SerializedName("imageUrl")
	val imageUrl: String? = null,

	@field:SerializedName("fishName")
	val fishName: String? = null,

	@field:SerializedName("accuracy")
	val accuracy: Float? = null
)

package com.ifishy.data.model.profile.request

import com.google.gson.annotations.SerializedName

data class UpdatePhotoProfileRequest(
    @field:SerializedName("imageKey")
    val imageKey: String
)

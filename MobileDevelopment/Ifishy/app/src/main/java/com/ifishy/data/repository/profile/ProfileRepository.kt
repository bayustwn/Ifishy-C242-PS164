package com.ifishy.data.repository.profile

import android.app.Application
import com.ifishy.api.ApiService
import com.ifishy.data.model.comments.MessageResponse
import com.ifishy.data.model.profile.request.EditProfileRequest
import com.ifishy.data.model.profile.request.UpdatePhotoProfileRequest
import com.ifishy.data.model.profile.response.ProfileResponse
import com.ifishy.data.model.profile.response.UpdatePhotoProfileResponse
import com.ifishy.data.repository.upload.UploadRepository
import com.ifishy.utils.ApiCall
import com.ifishy.utils.ResponseState
import com.ifishy.utils.SingleEvent
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Named

interface ProfileRepository {
    suspend fun getProfile(token: String, email: String): ResponseState<ProfileResponse>
    suspend fun editProfile(token: String, userData: EditProfileRequest): SingleEvent<ResponseState<MessageResponse>>
    suspend fun updateProfile(token: String, image: File): SingleEvent<ResponseState<UpdatePhotoProfileResponse>>
}

class ProfileRepositoryImpl @Inject constructor(
    private val apiService: ApiService,
    @Named("UploadRepository") private val uploadRepository: UploadRepository,
    @ApplicationContext private val context: Application
) : ProfileRepository {

    override suspend fun getProfile(token: String, email: String): ResponseState<ProfileResponse> =
        ApiCall.apiCall(context) { apiService.getProfile("Bearer $token", email) }

    override suspend fun editProfile(
        token: String,
        userData: EditProfileRequest
    ): SingleEvent<ResponseState<MessageResponse>> =
        SingleEvent(ApiCall.apiCall(context) { apiService.editProfile("Bearer $token", userData) })

    override suspend fun updateProfile(
        token: String,
        image: File
    ): SingleEvent<ResponseState<UpdatePhotoProfileResponse>> =
        SingleEvent(ApiCall.apiCall(context) {
            val imageKey = uploadRepository.uploadImage(
                token,
                image,
                UploadRepository.PURPOSE_AVATAR
            )
            apiService.updateProfile("Bearer $token", UpdatePhotoProfileRequest(imageKey))
        })
}

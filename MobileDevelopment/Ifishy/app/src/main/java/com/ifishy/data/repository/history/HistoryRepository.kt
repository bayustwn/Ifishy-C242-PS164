package com.ifishy.data.repository.history

import android.app.Application
import com.ifishy.api.ApiService
import com.ifishy.data.model.history.ResponseHistory
import com.ifishy.data.model.history.ResponseHistoryById
import com.ifishy.data.model.history.ScanHistoryPayload
import com.ifishy.data.model.upload.CompleteUploadRequest
import com.ifishy.data.model.upload.PresignUploadRequest
import com.ifishy.utils.ApiCall
import com.ifishy.utils.ResponseState
import com.ifishy.utils.SingleEvent
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.io.IOException
import javax.inject.Inject

interface HistoryRepository {
    suspend fun saveScanHistory(
        token: String,
        image: File,
        payload: ScanHistoryPayload
    ): SingleEvent<ResponseState<ResponseHistory>>

    suspend fun getScanHistory(token: String, userId: String): ResponseState<ResponseHistoryById>
}

class HistoryRepositoryImpl @Inject constructor(
    private val apiService: ApiService,
    private val okHttpClient: OkHttpClient,
    @ApplicationContext private val context: Application
) : HistoryRepository {

    override suspend fun saveScanHistory(
        token: String,
        image: File,
        payload: ScanHistoryPayload
    ): SingleEvent<ResponseState<ResponseHistory>> =
        SingleEvent(ApiCall.apiCall(context) {
            val size = withContext(Dispatchers.IO) { image.length() }
            if (size <= 0L) throw IOException("Empty scan image")

            val presignResponse = apiService.presignUpload(
                "Bearer $token",
                PresignUploadRequest(
                    purpose = "scan",
                    contentType = IMAGE_JPEG,
                    size = size
                )
            )
            val presign = presignResponse.data
            val uploadUrl = presign?.uploadUrl ?: throw IOException("Missing upload URL")
            val uploadKey = presign.key ?: throw IOException("Missing upload key")
            val contentType = presign.headers
                ?.entries
                ?.firstOrNull { it.key.equals("Content-Type", ignoreCase = true) }
                ?.value
                ?: IMAGE_JPEG

            uploadToPresignedUrl(uploadUrl, image, contentType)

            val completeResponse = apiService.completeUpload(
                "Bearer $token",
                CompleteUploadRequest(key = uploadKey)
            )
            val imageKey = completeResponse.data?.key ?: throw IOException("Missing uploaded image key")

            apiService.saveScanHistory("Bearer $token", payload.toRequest(imageKey))
        })

    override suspend fun getScanHistory(token: String, userId: String): ResponseState<ResponseHistoryById> =
        ApiCall.apiCall(context) { apiService.getScanHistory("Bearer $token", userId) }

    private suspend fun uploadToPresignedUrl(uploadUrl: String, image: File, contentType: String) {
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(uploadUrl)
                .put(image.asRequestBody(contentType.toMediaType()))
                .build()
            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("Scan image upload failed with HTTP ${response.code}")
                }
            }
        }
    }

    companion object {
        private const val IMAGE_JPEG = "image/jpeg"
    }
}

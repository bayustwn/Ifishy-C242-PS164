package com.ifishy.data.repository.upload

import com.ifishy.api.ApiService
import com.ifishy.data.model.upload.CompleteUploadRequest
import com.ifishy.data.model.upload.PresignUploadRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.io.IOException
import javax.inject.Inject

interface UploadRepository {
    suspend fun uploadImage(token: String, file: File, purpose: String): String

    companion object {
        const val PURPOSE_AVATAR = "avatar"
        const val PURPOSE_POST = "post"
        const val PURPOSE_SCAN = "scan"
        const val CONTENT_TYPE_JPEG = "image/jpeg"
    }
}

class UploadRepositoryImpl @Inject constructor(
    private val apiService: ApiService,
    private val okHttpClient: OkHttpClient
) : UploadRepository {

    override suspend fun uploadImage(token: String, file: File, purpose: String): String {
        val size = withContext(Dispatchers.IO) { file.length() }
        if (size <= 0L) throw IOException("Empty upload file")

        val presign = apiService.presignUpload(
            "Bearer $token",
            PresignUploadRequest(
                purpose = purpose,
                contentType = UploadRepository.CONTENT_TYPE_JPEG,
                size = size
            )
        ).data
        val uploadUrl = presign?.uploadUrl ?: throw IOException("Missing upload URL")
        val uploadKey = presign.key ?: throw IOException("Missing upload key")
        val contentType = presign.headers
            ?.entries
            ?.firstOrNull { it.key.equals("Content-Type", ignoreCase = true) }
            ?.value
            ?: UploadRepository.CONTENT_TYPE_JPEG

        uploadToPresignedUrl(uploadUrl, file, contentType)

        return apiService.completeUpload(
            "Bearer $token",
            CompleteUploadRequest(key = uploadKey)
        ).data?.key ?: throw IOException("Missing uploaded image key")
    }

    private suspend fun uploadToPresignedUrl(uploadUrl: String, file: File, contentType: String) {
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(uploadUrl)
                .put(file.asRequestBody(contentType.toMediaType()))
                .build()
            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("Upload failed with HTTP ${response.code}")
                }
            }
        }
    }
}

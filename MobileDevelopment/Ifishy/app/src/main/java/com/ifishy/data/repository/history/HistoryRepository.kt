package com.ifishy.data.repository.history

import android.app.Application
import com.ifishy.api.ApiService
import com.ifishy.data.model.history.ResponseHistory
import com.ifishy.data.model.history.ResponseHistoryById
import com.ifishy.data.model.history.ScanHistoryPayload
import com.ifishy.data.repository.upload.UploadRepository
import com.ifishy.utils.ApiCall
import com.ifishy.utils.ResponseState
import com.ifishy.utils.SingleEvent
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Named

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
    @Named("UploadRepository") private val uploadRepository: UploadRepository,
    @ApplicationContext private val context: Application
) : HistoryRepository {

    override suspend fun saveScanHistory(
        token: String,
        image: File,
        payload: ScanHistoryPayload
    ): SingleEvent<ResponseState<ResponseHistory>> =
        SingleEvent(ApiCall.apiCall(context) {
            val imageKey = uploadRepository.uploadImage(
                token,
                image,
                UploadRepository.PURPOSE_SCAN
            )
            apiService.saveScanHistory("Bearer $token", payload.toRequest(imageKey))
        })

    override suspend fun getScanHistory(token: String, userId: String): ResponseState<ResponseHistoryById> =
        ApiCall.apiCall(context) { apiService.getScanHistory("Bearer $token", userId) }
}

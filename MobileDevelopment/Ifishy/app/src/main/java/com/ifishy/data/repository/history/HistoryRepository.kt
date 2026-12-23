package com.ifishy.data.repository.history

import android.app.Application
import com.ifishy.api.ApiService
import com.ifishy.data.model.history.ResponseHistory
import com.ifishy.data.model.history.ResponseHistoryById
import com.ifishy.utils.ApiCall
import com.ifishy.utils.ResponseState
import com.ifishy.utils.SingleEvent
import dagger.hilt.android.qualifiers.ApplicationContext
import okhttp3.MultipartBody
import okhttp3.RequestBody
import javax.inject.Inject

interface HistoryRepository{
    suspend fun saveScanHistory(fishImage: MultipartBody.Part,
                                userId: RequestBody,
                                disease: RequestBody,
                                confidence: RequestBody,
                                description: RequestBody,
                                treatment: RequestBody,
                                validation: RequestBody
    ): SingleEvent<ResponseState<ResponseHistory>>

    suspend fun getScanHistory(userId: Int): ResponseState<ResponseHistoryById>
}
class HistoryRepositoryImpl @Inject constructor(private val apiService: ApiService, @ApplicationContext private val context: Application) : HistoryRepository {

    override suspend fun saveScanHistory(
        fishImage: MultipartBody.Part,
        userId: RequestBody,
        disease: RequestBody,
        confidence: RequestBody,
        description: RequestBody,
        treatment: RequestBody,
        validation: RequestBody
    ): SingleEvent<ResponseState<ResponseHistory>> =
        SingleEvent(ApiCall.apiCall(context) { apiService.saveScanHistory(fishImage, userId, disease, confidence,description,treatment,validation) })

    override suspend fun getScanHistory(userId: Int): ResponseState<ResponseHistoryById> =
        ApiCall.apiCall(context) { apiService.getScanHistory(userId) }
}

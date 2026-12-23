package com.ifishy.data.repository.scan

import android.app.Application
import com.ifishy.data.model.classification.ClassificationResponse
import com.ifishy.ml.MlService
import com.ifishy.utils.ApiCall
import com.ifishy.utils.ResponseState
import com.ifishy.utils.SingleEvent
import okhttp3.MultipartBody
import javax.inject.Inject

interface ScanRepository {
    suspend fun predict(image:MultipartBody.Part): SingleEvent<ResponseState<ClassificationResponse>>
}

class ScanRepositoryImpl @Inject constructor(private val mlService: MlService,private val context: Application):ScanRepository{
    override suspend fun predict(image: MultipartBody.Part): SingleEvent<ResponseState<ClassificationResponse>> =
        SingleEvent(ApiCall.apiCall(context) { mlService.getClassificaton(image) })

}

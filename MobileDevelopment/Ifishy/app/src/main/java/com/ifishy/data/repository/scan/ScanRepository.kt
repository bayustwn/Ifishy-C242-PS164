package com.ifishy.data.repository.scan

import android.app.Application
import android.net.Uri
import com.ifishy.R
import com.ifishy.data.model.classification.ClassificationResponse
import com.ifishy.ml.DiseaseCatalog
import com.ifishy.ml.OfflineDiseaseClassifier
import com.ifishy.utils.ImageProcessing
import com.ifishy.utils.ResponseState
import com.ifishy.utils.SingleEvent
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

interface ScanRepository {
    suspend fun predict(image: Uri): SingleEvent<ResponseState<ClassificationResponse>>
}

class ScanRepositoryImpl @Inject constructor(
    private val classifier: OfflineDiseaseClassifier,
    @ApplicationContext private val context: Application
) : ScanRepository {

    override suspend fun predict(image: Uri): SingleEvent<ResponseState<ClassificationResponse>> {
        val result: ResponseState<ClassificationResponse> = withContext(Dispatchers.IO) {
            val bitmap = ImageProcessing.decodeBitmap(
                context,
                image,
                OfflineDiseaseClassifier.INPUT_SIZE,
                OfflineDiseaseClassifier.INPUT_SIZE
            )
            if (bitmap == null) {
                ResponseState.Error(context.getString(R.string.gagal_memindai))
            } else {
                try {
                    val prediction = classifier.classify(bitmap)
                    ResponseState.Success(
                        DiseaseCatalog.toResponse(
                            prediction.classIndex,
                            prediction.confidencePercent
                        )
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    ResponseState.Error(context.getString(R.string.gagal_memindai))
                } finally {
                    bitmap.recycle()
                }
            }
        }
        return SingleEvent(result)
    }
}

package com.ifishy.data.model.history

import com.google.gson.annotations.SerializedName
import com.ifishy.utils.ScanConfidence

data class ScanHistoryPayload(
    val disease: String,
    val confidencePercent: String,
    val description: String,
    val treatment: String,
    val validation: String
) {
    fun toRequest(imageKey: String): SaveScanHistoryRequest {
        val confidence = ScanConfidence.toRatio(confidencePercent)
            ?: error("Invalid confidence: $confidencePercent")
        return SaveScanHistoryRequest(
            imageKey = imageKey,
            disease = disease,
            confidence = confidence,
            description = description,
            treatment = treatment,
            validation = validation
        )
    }
}

data class SaveScanHistoryRequest(
    @field:SerializedName("imageKey")
    val imageKey: String,
    @field:SerializedName("disease")
    val disease: String,
    @field:SerializedName("confidence")
    val confidence: Float,
    @field:SerializedName("description")
    val description: String,
    @field:SerializedName("treatment")
    val treatment: String,
    @field:SerializedName("validation")
    val validation: String
)

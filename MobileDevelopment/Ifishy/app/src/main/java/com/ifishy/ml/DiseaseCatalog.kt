package com.ifishy.ml

import com.ifishy.data.model.classification.ClassificationResponse
import com.ifishy.data.model.classification.Details
import com.ifishy.utils.ScanConfidence

object DiseaseCatalog {

    data class DiseaseInfo(
        val name: String,
        val cause: String,
        val treatment: String,
        val validation: String
    )

    // Order must match the model output tensor, as verified by export_tflite.py.
    val entries: List<DiseaseInfo> = listOf(
        DiseaseInfo(
            name = "Penyakit Merah Bakteri",
            cause = "Utamanya disebabkan oleh Aeromonas spp. atau Pseudomonas spp., tetapi juga dapat melibatkan bakteri lain yang menyerang jaringan tubuh ikan.",
            treatment = "Gunakan antibiotik sulfonamida, lakukan perawatan luka lokal.",
            validation = "Cek dengan ahli apakah spesifik bakteri ini memerlukan kombinasi antibiotik lain."
        ),
        DiseaseInfo(
            name = "Penyakit Bakteri - Aeromoniasis (Infeksi Aeromonas)",
            cause = "Utamanya disebabkan oleh Aeromonas spp., tetapi juga dapat melibatkan Pseudomonas spp. atau bakteri lainnya.",
            treatment = "Berikan antibiotik seperti oksitetrasiklin, perbaiki kualitas air.",
            validation = "Informasi ini sering ditemukan dalam referensi umum kesehatan ikan."
        ),
        DiseaseInfo(
            name = "Penyakit Insang Bakteri",
            cause = "Utamanya disebabkan oleh Flavobacterium branchiophilum, tetapi juga dapat melibatkan Aeromonas spp., Pseudomonas spp., atau Vibrio spp.",
            treatment = "Gunakan antibiotik seperti kloramfenikol, perbaiki aerasi air.",
            validation = "Informasi sesuai dengan literatur akuakultur."
        ),
        DiseaseInfo(
            name = "Penyakit Jamur - Saprolegniasis (Infeksi Kapang Air)",
            cause = "Utamanya disebabkan oleh kapang Saprolegnia spp., tetapi juga dapat melibatkan jenis kapang air lainnya seperti Achlya spp.",
            treatment = "Gunakan fungisida seperti malachite green atau larutan garam.",
            validation = "Penggunaan malachite green dibatasi di beberapa negara, periksa regulasi lokal."
        ),
        DiseaseInfo(
            name = "Ikan Sehat",
            cause = "Tidak ada.",
            treatment = "Tidak ada pengobatan yang diperlukan, lanjutkan perawatan normal.",
            validation = "Informasi ini aman dan pasti benar."
        ),
        DiseaseInfo(
            name = "Penyakit Parasit",
            cause = "Utamanya disebabkan oleh Ichthyophthirius multifiliis (penyakit bintik putih), tetapi juga dapat melibatkan parasit lain seperti Trichodina spp. atau Dactylogyrus spp.",
            treatment = "Gunakan formalin, metil biru, atau larutan garam. Tingkatkan kualitas lingkungan.",
            validation = "Penanganan bintik putih sering menggunakan formalin, pastikan dosis sesuai panduan."
        ),
        DiseaseInfo(
            name = "Penyakit Virus - Penyakit Ekor Putih",
            cause = "Utamanya disebabkan oleh virus seperti Iridovirus atau Betanodavirus, tetapi virus lain juga bisa menyebabkan infeksi serupa.",
            treatment = "Isolasi ikan yang terinfeksi dan perbaiki kualitas air.",
            validation = "Tidak ada pengobatan langsung untuk virus, fokus pada pencegahan."
        )
    )

    fun toResponse(classIndex: Int, confidencePercent: Float): ClassificationResponse {
        val info = entries.getOrNull(classIndex)
            ?: error("Unknown disease class index: $classIndex")
        return ClassificationResponse(
            disease = info.name,
            confidence = ScanConfidence.format(confidencePercent),
            details = Details(
                validasi = info.validation,
                rekomendasiPengobatan = info.treatment,
                penyebab = info.cause
            ),
            message = "Prediction successful!"
        )
    }
}

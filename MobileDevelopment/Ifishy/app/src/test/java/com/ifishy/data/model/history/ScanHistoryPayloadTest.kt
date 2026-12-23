package com.ifishy.data.model.history

import com.google.gson.Gson
import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test

class ScanHistoryPayloadTest {

    private lateinit var gson: Gson

    @Before
    fun setUp() {
        gson = Gson()
    }

    @Test
    fun toRequest_mapsFormMetadataAndConfidenceRatio() {
        val payload = ScanHistoryPayload(
            disease = "Penyakit Parasit",
            confidencePercent = "87.5%",
            description = "Penyebab penyakit",
            treatment = "Rekomendasi pengobatan",
            validation = "Validasi informasi"
        )

        val request = payload.toRequest("scans/user-id/scan-id.jpg")

        assertEquals("scans/user-id/scan-id.jpg", request.imageKey)
        assertEquals("Penyakit Parasit", request.disease)
        assertEquals(0.875f, request.confidence, 0.0001f)
        assertEquals("Penyebab penyakit", request.description)
        assertEquals("Rekomendasi pengobatan", request.treatment)
        assertEquals("Validasi informasi", request.validation)
    }

    @Test
    fun toRequest_rejectsMalformedConfidence() {
        val payload = ScanHistoryPayload(
            disease = "Ikan Sehat",
            confidencePercent = "not-a-number",
            description = "d",
            treatment = "t",
            validation = "v"
        )

        assertThrows(IllegalStateException::class.java) {
            payload.toRequest("scans/user-id/scan-id.jpg")
        }
    }

    @Test
    fun saveScanHistoryRequest_serializesBackendFieldNames() {
        val request = ScanHistoryPayload(
            disease = "Ikan Sehat",
            confidencePercent = "97.43%",
            description = "d",
            treatment = "t",
            validation = "v"
        ).toRequest("scans/user-id/scan-id.jpg")

        val json = JsonParser.parseString(gson.toJson(request)).asJsonObject

        assertEquals(
            setOf("imageKey", "disease", "confidence", "description", "treatment", "validation"),
            json.keySet()
        )
        assertEquals("scans/user-id/scan-id.jpg", json.get("imageKey").asString)
        assertEquals("Ikan Sehat", json.get("disease").asString)
        assertEquals(0.9743, json.get("confidence").asDouble, 0.0001)
        assertEquals("d", json.get("description").asString)
        assertEquals("t", json.get("treatment").asString)
        assertEquals("v", json.get("validation").asString)
    }

    @Test
    fun saveScanHistoryResponse_parsesNestedBackendData() {
        val json = """
            {
                "success": true,
                "data": {
                    "imageUrl": "https://media.example.com/scans/user-id/scan-id.jpg",
                    "fishName": "Ikan Sehat",
                    "accuracy": 0.9743
                },
                "message": "Riwayat scan berhasil disimpan!"
            }
        """.trimIndent()

        val response = gson.fromJson(json, ResponseHistory::class.java)

        assertEquals(true, response.success)
        assertEquals("Riwayat scan berhasil disimpan!", response.message)
        assertEquals("https://media.example.com/scans/user-id/scan-id.jpg", response.data?.imageUrl)
        assertEquals("Ikan Sehat", response.data?.fishName)
        assertEquals(0.9743f, response.data?.accuracy ?: 0f, 0.0001f)
    }

    @Test
    fun scanHistoryListResponse_parsesUuidIdsAndRatioConfidence() {
        val json = """
            {
                "success": true,
                "data": [
                    {
                        "id": "9b6c2f58-6d0b-4c0e-9d31-7d5f9a0f0a11",
                        "userId": "7b86ce1b-2c82-4cc3-b49b-f87ece08398b",
                        "fishImage": "https://media.example.com/scans/7b86ce1b-2c82-4cc3-b49b-f87ece08398b/scan-id.jpg",
                        "disease": "Penyakit Parasit",
                        "confidence": 0.875,
                        "description": "Penyebab",
                        "treatment": "Penanganan",
                        "validation": "Validasi",
                        "scanTimestamp": "2026-12-23T08:00:00.000Z"
                    }
                ],
                "message": "Scan history berhasil diambil!"
            }
        """.trimIndent()

        val response = gson.fromJson(json, ResponseHistoryById::class.java)
        val item = response.data?.single()

        assertEquals(true, response.success)
        assertEquals("9b6c2f58-6d0b-4c0e-9d31-7d5f9a0f0a11", item?.id)
        assertEquals("7b86ce1b-2c82-4cc3-b49b-f87ece08398b", item?.userId)
        assertEquals(
            "https://media.example.com/scans/7b86ce1b-2c82-4cc3-b49b-f87ece08398b/scan-id.jpg",
            item?.fishImage
        )
        assertEquals(0.875f, item?.confidence ?: 0f, 0.0001f)
        assertEquals("Validasi", item?.validation)
        assertEquals("2026-12-23T08:00:00.000Z", item?.scanTimestamp)
    }

    @Test
    fun scanHistoryListResponse_allowsNullValidation() {
        val json = """
            {
                "success": true,
                "data": [
                    {
                        "id": "9b6c2f58-6d0b-4c0e-9d31-7d5f9a0f0a11",
                        "userId": "7b86ce1b-2c82-4cc3-b49b-f87ece08398b",
                        "fishImage": "https://media.example.com/scans/scan-id.jpg",
                        "disease": "Ikan Sehat",
                        "confidence": 0.5,
                        "description": "d",
                        "treatment": "t",
                        "validation": null,
                        "scanTimestamp": "2026-12-23T08:00:00.000Z"
                    }
                ]
            }
        """.trimIndent()

        val response = gson.fromJson(json, ResponseHistoryById::class.java)

        assertNull(response.data?.single()?.validation)
    }
}

package com.ifishy.data.model.upload

import com.google.gson.Gson
import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class UploadModelsTest {

    private lateinit var gson: Gson

    @Before
    fun setUp() {
        gson = Gson()
    }

    @Test
    fun presignRequest_serializesBackendFieldNames() {
        val json = JsonParser.parseString(
            gson.toJson(
                PresignUploadRequest(
                    purpose = "scan",
                    contentType = "image/jpeg",
                    size = 2048L
                )
            )
        ).asJsonObject

        assertEquals(setOf("purpose", "contentType", "size"), json.keySet())
        assertEquals("scan", json.get("purpose").asString)
        assertEquals("image/jpeg", json.get("contentType").asString)
        assertEquals(2048L, json.get("size").asLong)
    }

    @Test
    fun completeRequest_serializesKey() {
        val json = JsonParser.parseString(
            gson.toJson(CompleteUploadRequest(key = "scans/user-id/scan-id.jpg"))
        ).asJsonObject

        assertEquals(setOf("key"), json.keySet())
        assertEquals("scans/user-id/scan-id.jpg", json.get("key").asString)
    }

    @Test
    fun presignResponse_parsesNestedUploadData() {
        val json = """
            {
                "success": true,
                "data": {
                    "key": "scans/7b86ce1b-2c82-4cc3-b49b-f87ece08398b/scan-id.jpg",
                    "uploadUrl": "https://r2.example.com/bucket/key?X-Amz-Signature=abc",
                    "expiresIn": 300,
                    "headers": {
                        "Content-Type": "image/jpeg"
                    }
                },
                "message": "Upload URL created"
            }
        """.trimIndent()

        val response = gson.fromJson(json, PresignUploadResponse::class.java)

        assertEquals(true, response.success)
        assertEquals("scans/7b86ce1b-2c82-4cc3-b49b-f87ece08398b/scan-id.jpg", response.data?.key)
        assertEquals(
            "https://r2.example.com/bucket/key?X-Amz-Signature=abc",
            response.data?.uploadUrl
        )
        assertEquals(300, response.data?.expiresIn)
        assertEquals("image/jpeg", response.data?.headers?.get("Content-Type"))
    }

    @Test
    fun completeResponse_parsesVerifiedUpload() {
        val json = """
            {
                "success": true,
                "data": {
                    "key": "scans/7b86ce1b-2c82-4cc3-b49b-f87ece08398b/scan-id.jpg",
                    "url": "https://media.example.com/scans/7b86ce1b-2c82-4cc3-b49b-f87ece08398b/scan-id.jpg",
                    "contentType": "image/jpeg",
                    "size": 2048
                },
                "message": "Upload verified"
            }
        """.trimIndent()

        val response = gson.fromJson(json, CompleteUploadResponse::class.java)

        assertEquals(true, response.success)
        assertEquals(
            "scans/7b86ce1b-2c82-4cc3-b49b-f87ece08398b/scan-id.jpg",
            response.data?.key
        )
        assertEquals(
            "https://media.example.com/scans/7b86ce1b-2c82-4cc3-b49b-f87ece08398b/scan-id.jpg",
            response.data?.url
        )
        assertEquals("image/jpeg", response.data?.contentType)
        assertEquals(2048L, response.data?.size)
    }
}

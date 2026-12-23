package com.ifishy.data.repository.upload

import com.ifishy.api.ApiService
import com.ifishy.data.model.upload.CompleteUploadRequest
import com.ifishy.data.model.upload.CompleteUploadResponse
import com.ifishy.data.model.upload.PresignUploadRequest
import com.ifishy.data.model.upload.PresignUploadResponse
import com.ifishy.data.model.upload.UploadPresignData
import com.ifishy.data.model.upload.UploadedFile
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.File
import java.io.IOException
import java.lang.reflect.Proxy

class UploadRepositoryImplTest {

    @Test
    fun uploadImage_presignsPutsSignedBodyAndCompletes() = runBlocking {
        val bytes = byteArrayOf(
            0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 1, 2, 3
        )
        val file = File.createTempFile("scan", ".jpg").apply { writeBytes(bytes) }
        try {
            val api = RecordingApi()
            var capturedRequest: Request? = null
            var capturedBody: ByteArray? = null
            val client = OkHttpClient.Builder()
                .addInterceptor { chain ->
                    val request = chain.request()
                    capturedRequest = request
                    capturedBody = request.body?.let { body ->
                        Buffer().also { body.writeTo(it) }.readByteArray()
                    }
                    Response.Builder()
                        .request(request)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .body("".toResponseBody("text/plain".toMediaType()))
                        .build()
                }
                .build()

            val repository = UploadRepositoryImpl(api.service, client)
            val uploadedKey = repository.uploadImage(
                "jwt-token",
                file,
                UploadRepository.PURPOSE_SCAN
            )

            assertEquals("scans/user-id/scan-id.jpg", uploadedKey)
            assertEquals("Bearer jwt-token", api.presignToken)
            assertEquals(
                PresignUploadRequest(
                    purpose = UploadRepository.PURPOSE_SCAN,
                    contentType = UploadRepository.CONTENT_TYPE_JPEG,
                    size = bytes.size.toLong()
                ),
                api.presignRequest
            )

            val uploadRequest = capturedRequest
            assertEquals("PUT", uploadRequest?.method)
            assertEquals(
                "https://r2.example.com/upload?X-Amz-Signature=abc",
                uploadRequest?.url.toString()
            )
            assertEquals(
                UploadRepository.CONTENT_TYPE_JPEG,
                uploadRequest?.body?.contentType().toString()
            )
            assertEquals(bytes.size.toLong(), uploadRequest?.body?.contentLength())
            assertArrayEquals(bytes, capturedBody)

            assertEquals("Bearer jwt-token", api.completeToken)
            assertEquals(
                CompleteUploadRequest("scans/user-id/scan-id.jpg"),
                api.completeRequest
            )
        } finally {
            file.delete()
        }
    }

    @Test
    fun uploadImage_usesContentTypeHeaderReturnedByPresign() = runBlocking {
        val file = File.createTempFile("avatar", ".jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        try {
            val api = RecordingApi(
                presignHeaders = mapOf("content-type" to "image/png")
            )
            var capturedRequest: Request? = null
            val client = OkHttpClient.Builder()
                .addInterceptor { chain ->
                    capturedRequest = chain.request()
                    Response.Builder()
                        .request(chain.request())
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .body("".toResponseBody("text/plain".toMediaType()))
                        .build()
                }
                .build()

            UploadRepositoryImpl(api.service, client).uploadImage(
                "jwt-token",
                file,
                UploadRepository.PURPOSE_AVATAR
            )

            assertEquals("image/png", capturedRequest?.body?.contentType().toString())
        } finally {
            file.delete()
        }
    }

    @Test
    fun uploadImage_rejectsEmptyFileBeforeCallingApi() {
        val file = File.createTempFile("empty", ".jpg")
        try {
            val api = RecordingApi()
            val repository = UploadRepositoryImpl(api.service, OkHttpClient())

            assertThrows(IOException::class.java) {
                runBlocking {
                    repository.uploadImage("jwt-token", file, UploadRepository.PURPOSE_POST)
                }
            }
            assertEquals(null, api.presignRequest)
        } finally {
            file.delete()
        }
    }

    @Test
    fun uploadImage_failsWhenPresignedPutIsRejected() {
        val file = File.createTempFile("post", ".jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        try {
            val api = RecordingApi()
            val client = OkHttpClient.Builder()
                .addInterceptor { chain ->
                    Response.Builder()
                        .request(chain.request())
                        .protocol(Protocol.HTTP_1_1)
                        .code(403)
                        .message("Forbidden")
                        .body("".toResponseBody("text/plain".toMediaType()))
                        .build()
                }
                .build()
            val repository = UploadRepositoryImpl(api.service, client)

            assertThrows(IOException::class.java) {
                runBlocking {
                    repository.uploadImage("jwt-token", file, UploadRepository.PURPOSE_POST)
                }
            }
            assertEquals(null, api.completeRequest)
        } finally {
            file.delete()
        }
    }

    private class RecordingApi(
        presignHeaders: Map<String, String> = mapOf("Content-Type" to "image/jpeg")
    ) {
        var presignToken: String? = null
        var presignRequest: PresignUploadRequest? = null
        var completeToken: String? = null
        var completeRequest: CompleteUploadRequest? = null

        private val presignResponse = PresignUploadResponse(
            success = true,
            data = UploadPresignData(
                key = "scans/user-id/scan-id.jpg",
                uploadUrl = "https://r2.example.com/upload?X-Amz-Signature=abc",
                expiresIn = 300,
                headers = presignHeaders
            ),
            message = "Upload URL created"
        )

        private val completeResponse = CompleteUploadResponse(
            success = true,
            data = UploadedFile(
                key = "scans/user-id/scan-id.jpg",
                url = "https://media.example.com/scans/user-id/scan-id.jpg",
                contentType = "image/jpeg",
                size = 7
            ),
            message = "Upload verified"
        )

        val service: ApiService = Proxy.newProxyInstance(
            ApiService::class.java.classLoader,
            arrayOf(ApiService::class.java)
        ) { _, method, args ->
            when (method.name) {
                "presignUpload" -> {
                    presignToken = args[0] as String
                    presignRequest = args[1] as PresignUploadRequest
                    presignResponse
                }
                "completeUpload" -> {
                    completeToken = args[0] as String
                    completeRequest = args[1] as CompleteUploadRequest
                    completeResponse
                }
                else -> error("Unexpected API call: ${method.name}")
            }
        } as ApiService
    }
}

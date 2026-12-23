package com.ifishy.utils

import android.content.Context
import com.google.gson.Gson
import com.ifishy.R
import com.ifishy.data.model.auth.ErrorResponse
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException

object ApiCall {

    private val gson = Gson()

    fun parseErrorMessage(body: String?, fallback: String): String {
        if (body.isNullOrBlank()) return fallback
        return try {
            val parsed = gson.fromJson(body, ErrorResponse::class.java)
            parsed?.actualMessage?.takeIf { it.isNotBlank() } ?: fallback
        } catch (_: Exception) {
            fallback
        }
    }

    fun parseHttpErrorMessage(exception: HttpException, fallback: String): String {
        val body = try {
            exception.response()?.errorBody()?.string()
        } catch (_: Exception) {
            null
        }
        return parseErrorMessage(body, fallback)
    }

    suspend fun <T> apiCall(context: Context, call: suspend () -> T): ResponseState<T> {
        return try {
            ResponseState.Success(call())
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            ResponseState.Error(context.getString(R.string.no_internet))
        } catch (e: HttpException) {
            ResponseState.Error(
                parseHttpErrorMessage(e, context.getString(R.string.internal_server_error))
            )
        } catch (e: Exception) {
            ResponseState.Error(context.getString(R.string.internal_server_error))
        }
    }
}

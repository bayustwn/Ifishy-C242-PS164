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

    data class ParsedError(
        val message: String,
        val code: String? = null
    )

    fun parseError(body: String?, fallback: String): ParsedError {
        if (body.isNullOrBlank()) return ParsedError(fallback)
        return try {
            val parsed = gson.fromJson(body, ErrorResponse::class.java)
            val message = parsed?.actualMessage?.takeIf { it.isNotBlank() } ?: fallback
            val code = parsed?.error?.code?.takeIf { it.isNotBlank() }
            ParsedError(message, code)
        } catch (_: Exception) {
            ParsedError(fallback)
        }
    }

    fun parseErrorMessage(body: String?, fallback: String): String =
        parseError(body, fallback).message

    fun parseHttpError(exception: HttpException, fallback: String): ParsedError {
        val body = try {
            exception.response()?.errorBody()?.string()
        } catch (_: Exception) {
            null
        }
        return parseError(body, fallback)
    }

    fun parseHttpErrorMessage(exception: HttpException, fallback: String): String =
        parseHttpError(exception, fallback).message

    suspend fun <T> apiCall(context: Context, call: suspend () -> T): ResponseState<T> {
        return try {
            ResponseState.Success(call())
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            ResponseState.Error(context.getString(R.string.no_internet))
        } catch (e: HttpException) {
            val parsed = parseHttpError(e, context.getString(R.string.internal_server_error))
            ResponseState.Error(parsed.message, parsed.code)
        } catch (e: Exception) {
            ResponseState.Error(context.getString(R.string.internal_server_error))
        }
    }
}

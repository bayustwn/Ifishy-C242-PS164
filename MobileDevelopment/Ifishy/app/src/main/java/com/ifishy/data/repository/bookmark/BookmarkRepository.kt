package com.ifishy.data.repository.bookmark

import android.app.Application
import com.ifishy.api.ApiService
import com.ifishy.data.model.bookmark.BookmarkRequest
import com.ifishy.data.model.bookmark.BookmarkResponse
import com.ifishy.data.model.comments.MessageResponse
import com.ifishy.utils.ApiCall
import com.ifishy.utils.ResponseState
import com.ifishy.utils.SingleEvent
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

interface BookmarkRepository {

    suspend fun getAllBookmark(token: String): ResponseState<BookmarkResponse>
    suspend fun setBookmark(token: String,item:BookmarkRequest): SingleEvent<ResponseState<MessageResponse>>
    suspend fun removeBookmark(token: String,item: BookmarkRequest): SingleEvent<ResponseState<MessageResponse>>

}

class BookmarkRepositoryImpl@Inject constructor(private val apiService: ApiService,@ApplicationContext private val context: Application): BookmarkRepository{
    override suspend fun getAllBookmark(token:String): ResponseState<BookmarkResponse> =
        ApiCall.apiCall(context) { apiService.getAllBookmark("Bearer $token") }

    override suspend fun setBookmark(
        token: String,
        item: BookmarkRequest
    ): SingleEvent<ResponseState<MessageResponse>> =
        SingleEvent(ApiCall.apiCall(context) { apiService.setBookmark("Bearer $token",item) })

    override suspend fun removeBookmark(
        token: String,
        item: BookmarkRequest
    ): SingleEvent<ResponseState<MessageResponse>> =
        SingleEvent(ApiCall.apiCall(context) { apiService.deleteBookmark("Bearer $token",item) })

}

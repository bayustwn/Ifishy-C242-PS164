package com.ifishy.data.repository.community

import android.app.Application
import com.ifishy.api.ApiService
import com.ifishy.data.model.comments.MessageResponse
import com.ifishy.data.model.comments.CommentByIdResponse
import com.ifishy.data.model.comments.CommentsResponse
import com.ifishy.data.model.comments.request.AddCommentRequest
import com.ifishy.data.model.community.request.CreatePostRequest
import com.ifishy.data.model.community.request.UpdatePostRequest
import com.ifishy.data.model.community.response.AddPostResponse
import com.ifishy.data.model.community.response.CommunityDetailResponse
import com.ifishy.data.model.community.response.CommunityResponse
import com.ifishy.data.repository.upload.UploadRepository
import com.ifishy.utils.ApiCall
import com.ifishy.utils.ResponseState
import com.ifishy.utils.SingleEvent
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Named

interface CommunityRepository {
    suspend fun getAllPosts(token: String): ResponseState<CommunityResponse>
    suspend fun getPostById(token: String,id:String): ResponseState<CommunityDetailResponse>
    suspend fun getAllComments(token: String,id: String): ResponseState<CommentsResponse>
    suspend fun getCommentById(token: String,id: String): ResponseState<CommentByIdResponse>
    suspend fun addComment(token: String,id:String,content:String): SingleEvent<ResponseState<MessageResponse>>
    suspend fun addReply(token: String,id: String,content: String): SingleEvent<ResponseState<MessageResponse>>
    suspend fun addUpvote(token: String,id: String): SingleEvent<ResponseState<MessageResponse>>
    suspend fun addDownVote(token: String,id: String): SingleEvent<ResponseState<MessageResponse>>
    suspend fun removeUpvote(token: String,id: String): SingleEvent<ResponseState<MessageResponse>>
    suspend fun removeDownVote(token: String,id: String): SingleEvent<ResponseState<MessageResponse>>
    suspend fun sharePost(token: String,id: String): SingleEvent<ResponseState<MessageResponse>>
    suspend fun likePost(token: String,id: String): SingleEvent<ResponseState<MessageResponse>>
    suspend fun unLikePost(token: String,id: String): SingleEvent<ResponseState<MessageResponse>>
    suspend fun uploadPost(token: String, title: String, content: String, image: File): SingleEvent<ResponseState<AddPostResponse>>
    suspend fun updatePost(token: String, id: String, title: String, content: String, image: File?): SingleEvent<ResponseState<MessageResponse>>
}

class CommunityRepositoryImpl @Inject constructor(
    private val apiService: ApiService,
    @Named("UploadRepository") private val uploadRepository: UploadRepository,
    @ApplicationContext private val context: Application
) : CommunityRepository {

    override suspend fun getAllPosts(token: String): ResponseState<CommunityResponse> =
        ApiCall.apiCall(context) { apiService.getPosts("Bearer $token") }

    override suspend fun getPostById(token: String, id: String): ResponseState<CommunityDetailResponse> =
        ApiCall.apiCall(context) { apiService.getPostById("Bearer $token", id) }

    override suspend fun getAllComments(token: String, id: String): ResponseState<CommentsResponse> =
        ApiCall.apiCall(context) { apiService.getAllComments("Bearer $token",id) }

    override suspend fun getCommentById(
        token: String,
        id: String
    ): ResponseState<CommentByIdResponse> =
        ApiCall.apiCall(context) { apiService.getCommentById("Bearer $token",id) }

    override suspend fun addComment(
        token: String,
        id: String,
        content: String
    ): SingleEvent<ResponseState<MessageResponse>> =
        SingleEvent(ApiCall.apiCall(context) { apiService.addComments("Bearer $token",id, AddCommentRequest(content = content)) })

    override suspend fun addReply(
        token: String,
        id: String,
        content: String
    ): SingleEvent<ResponseState<MessageResponse>> =
        SingleEvent(ApiCall.apiCall(context) { apiService.addReply("Bearer $token", id, AddCommentRequest(content)) })

    override suspend fun addUpvote(
        token: String,
        id: String
    ): SingleEvent<ResponseState<MessageResponse>> =
        SingleEvent(ApiCall.apiCall(context) { apiService.addUpvote("Bearer $token",id) })

    override suspend fun addDownVote(
        token: String,
        id: String
    ): SingleEvent<ResponseState<MessageResponse>> =
        SingleEvent(ApiCall.apiCall(context) { apiService.addDownVote("Bearer $token",id) })

    override suspend fun removeUpvote(
        token: String,
        id: String
    ): SingleEvent<ResponseState<MessageResponse>> =
        SingleEvent(ApiCall.apiCall(context) { apiService.removeUpvote("Bearer $token", id) })

    override suspend fun removeDownVote(
        token: String,
        id: String
    ): SingleEvent<ResponseState<MessageResponse>> =
        SingleEvent(ApiCall.apiCall(context) { apiService.removeDownVote("Bearer $token", id) })

    override suspend fun sharePost(
        token: String,
        id: String
    ): SingleEvent<ResponseState<MessageResponse>> =
        SingleEvent(ApiCall.apiCall(context) { apiService.sharePost("Bearer $token", id) })

    override suspend fun likePost(
        token: String,
        id: String
    ): SingleEvent<ResponseState<MessageResponse>> =
        SingleEvent(ApiCall.apiCall(context) { apiService.likePost("Bearer $token", id) })

    override suspend fun unLikePost(
        token: String,
        id: String
    ): SingleEvent<ResponseState<MessageResponse>> =
        SingleEvent(ApiCall.apiCall(context) { apiService.unLikePost("Bearer $token", id) })

    override suspend fun uploadPost(
        token: String,
        title: String,
        content: String,
        image: File
    ): SingleEvent<ResponseState<AddPostResponse>> =
        SingleEvent(ApiCall.apiCall(context) {
            val imageKey = uploadRepository.uploadImage(
                token,
                image,
                UploadRepository.PURPOSE_POST
            )
            apiService.uploadPost(
                "Bearer $token",
                CreatePostRequest(title = title, content = content, imageKey = imageKey)
            )
        })

    override suspend fun updatePost(
        token: String,
        id: String,
        title: String,
        content: String,
        image: File?
    ): SingleEvent<ResponseState<MessageResponse>> =
        SingleEvent(ApiCall.apiCall(context) {
            val imageKey = image?.let {
                uploadRepository.uploadImage(token, it, UploadRepository.PURPOSE_POST)
            }
            apiService.updatePost(
                "Bearer $token",
                id,
                UpdatePostRequest(title = title, content = content, imageKey = imageKey)
            )
        })
}

package com.ifishy.api

import com.ifishy.data.model.article.ArticleByIdResponse
import com.ifishy.data.model.article.ArticleResponse
import com.ifishy.data.model.auth.request.LoginRequest
import com.ifishy.data.model.auth.request.SignUpRequest
import com.ifishy.data.model.auth.response.LoginResponse
import com.ifishy.data.model.auth.response.SignUpResponse
import com.ifishy.data.model.bookmark.BookmarkRequest
import com.ifishy.data.model.bookmark.BookmarkResponse
import com.ifishy.data.model.comments.MessageResponse
import com.ifishy.data.model.comments.CommentByIdResponse
import com.ifishy.data.model.comments.CommentsResponse
import com.ifishy.data.model.comments.request.AddCommentRequest
import com.ifishy.data.model.community.request.CreatePostRequest
import com.ifishy.data.model.community.request.UpdatePostRequest
import com.ifishy.data.model.community.response.AddPostResponse
import com.ifishy.data.model.community.response.CommunityDetailResponse
import com.ifishy.data.model.community.response.CommunityResponse
import com.ifishy.data.model.history.ResponseHistory
import com.ifishy.data.model.history.ResponseHistoryById
import com.ifishy.data.model.history.SaveScanHistoryRequest
import com.ifishy.data.model.profile.request.EditProfileRequest
import com.ifishy.data.model.profile.request.UpdatePhotoProfileRequest
import com.ifishy.data.model.profile.response.ProfileResponse
import com.ifishy.data.model.profile.response.UpdatePhotoProfileResponse
import com.ifishy.data.model.upload.CompleteUploadRequest
import com.ifishy.data.model.upload.CompleteUploadResponse
import com.ifishy.data.model.upload.PresignUploadRequest
import com.ifishy.data.model.upload.PresignUploadResponse
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.HTTP
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface ApiService {

    @POST("login")
    suspend fun login(@Body userData: LoginRequest): LoginResponse

    @POST("register")
    suspend fun register(@Body userData: SignUpRequest): SignUpResponse

    @POST("logout")
    suspend fun logout(@Header("Authorization") token: String): MessageResponse

    @DELETE("delete")
    suspend fun deleteAccount(@Header("Authorization") token: String): MessageResponse

    @GET("articles")
    suspend fun getAllArticle(): ArticleResponse

    @GET("articles/{id}")
    suspend fun getArticleById(@Path("id") id: String): ArticleByIdResponse

    @GET("profile/{email}")
    suspend fun getProfile(
        @Header("Authorization") token: String,
        @Path("email") email: String
    ): ProfileResponse

    @GET("community/posts")
    suspend fun getPosts(@Header("Authorization") token: String): CommunityResponse

    @GET("community/posts/{id}")
    suspend fun getPostById(
        @Header("Authorization") token: String,
        @Path("id") id: String
    ): CommunityDetailResponse

    @GET("bookmarks")
    suspend fun getAllBookmark(@Header("Authorization") token: String): BookmarkResponse

    @POST("bookmark")
    suspend fun setBookmark(@Header("Authorization") token: String, @Body item: BookmarkRequest): MessageResponse

    @HTTP(method = "DELETE", hasBody = true, path = "bookmark")
    suspend fun deleteBookmark(@Header("Authorization") token: String, @Body item: BookmarkRequest): MessageResponse

    @PUT("update")
    suspend fun editProfile(@Header("Authorization") token: String, @Body userData: EditProfileRequest): MessageResponse

    @PUT("update-photo-profile")
    suspend fun updateProfile(
        @Header("Authorization") token: String,
        @Body request: UpdatePhotoProfileRequest
    ): UpdatePhotoProfileResponse

    @GET("community/posts/{id}/comments")
    suspend fun getAllComments(
        @Header("Authorization") token: String,
        @Path("id") postId: String
    ): CommentsResponse

    @GET("community/comments/{id}")
    suspend fun getCommentById(
        @Header("Authorization") token: String,
        @Path("id") commentsId: String
    ): CommentByIdResponse

    @POST("community/posts/{id}/comments")
    suspend fun addComments(
        @Header("Authorization") token: String,
        @Path("id") postId: String,
        @Body content: AddCommentRequest
    ): MessageResponse

    @POST("comments/{id}/reply")
    suspend fun addReply(
        @Header("Authorization") token: String,
        @Path("id") commentId: String,
        @Body content: AddCommentRequest
    ): MessageResponse

    @POST("community/posts/{id}/upvote")
    suspend fun addUpvote(
        @Header("Authorization") token: String,
        @Path("id") postId: String
    ): MessageResponse

    @POST("community/posts/{id}/downvote")
    suspend fun addDownVote(
        @Header("Authorization") token: String,
        @Path("id") postId: String
    ): MessageResponse

    @POST("community/posts/{id}/share")
    suspend fun sharePost(
        @Header("Authorization") token: String,
        @Path("id") postId: String
    ): MessageResponse

    @DELETE("community/posts/{id}/upvote")
    suspend fun removeUpvote(
        @Header("Authorization") token: String,
        @Path("id") postId: String
    ): MessageResponse

    @DELETE("community/posts/{id}/downvote")
    suspend fun removeDownVote(
        @Header("Authorization") token: String,
        @Path("id") postId: String
    ): MessageResponse

    @POST("comments/{id}/like")
    suspend fun likePost(
        @Header("Authorization") token: String,
        @Path("id") commentId: String
    ): MessageResponse

    @DELETE("comments/{id}/like")
    suspend fun unLikePost(
        @Header("Authorization") token: String,
        @Path("id") commentId: String
    ): MessageResponse

    @POST("community/posts")
    suspend fun uploadPost(
        @Header("Authorization") token: String,
        @Body request: CreatePostRequest
    ): AddPostResponse

    @PUT("community/posts/{id}")
    suspend fun updatePost(
        @Header("Authorization") token: String,
        @Path("id") postId: String,
        @Body request: UpdatePostRequest
    ): MessageResponse

    @POST("uploads/presign")
    suspend fun presignUpload(
        @Header("Authorization") token: String,
        @Body request: PresignUploadRequest
    ): PresignUploadResponse

    @POST("uploads/complete")
    suspend fun completeUpload(
        @Header("Authorization") token: String,
        @Body request: CompleteUploadRequest
    ): CompleteUploadResponse

    @POST("scan-history")
    suspend fun saveScanHistory(
        @Header("Authorization") token: String,
        @Body request: SaveScanHistoryRequest
    ): ResponseHistory

    @GET("scan-history/{id}")
    suspend fun getScanHistory(
        @Header("Authorization") token: String,
        @Path("id") userId: String
    ): ResponseHistoryById
}

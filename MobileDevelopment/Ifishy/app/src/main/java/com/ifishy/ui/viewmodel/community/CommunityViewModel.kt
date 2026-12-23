package com.ifishy.ui.viewmodel.community

import android.net.Uri
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ifishy.data.model.comments.MessageResponse
import com.ifishy.data.model.comments.CommentByIdResponse
import com.ifishy.data.model.comments.CommentsResponse
import com.ifishy.data.model.community.response.AddPostResponse
import com.ifishy.data.model.community.response.CommunityDetailResponse
import com.ifishy.data.model.community.response.CommunityResponse
import com.ifishy.data.repository.community.CommunityRepository
import com.ifishy.utils.ResponseState
import com.ifishy.utils.SingleEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject
import javax.inject.Named

@HiltViewModel
class CommunityViewModel @Inject constructor(@Named ("CommunityRepository") private val communityRepository: CommunityRepository) : ViewModel() {

    val posts: MutableLiveData<ResponseState<CommunityResponse>> = MutableLiveData()
    val postById: MutableLiveData<ResponseState<CommunityDetailResponse>> = MutableLiveData()
    val comments: MutableLiveData<ResponseState<CommentsResponse>> = MutableLiveData()
    val commentById: MutableLiveData<ResponseState<CommentByIdResponse>> = MutableLiveData()
    val addComment: MutableLiveData<SingleEvent<ResponseState<MessageResponse>>> = MutableLiveData()
    val addReply: MutableLiveData<SingleEvent<ResponseState<MessageResponse>>> = MutableLiveData()
    val addUpvote: MutableLiveData<SingleEvent<ResponseState<MessageResponse>>> = MutableLiveData()
    val addDownVote: MutableLiveData<SingleEvent<ResponseState<MessageResponse>>> = MutableLiveData()
    val removeUpvote: MutableLiveData<SingleEvent<ResponseState<MessageResponse>>> = MutableLiveData()
    val removeDownVote: MutableLiveData<SingleEvent<ResponseState<MessageResponse>>> = MutableLiveData()
    val sharePost: MutableLiveData<SingleEvent<ResponseState<MessageResponse>>> = MutableLiveData()
    val likePost: MutableLiveData<SingleEvent<ResponseState<MessageResponse>>> = MutableLiveData()
    val unLikePost: MutableLiveData<SingleEvent<ResponseState<MessageResponse>>> = MutableLiveData()
    var imagePost: Uri?=null
    val uploadPost: MutableLiveData<SingleEvent<ResponseState<AddPostResponse>>> = MutableLiveData()
    val updatePost: MutableLiveData<SingleEvent<ResponseState<MessageResponse>>> = MutableLiveData()

    fun getCommentById(token: String,id: String){
        viewModelScope.launch {
            commentById.value = ResponseState.Loading

            val response = communityRepository.getCommentById(token,id)
            commentById.postValue(response)
        }
    }

    fun getAllPosts(token: String) {
        viewModelScope.launch {
            posts.value = ResponseState.Loading

            val response = communityRepository.getAllPosts(token)
            posts.postValue(response)

        }
    }

    fun getPostById(token: String,id:String){
        viewModelScope.launch {
            postById.value = ResponseState.Loading

            val response = communityRepository.getPostById(token,id)
            postById.postValue(response)
        }
    }

    fun getAllComments(token: String,id: String){
        viewModelScope.launch {
            comments.value = ResponseState.Loading

            val response = communityRepository.getAllComments(token,id)
            comments.postValue(response)
        }
    }

    fun addComments(token: String,id: String,content:String){
        viewModelScope.launch {
            addComment.value = SingleEvent(ResponseState.Loading)

            val response = communityRepository.addComment(token,id,content)
            addComment.postValue(response)
        }
    }

    fun addReply(token: String,id: String,content: String){
        viewModelScope.launch {
            addReply.value = SingleEvent(ResponseState.Loading)

            val response = communityRepository.addReply(token,id,content)
            addReply.postValue(response)
        }
    }

    fun addUpvote(token: String,id: String){
        viewModelScope.launch {
            addUpvote.value = SingleEvent(ResponseState.Loading)

            val response = communityRepository.addUpvote(token,id)
            addUpvote.postValue(response)
        }
    }

    fun addDownVote(token: String,id: String){
        viewModelScope.launch {
            addDownVote.value = SingleEvent(ResponseState.Loading)

            val response = communityRepository.addDownVote(token,id)
            addDownVote.postValue(response)
        }
    }

    fun removeUpvote(token: String,id: String){
        viewModelScope.launch {
            removeUpvote.value = SingleEvent(ResponseState.Loading)

            val response = communityRepository.removeUpvote(token,id)
            removeUpvote.postValue(response)
        }
    }

    fun removeDownVote(token: String,id: String){
        viewModelScope.launch {
            removeDownVote.value = SingleEvent(ResponseState.Loading)

            val response = communityRepository.removeDownVote(token,id)
            removeDownVote.postValue(response)
        }
    }

    fun sharePost(token: String,id: String){
        viewModelScope.launch {
            sharePost.value = SingleEvent(ResponseState.Loading)

            val response = communityRepository.sharePost(token,id)
            sharePost.postValue(response)
        }
    }

    fun likePost(token: String,id: String){
        viewModelScope.launch {
            likePost.value = SingleEvent(ResponseState.Loading)

            val response = communityRepository.likePost(token,id)
            likePost.postValue(response)
        }
    }

    fun unLikePost(token: String,id: String){
        viewModelScope.launch {
            unLikePost.value = SingleEvent(ResponseState.Loading)

            val response = communityRepository.unLikePost(token,id)
            unLikePost.postValue(response)
        }
    }

    fun uploadPost(token: String, title: String, content: String, image: File){
        viewModelScope.launch {
            uploadPost.value = SingleEvent(ResponseState.Loading)

            val response = communityRepository.uploadPost(token, title, content, image)
            uploadPost.postValue(response)
        }
    }

    fun updatePost(token: String, id: String, title: String, content: String, image: File?) {
        viewModelScope.launch {
            updatePost.value = SingleEvent(ResponseState.Loading)

            val response = communityRepository.updatePost(token, id, title, content, image)
            updatePost.postValue(response)
        }
    }
}
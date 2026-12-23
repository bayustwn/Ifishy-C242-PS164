package com.ifishy.data.repository.article

import android.app.Application
import com.ifishy.api.ApiService
import com.ifishy.data.model.article.ArticleByIdResponse
import com.ifishy.data.model.article.ArticleResponse
import com.ifishy.utils.ApiCall
import com.ifishy.utils.ResponseState
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

interface ArticleRepository {
    suspend fun getAllArticle(): ResponseState<ArticleResponse>
    suspend fun getArticleById(id:String):ResponseState<ArticleByIdResponse>
}

class ArticleRepositoryImpl @Inject constructor(private val apiService: ApiService,@ApplicationContext private val context: Application) : ArticleRepository {
    override suspend fun getAllArticle(): ResponseState<ArticleResponse> =
        ApiCall.apiCall(context) { apiService.getAllArticle() }

    override suspend fun getArticleById(id: String): ResponseState<ArticleByIdResponse> =
        ApiCall.apiCall(context) { apiService.getArticleById(id) }

}

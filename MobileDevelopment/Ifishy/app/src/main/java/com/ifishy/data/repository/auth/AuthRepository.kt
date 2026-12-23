package com.ifishy.data.repository.auth

import android.app.Application
import com.ifishy.api.ApiService
import com.ifishy.data.model.auth.request.LoginRequest
import com.ifishy.data.model.auth.request.SignUpRequest
import com.ifishy.data.model.auth.response.LoginResponse
import com.ifishy.data.model.auth.response.SignUpResponse
import com.ifishy.utils.ApiCall
import com.ifishy.utils.ResponseState
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import javax.inject.Inject

interface AuthRepository {
    fun login(userData: LoginRequest): Flow<ResponseState<LoginResponse>>
    fun signUp(userData: SignUpRequest): Flow<ResponseState<SignUpResponse>>
}

class AuthRepositoryImpl @Inject constructor(
    private val apiService: ApiService,
    @ApplicationContext private val context: Application
) : AuthRepository {

    override fun login(userData: LoginRequest): Flow<ResponseState<LoginResponse>> = flow {
        emit(ResponseState.Loading)
        emit(ApiCall.apiCall(context) { apiService.login(userData) })
    }.flowOn(Dispatchers.IO)

    override fun signUp(userData: SignUpRequest): Flow<ResponseState<SignUpResponse>> = flow {
        emit(ResponseState.Loading)
        emit(ApiCall.apiCall(context) { apiService.register(userData) })
    }.flowOn(Dispatchers.IO)
}

package com.ifishy.data.preference

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class PreferenceViewModel @Inject constructor(private val userPreferences: UserPreferences): ViewModel() {

    val token: LiveData<String> = userPreferences.readToken().asLiveData()
    val isAlreadyLogin: LiveData<Boolean> = userPreferences.alreadyLogin().asLiveData()
    val email: LiveData<String> = userPreferences.getUserEmail().asLiveData()
    val theme: LiveData<Boolean?> = userPreferences.getTheme().asLiveData()

    suspend fun saveToken(token:String,email: String){
        userPreferences.saveToken(token,email)
    }

    suspend fun saveTheme(isDark: Boolean) {
        userPreferences.saveTheme(isDark)
    }

    suspend fun clearSession(){
        userPreferences.clearSession()
    }

}
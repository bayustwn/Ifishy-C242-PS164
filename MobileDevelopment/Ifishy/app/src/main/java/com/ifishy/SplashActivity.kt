package com.ifishy

import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.core.splashscreen.SplashScreen
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.ifishy.data.preference.PreferenceViewModel
import com.ifishy.ui.activity.main.MainActivity
import com.ifishy.ui.activity.onboarding.OnBoardingActivity
import com.ifishy.ui.activity.opening.OpeningActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@AndroidEntryPoint
class SplashActivity : AppCompatActivity() {

    private val preferencesViewModel by viewModels<PreferenceViewModel>()
    private lateinit var splash: SplashScreen

    private var token: String? = null
    private var alreadyLogin: Boolean? = null
    private var redirectScheduled = false
    private var redirected = false

    private fun isDarkMode(): Boolean {
        val nightModeFlags = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return nightModeFlags == Configuration.UI_MODE_NIGHT_YES
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splash = installSplashScreen()
        }
        super.onCreate(savedInstanceState)

        if (AppCompatDelegate.getApplicationLocales().isEmpty) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("in"))
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splash.setKeepOnScreenCondition { !redirected }
        }

        var savedDefaultTheme = false
        preferencesViewModel.theme.observe(this) { isDark ->
            if (isDark != null) {
                AppCompatDelegate.setDefaultNightMode(
                    if (isDark) AppCompatDelegate.MODE_NIGHT_YES
                    else AppCompatDelegate.MODE_NIGHT_NO
                )
            } else if (!savedDefaultTheme) {
                savedDefaultTheme = true
                lifecycleScope.launch {
                    preferencesViewModel.saveTheme(isDarkMode())
                }
            }
        }

        preferencesViewModel.token.observe(this) { currentToken ->
            token = currentToken
            scheduleRedirect()
        }

        preferencesViewModel.isAlreadyLogin.observe(this) { isAlreadyLogin ->
            alreadyLogin = isAlreadyLogin
            scheduleRedirect()
        }
    }

    private fun scheduleRedirect() {
        if (redirectScheduled) return
        val currentToken = token ?: return
        val isAlreadyLogin = alreadyLogin ?: return
        redirectScheduled = true
        lifecycleScope.launch {
            delay(500)
            val destination = when {
                currentToken.isNotEmpty() -> MainActivity::class.java
                isAlreadyLogin -> OpeningActivity::class.java
                else -> OnBoardingActivity::class.java
            }
            redirected = true
            startActivity(Intent(this@SplashActivity, destination))
            finish()
        }
    }
}

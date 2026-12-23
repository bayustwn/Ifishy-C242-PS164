package com.ifishy.ui.activity.setting

import android.app.ActivityOptions
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.Window
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.lifecycleScope
import com.ifishy.R
import com.ifishy.data.preference.PreferenceViewModel
import com.ifishy.databinding.ActivitySettingBinding
import com.ifishy.ui.activity.auth.LoginActivity
import com.ifishy.ui.activity.faq.FrequentlyAskMenu
import com.ifishy.ui.viewmodel.auth.AuthViewModel
import com.ifishy.utils.Dialog
import com.ifishy.utils.Language
import com.ifishy.utils.ResponseState
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch


@AndroidEntryPoint
class SettingActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingBinding
    private val preferenceViewModel: PreferenceViewModel by viewModels()
    private val authViewModel: AuthViewModel by viewModels()
    private var currentToken: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        binding = ActivitySettingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.back.setOnClickListener {
            finish()
        }

        binding.settingsLogout.setOnClickListener {
            logout()
        }

        binding.deleteAccount.setOnClickListener {
            confirmDeleteAccount()
        }

        binding.expandButton.setOnClickListener {
            val intent = Intent(this, FrequentlyAskMenu::class.java)
            startActivity(intent)
        }

        binding.faq.setOnClickListener {
            val intent = Intent(this, FrequentlyAskMenu::class.java)
            startActivity(intent)
        }

        val showLanguageDialog = { showLanguageDialog() }
        binding.languageLabel.setOnClickListener { showLanguageDialog() }
        binding.languageValue.setOnClickListener { showLanguageDialog() }
        updateLanguageLabel()


        preferenceViewModel.token.observe(this) { token ->
            currentToken = token
        }

        preferenceViewModel.theme.observe(this) { isDark ->
            if (isDark != null && binding.switchNight.isChecked != isDark) {
                binding.switchNight.isChecked = isDark
            }
        }

        authViewModel.deleteAccountResponse.observe(this) { event ->
            event.getContentIfNotHandled()?.let { state ->
                when (state) {
                    is ResponseState.Loading -> binding.deleteAccount.isEnabled = false
                    is ResponseState.Success -> {
                        lifecycleScope.launch {
                            preferenceViewModel.clearSession()
                            navigateToLogin()
                        }
                    }
                    is ResponseState.Error -> {
                        binding.deleteAccount.isEnabled = true
                        Dialog.messageDialog(
                            supportFragmentManager,
                            getString(R.string.delete_account_failed),
                            state.message
                        )
                    }
                }
            }
        }

        binding.switchNight.setOnCheckedChangeListener { _, isChecked ->
            setTheme(isChecked)
        }
    }

    private fun setTheme(isDark: Boolean) {
        lifecycleScope.launch {
            preferenceViewModel.saveTheme(isDark)
            AppCompatDelegate.setDefaultNightMode(
                if (isDark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
            )
        }
    }

    private fun isEnglish(): Boolean {
        return AppCompatDelegate.getApplicationLocales()
            .toLanguageTags()
            .lowercase()
            .startsWith("en")
    }

    private fun updateLanguageLabel() {
        binding.languageValue.text = if (isEnglish()) "English" else "Indonesia"
    }

    private fun showLanguageDialog() {
        val options = arrayOf("Bahasa Indonesia", "English")
        val selected = if (isEnglish()) 1 else 0
        AlertDialog.Builder(this)
            .setTitle(R.string.language)
            .setSingleChoiceItems(options, selected) { dialog, which ->
                dialog.dismiss()
                val languageTag = if (which == 1) "en" else "in"
                AppCompatDelegate.setApplicationLocales(
                    LocaleListCompat.forLanguageTags(languageTag)
                )
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun logout() {
        Dialog.confirmDialog(
            supportFragmentManager, getString(R.string.are_you_sure),
            getString(R.string.want_to_logout)
        ) {
            val token = currentToken
            lifecycleScope.launch {
                if (token.isNotBlank()) {
                    authViewModel.logout(token)
                }
                preferenceViewModel.clearSession()
                navigateToLogin()
            }
        }
    }

    private fun confirmDeleteAccount() {
        Dialog.confirmDialog(
            supportFragmentManager,
            getString(R.string.delete_account_confirm_title),
            getString(R.string.delete_account_confirm_desc)
        ) {
            authViewModel.deleteAccount(currentToken)
        }
    }

    private fun navigateToLogin() {
        startActivity(
            Intent(this, LoginActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
        finish()
    }

}

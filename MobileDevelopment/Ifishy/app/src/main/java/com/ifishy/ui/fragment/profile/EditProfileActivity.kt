package com.ifishy.ui.fragment.profile

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Patterns
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.bumptech.glide.Glide
import com.ifishy.R
import com.ifishy.data.model.profile.request.EditProfileRequest
import com.ifishy.data.preference.PreferenceViewModel
import com.ifishy.databinding.ActivityEditProfileBinding
import com.ifishy.ui.activity.auth.LoginActivity
import com.ifishy.ui.activity.main.MainActivity
import com.ifishy.ui.viewmodel.auth.AuthViewModel
import com.ifishy.ui.viewmodel.profile.ProfileViewModel
import com.ifishy.utils.Dialog
import com.ifishy.utils.ImageProcessing
import com.ifishy.utils.ResponseState
import com.yalantis.ucrop.UCrop
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@AndroidEntryPoint
class EditProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEditProfileBinding
    private val profileViewModel: ProfileViewModel by viewModels()
    private val preferenceViewModel: PreferenceViewModel by viewModels()
    private val authViewModel: AuthViewModel by viewModels()
    private var email: String? = null
    private var currentToken: String = ""
    private var profileRequested = false
    private var pendingEmail: String? = null
    private var pendingEditRequest: EditProfileRequest? = null

    private val lauchPicker = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            binding.ppOverlay.isEnabled = true
            profileViewModel.imageProfile = uri
            binding.pp.setImageURI(uri)
        } else {
            binding.ppOverlay.isEnabled = true
            Toast.makeText(this@EditProfileActivity, R.string.no_image_selected, Toast.LENGTH_SHORT)
                .show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        supportActionBar?.hide()
        binding = ActivityEditProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        profileViewModel.imageProfile?.let {
            binding.pp.setImageURI(it)
        }

        setupObservers()

        binding.back.setOnClickListener {
            finish()
        }

        binding.oldPassword.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {}
            override fun onTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {}
            override fun afterTextChanged(pass: Editable?) {

                val password = pass.toString()

                if (password.isNotEmpty() && password.length < 6){
                    binding.oldPasswordContainer.error = getString(R.string.password_kurang_dari_6_karakter)
                    binding.oldPassword.error =
                        getString(R.string.password_kurang_dari_6_karakter)
                }else{
                    binding.oldPassword.error =null
                    binding.oldPasswordContainer.error = null
                }

            }

        })

        binding.newPassword.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {}
            override fun onTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {}
            override fun afterTextChanged(pass: Editable?) {

                val password = pass.toString()

                if (password.isNotEmpty() && password.length < 6){
                    binding.newPasswordContainer.error = getString(R.string.password_kurang_dari_6_karakter)
                    binding.newPassword.error =
                        getString(R.string.password_kurang_dari_6_karakter)
                }else{
                    binding.newPassword.error =null
                    binding.newPasswordContainer.error = null
                }

            }

        })

        binding.email.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {}
            override fun onTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {}
            override fun afterTextChanged(email: Editable?) {

                val emails = email.toString()

                if (emails.isNotEmpty() && !Patterns.EMAIL_ADDRESS.matcher(emails).matches()) {
                    binding.email.error = getString(R.string.email_tidak_valid)
                } else {
                    binding.email.error = null
                }

            }

        })

        binding.ppOverlay.setOnClickListener {
            binding.ppOverlay.isEnabled = false
            lauchPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }

        binding.update.setOnClickListener {
            if (currentToken.isBlank()) return@setOnClickListener
            if (!isValid()) return@setOnClickListener

            val request = EditProfileRequest(
                email = binding.email.text.toString(),
                username = binding.username.text.toString(),
                password = binding.oldPassword.text.toString(),
                newPassword = binding.newPassword.text.toString()
            )
            if (profileViewModel.imageProfile != null) {
                pendingEditRequest = request
                isLoading(true)
                updatePhoto(currentToken)
            } else {
                editProfile(currentToken, request)
            }
        }

    }

    private fun setupObservers() {
        preferenceViewModel.token.observe(this) { token ->
            currentToken = token
            loadProfileIfReady()
        }

        preferenceViewModel.email.observe(this) { email ->
            this.email = email
            loadProfileIfReady()
        }

        profileViewModel.profile.observe(this) { response ->
            when (response) {
                is ResponseState.Loading -> {}
                is ResponseState.Success -> {
                    Glide.with(this)
                        .load(response.data.profile?.profilePhoto)
                        .placeholder(R.drawable.user_placeholder)
                        .error(R.drawable.user_placeholder)
                        .into(binding.pp)
                    binding.username.text = Editable.Factory.getInstance()
                        .newEditable(response.data.profile?.username)
                    binding.email.text =
                        Editable.Factory.getInstance().newEditable(response.data.profile?.email)
                }

                is ResponseState.Error -> {
                    Toast.makeText(
                        this,
                        getString(R.string.load_profile_error), Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

        profileViewModel.updatePhoto.observe(this) { event ->
            event.getContentIfNotHandled()?.let { response ->
                when (response) {
                    is ResponseState.Loading -> isLoading(true)
                    is ResponseState.Success -> {
                        val request = pendingEditRequest
                        pendingEditRequest = null
                        if (request != null) {
                            editProfile(currentToken, request)
                        } else {
                            isLoading(false)
                        }
                    }
                    is ResponseState.Error -> {
                        pendingEditRequest = null
                        isLoading(false)
                        Toast.makeText(this,
                            getString(R.string.upload_photo_failed), Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        profileViewModel.editProfile.observe(this) { event ->
            event.getContentIfNotHandled()?.let { response ->
                when (response) {
                    is ResponseState.Loading -> {
                        isLoading(true)
                    }

                    is ResponseState.Success -> {
                        isLoading(false)
                        Dialog.messageDialog(
                            supportFragmentManager,
                            getString(R.string.edit_profile_success),
                            getString(R.string.your_profile_updated)
                        ) {
                            if (pendingEmail != email) {
                                lifecycleScope.launch {
                                    authViewModel.logout(currentToken)
                                    preferenceViewModel.clearSession()
                                    startActivity(
                                        Intent(this@EditProfileActivity, LoginActivity::class.java)
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                                    )
                                    finish()
                                }
                            } else {
                                startActivity(
                                    Intent(this@EditProfileActivity, MainActivity::class.java)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                                )
                                finish()
                            }
                        }
                    }

                    is ResponseState.Error -> {
                        isLoading(false)
                        Dialog.messageDialog(
                            supportFragmentManager,
                            getString(R.string.edit_profile_error), response.message
                        )
                    }
                }
            }
        }
    }

    private fun loadProfileIfReady() {
        if (profileRequested) return
        val currentEmail = email
        if (currentToken.isBlank() || currentEmail.isNullOrBlank()) return
        profileRequested = true
        profileViewModel.getProfile(currentToken, currentEmail)
    }

    private fun isValid(): Boolean {
        val email = binding.email.text.toString()
        val username = binding.username.text.toString()
        val oldPassword = binding.oldPassword.text.toString()
        val newPassword = binding.newPassword.text.toString()

        if (email.isEmpty() || username.isEmpty()) {
            Dialog.messageDialog(supportFragmentManager,getString(R.string.edit_profile_error),getString(R.string.form_empty))
            return false
        }

        if (binding.email.error != null) {
            Dialog.messageDialog(supportFragmentManager,getString(R.string.edit_profile_error),getString(R.string.email_tidak_valid))
            return false
        }

        if ((oldPassword.isNotEmpty() || newPassword.isNotEmpty()) && (oldPassword.isEmpty() || newPassword.isEmpty())) {
            Dialog.messageDialog(supportFragmentManager,getString(R.string.edit_profile_error),getString(R.string.form_empty))
            return false
        }

        if (binding.oldPassword.error != null || binding.newPassword.error != null) {
            Dialog.messageDialog(supportFragmentManager,getString(R.string.edit_profile_error),getString(R.string.password_kurang_dari_6_karakter))
            return false
        }

        return true
    }

    private fun isLoading(loading: Boolean) {
        if (loading) {
            binding.loadingUpdate.visibility = View.VISIBLE
            binding.update.setImageDrawable(null)
            binding.update.isEnabled = false
        } else {
            binding.loadingUpdate.visibility = View.GONE
            binding.update.setImageResource(R.drawable.send)
            binding.update.isEnabled = true
        }
    }

    private fun updatePhoto(token: String) {
        val imageUri = profileViewModel.imageProfile
        if (imageUri == null) {
            pendingEditRequest = null
            isLoading(false)
            return
        }
        lifecycleScope.launch {
            val file = withContext(Dispatchers.IO) {
                ImageProcessing.prepareImage(
                    applicationContext,
                    imageUri,
                    File(cacheDir, "profile_img_temp"),
                    quality = 85,
                    maxDimension = 1024
                )
            }
            if (file == null) {
                showPhotoUploadFailure()
                return@launch
            }
            profileViewModel.updatePhoto(token, file)
        }
    }

    private fun showPhotoUploadFailure() {
        pendingEditRequest = null
        isLoading(false)
        Toast.makeText(
            this,
            getString(R.string.upload_photo_failed),
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun editProfile(token: String, userData: EditProfileRequest) {
        pendingEmail = userData.email
        profileViewModel.editProfile(token, userData)
    }

}
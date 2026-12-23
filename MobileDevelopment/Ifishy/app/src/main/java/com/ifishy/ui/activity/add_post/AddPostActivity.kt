package com.ifishy.ui.activity.add_post

import android.app.Activity
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.ifishy.R
import com.ifishy.data.preference.PreferenceViewModel
import com.ifishy.databinding.ActivityAddPostBinding
import com.ifishy.ui.viewmodel.community.CommunityViewModel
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
class AddPostActivity : AppCompatActivity(), View.OnClickListener {

    private lateinit var binding: ActivityAddPostBinding
    private val communityViewModel: CommunityViewModel by viewModels()
    private val preferenceViewModel: PreferenceViewModel by viewModels()
    private var token: String = ""
    private var editPostId: String? = null
    private var initialTitle: String = ""
    private var initialContent: String = ""
    private var existingImageUrl: String? = null

    private val isEditMode: Boolean
        get() = editPostId != null

    private val launchPicker = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ){ uri->
        binding.cover.isEnabled = true
        binding.send.isEnabled = true
        if(uri !=null){
            communityViewModel.imagePost = uri
            binding.cover.setImageURI(uri)
        }else{
            Toast.makeText(applicationContext,
                getString(R.string.no_image_selected),Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        binding = ActivityAddPostBinding.inflate(layoutInflater)
        setContentView(binding.root)

        editPostId = intent.getStringExtra(EXTRA_POST_ID)
        initialTitle = intent.getStringExtra(EXTRA_TITLE).orEmpty()
        initialContent = intent.getStringExtra(EXTRA_CONTENT).orEmpty()
        existingImageUrl = intent.getStringExtra(EXTRA_IMAGE_URL)

        preferenceViewModel.token.observe(this@AddPostActivity){ value->
            token = value.orEmpty()
        }

        communityViewModel.uploadPost.observe(this@AddPostActivity){ event->
            event.getContentIfNotHandled()?.let { response->
                when(response){
                    is ResponseState.Loading -> {
                        isLoading(true)
                    }
                    is ResponseState.Success -> {
                        isLoading(false)
                        Dialog.messageDialog(
                            supportFragmentManager,
                            "Success Upload",
                            response.data?.message ?: getString(R.string.upload_success)
                        ) {
                            finish()
                        }
                    }
                    is ResponseState.Error -> {
                        isLoading(false)
                        binding.send.isEnabled = true
                        Dialog.messageDialog(supportFragmentManager,
                            getString(R.string.error_upload),response.message)
                    }
                }
            }
        }

        communityViewModel.updatePost.observe(this@AddPostActivity) { event ->
            event.getContentIfNotHandled()?.let { response ->
                when (response) {
                    is ResponseState.Loading -> {
                        isLoading(true)
                    }
                    is ResponseState.Success -> {
                        isLoading(false)
                        Dialog.messageDialog(
                            supportFragmentManager,
                            getString(R.string.edit_post_title),
                            response.data.message ?: getString(R.string.edit_post_success)
                        ) {
                            setResult(Activity.RESULT_OK)
                            finish()
                        }
                    }
                    is ResponseState.Error -> {
                        isLoading(false)
                        binding.send.isEnabled = true
                        Dialog.messageDialog(
                            supportFragmentManager,
                            getString(R.string.edit_post_failed),
                            response.message
                        )
                    }
                }
            }
        }

        binding.cover.apply {
            this.setImageURI(communityViewModel.imagePost)
            this.setOnClickListener(this@AddPostActivity)
        }
        if (isEditMode) {
            binding.title.setText(initialTitle)
            binding.content.setText(initialContent)
            if (communityViewModel.imagePost == null) {
                existingImageUrl?.takeIf { it.isNotBlank() }?.let { url ->
                    Glide.with(this@AddPostActivity)
                        .load(url)
                        .placeholder(R.drawable.upload_placeholder)
                        .into(binding.cover)
                }
            }
        }
        binding.send.setOnClickListener(this)
        binding.back.setOnClickListener(this)

    }

    private fun isLoading(loading: Boolean){
        if (loading){
            binding.loading.visibility = View.VISIBLE
            binding.send.setImageDrawable(null)
            binding.cover.isEnabled = false
        }else{
            binding.loading.visibility = View.GONE
            binding.send.setImageResource(R.drawable.send)
            binding.cover.isEnabled = true
        }
    }

    private fun upload(token: String){
        val title = binding.title.text.toString()
        val content = binding.content.text.toString()
        val imageUri = communityViewModel.imagePost ?: return showUploadFailure()
        lifecycleScope.launch {
            val file = withContext(Dispatchers.IO) {
                ImageProcessing.prepareImage(
                    applicationContext,
                    imageUri,
                    File(cacheDir, "post_img_temp"),
                    quality = 85,
                    maxDimension = 1600
                )
            }
            if (file == null) {
                showUploadFailure()
                return@launch
            }
            communityViewModel.uploadPost(token, title, content, file)
        }
    }

    private fun update(token: String) {
        val postId = editPostId ?: return
        val title = binding.title.text.toString().trim()
        val content = binding.content.text.toString().trim()
        val imageUri = communityViewModel.imagePost
        if (imageUri == null) {
            communityViewModel.updatePost(token, postId, title, content, null)
            return
        }
        lifecycleScope.launch {
            val file = withContext(Dispatchers.IO) {
                ImageProcessing.prepareImage(
                    applicationContext,
                    imageUri,
                    File(cacheDir, "post_img_temp"),
                    quality = 85,
                    maxDimension = 1600
                )
            }
            if (file == null) {
                showUploadFailure()
                return@launch
            }
            communityViewModel.updatePost(token, postId, title, content, file)
        }
    }

    private fun showUploadFailure() {
        binding.send.isEnabled = true
        Dialog.messageDialog(
            supportFragmentManager,
            getString(if (isEditMode) R.string.edit_post_failed else R.string.error_upload),
            getString(R.string.no_image_selected)
        )
    }

    private fun isFormNotEmpty(): Boolean{
        return binding.title.text.isNotEmpty() && binding.content.text.isNotEmpty() && communityViewModel.imagePost != null
    }

    private fun isEditFormValid(): Boolean =
        isEditPostFormValid(binding.title.text.toString(), binding.content.text.toString())

    private fun isEmpty():Boolean{
        return binding.title.text.trim().isNotEmpty() || binding.content.text.trim().isNotEmpty() || communityViewModel.imagePost != null
    }

    override fun onClick(v: View?) {
        when(v){
            binding.cover->{
                binding.cover.isEnabled = false
                launchPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
            binding.send->{
                binding.send.isEnabled = false
                if (isEditMode) {
                    if (isEditFormValid() && token.isNotEmpty()) {
                        update(token)
                    } else {
                        binding.send.isEnabled = true
                        if (!isEditFormValid()) {
                            Dialog.messageDialog(supportFragmentManager,getString(R.string.error_upload),
                                getString(R.string.form_empty))
                        }
                    }
                } else if (isFormNotEmpty() && token.isNotEmpty()){
                    upload(token)
                }else{
                    binding.send.isEnabled = true
                    if (!isFormNotEmpty()){
                        Dialog.messageDialog(supportFragmentManager,getString(R.string.error_upload),
                            getString(R.string.form_empty))
                    }
                }
            }
            binding.back->{
                if (isEditMode) {
                    if (hasUnsavedPostEdit(
                            binding.title.text.toString(),
                            binding.content.text.toString(),
                            initialTitle,
                            initialContent,
                            communityViewModel.imagePost != null
                        )
                    ) {
                        Dialog.confirmDialog(supportFragmentManager,
                            getString(R.string.are_you_sure), getString(R.string.post_not_save)){
                            finish()
                        }
                    } else {
                        finish()
                    }
                } else if (isEmpty()){
                    Dialog.confirmDialog(supportFragmentManager,
                        getString(R.string.are_you_sure), getString(R.string.post_not_save)){
                        finish()
                    }
                }else{
                    finish()
                }
            }
        }
    }

    companion object {
        const val EXTRA_POST_ID = "EDIT_POST_ID"
        const val EXTRA_TITLE = "EDIT_POST_TITLE"
        const val EXTRA_CONTENT = "EDIT_POST_CONTENT"
        const val EXTRA_IMAGE_URL = "EDIT_POST_IMAGE_URL"
    }
}

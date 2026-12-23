package com.ifishy.ui.activity.detail_post

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.Window
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.bumptech.glide.Glide
import com.ifishy.R
import com.ifishy.data.model.bookmark.BookmarkRequest
import com.ifishy.data.preference.PreferenceViewModel
import com.ifishy.databinding.ActivityDetailPostBinding
import com.ifishy.ui.activity.add_post.AddPostActivity
import com.ifishy.ui.fragment.community.CommentsModalFragment
import com.ifishy.ui.viewmodel.BookmarkViewModel
import com.ifishy.ui.viewmodel.community.CommunityViewModel
import com.ifishy.ui.viewmodel.profile.ProfileViewModel
import com.ifishy.utils.Date
import com.ifishy.utils.ResponseState
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class DetailPostActivity : AppCompatActivity(), View.OnClickListener {

    private lateinit var binding:ActivityDetailPostBinding
    private val communityViewModel : CommunityViewModel by viewModels()
    private val preferencesViewModel: PreferenceViewModel by viewModels()
    private val bookmarkViewModel: BookmarkViewModel by viewModels()
    private val profileViewModel: ProfileViewModel by viewModels()
    private var id:String?=null
    private var token: String? = null
    private var email: String? = null
    private var postTitle: String? = null
    private var postContent: String? = null
    private var postImageUrl: String? = null
    private var postUserId: String? = null
    private var currentUserId: String? = null
    private var bookmarkCallback: ((Boolean) -> Unit)? = null

    private val editPostLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val currentToken = token
            val currentId = id
            if (currentToken != null && currentId != null) {
                getDetail(currentToken, currentId)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        binding = ActivityDetailPostBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.back.setOnClickListener(this)
        binding.comments.setOnClickListener(this)
        binding.editPost.setOnClickListener(this)
        binding.shareButton.setOnClickListener {
            val currentToken = token ?: return@setOnClickListener
            val currentId = id ?: return@setOnClickListener
            if (postTitle == null) return@setOnClickListener
            communityViewModel.sharePost(currentToken, currentId)
        }

        id = intent.getStringExtra(POST_ID)

        communityViewModel.postById.observe(this@DetailPostActivity){response->
            when(response){
                is ResponseState.Loading -> {
                    postUserId = null
                    updateEditVisibility()
                    isLoading(true)
                }
                is ResponseState.Success -> {
                    binding.error.visibility = View.GONE
                    postTitle = response.data.post.title
                    postContent = response.data.post.content
                    postImageUrl = response.data.post.imageUrl
                    postUserId = response.data.post.userId
                    updateEditVisibility()
                    isLoading(false)
                    binding.apply {
                        this.title.text = response.data.post.title
                        this.author.text = response.data.post.username
                        this.dateUpload.text = response.data.post.createdAt?.let { Date.format(it) }
                        this.descriptionArticle.text = response.data.post.content
                        Glide.with(this@DetailPostActivity)
                            .load(response.data.post.imageUrl)
                            .into(binding.image)
                    }
                }
                is ResponseState.Error -> {
                    postUserId = null
                    updateEditVisibility()
                    isLoading(false)
                    binding.postsContent.visibility = View.GONE
                    binding.error.apply {
                        this.visibility = View.VISIBLE
                        this.text = response.message
                    }
                }
            }
        }

        profileViewModel.profile.observe(this@DetailPostActivity) { response ->
            when (response) {
                is ResponseState.Loading -> {
                    currentUserId = null
                }
                is ResponseState.Success -> {
                    currentUserId = response.data.profile?.id
                }
                is ResponseState.Error -> {
                    currentUserId = null
                }
            }
            updateEditVisibility()
        }

        bookmarkViewModel.allBookmark.observe(this@DetailPostActivity) { response ->
            when (response) {
                is ResponseState.Error -> {
                    binding.bookmarkButton.isEnabled = true
                    val callback = bookmarkCallback
                    bookmarkCallback = null
                    callback?.invoke(false)
                }
                is ResponseState.Loading -> {
                    binding.bookmarkButton.isEnabled = false
                }
                is ResponseState.Success -> {
                    binding.bookmarkButton.isEnabled = true
                    val exist = response.data.bookmarks
                        ?.filter { it.type == "post" }
                        ?.any { it.itemId == id } == true

                    binding.bookmarkButton.setImageResource(
                        if (exist) R.drawable.bookmark_true else R.drawable.bookmark_false
                    )

                    val callback = bookmarkCallback
                    bookmarkCallback = null
                    callback?.invoke(exist)
                }
            }
        }

        bookmarkViewModel.setBookmark.observe(this@DetailPostActivity){event->
            event.getContentIfNotHandled()?.let { response->
                when(response){
                    is ResponseState.Loading -> {
                        binding.bookmarkButton.isEnabled = false
                    }
                    is ResponseState.Success -> {
                        binding.bookmarkButton.isEnabled = true
                        Toast.makeText(this@DetailPostActivity,
                            getString(R.string.added_to_bookmark), Toast.LENGTH_SHORT).show()
                    }
                    is ResponseState.Error -> {
                        binding.bookmarkButton.isEnabled = true
                    }
                }
            }
        }

        bookmarkViewModel.deleteBookmark.observe(this@DetailPostActivity){event->
            event.getContentIfNotHandled()?.let { response->
                when(response){
                    is ResponseState.Loading -> {
                        binding.bookmarkButton.isEnabled = false
                    }
                    is ResponseState.Success -> {
                        binding.bookmarkButton.isEnabled = true
                        Toast.makeText(this@DetailPostActivity,
                            getString(R.string.removed_from_bookmark), Toast.LENGTH_SHORT).show()
                    }
                    is ResponseState.Error -> {
                        binding.bookmarkButton.isEnabled = true
                    }
                }
            }
        }

        binding.bookmarkButton.setOnClickListener {
            val currentToken = token ?: return@setOnClickListener
            val currentId = id ?: return@setOnClickListener
            bookmarkCallback = { isBookmark ->
                if (isBookmark) {
                    removeBookmark(currentToken, BookmarkRequest(currentId, "post"))
                    binding.bookmarkButton.setImageResource(R.drawable.bookmark_false)
                } else {
                    setBookmark(currentToken, BookmarkRequest(currentId, "post"))
                    binding.bookmarkButton.setImageResource(R.drawable.bookmark_true)
                }
            }
            isBookmarked(currentToken)
        }

        communityViewModel.sharePost.observe(this@DetailPostActivity) { event ->
            event.getContentIfNotHandled()?.let { response ->
                when (response) {
                    is ResponseState.Loading -> {
                        binding.shareButton.isEnabled = false
                    }
                    is ResponseState.Success -> {
                        binding.shareButton.isEnabled = true
                        openShareChooser()
                    }
                    is ResponseState.Error -> {
                        binding.shareButton.isEnabled = true
                        if (response.code != "ALREADY_SHARED") {
                            Toast.makeText(
                                this@DetailPostActivity,
                                response.message,
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        openShareChooser()
                    }
                }
            }
        }

        preferencesViewModel.token.observe(this@DetailPostActivity) { token ->
            this.token = token
            id?.let { id ->
                getDetail(token, id)
                isBookmarked(token)
            }
            loadProfileIfReady()
        }

        preferencesViewModel.email.observe(this@DetailPostActivity) { email ->
            this.email = email
            loadProfileIfReady()
        }

    }

    private fun loadProfileIfReady() {
        val currentToken = token ?: return
        val currentEmail = email ?: return
        if (currentToken.isEmpty() || currentEmail.isEmpty()) return
        profileViewModel.getProfile(currentToken, currentEmail)
    }

    private fun updateEditVisibility() {
        val canEdit = currentUserId != null && postUserId == currentUserId
        binding.editPost.visibility = if (canEdit) View.VISIBLE else View.GONE
    }

    private fun openEditPost() {
        val postId = id ?: return
        val intent = Intent(this@DetailPostActivity, AddPostActivity::class.java).apply {
            putExtra(AddPostActivity.EXTRA_POST_ID, postId)
            putExtra(AddPostActivity.EXTRA_TITLE, postTitle.orEmpty())
            putExtra(AddPostActivity.EXTRA_CONTENT, postContent.orEmpty())
            putExtra(AddPostActivity.EXTRA_IMAGE_URL, postImageUrl)
        }
        editPostLauncher.launch(intent)
    }

    private fun openShareChooser() {
        val title = postTitle ?: return
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_TEXT, """
                    $title

                    Baca Selengkapnya di : Ifishy
                """.trimIndent())
        }
        startActivity(Intent.createChooser(intent, "Bagikan menggunakan"))
    }

    private fun isBookmarked(token: String) {
        bookmarkViewModel.getAllBookmark(token)
    }

    private fun setBookmark(token:String,item: BookmarkRequest){
        bookmarkViewModel.setBookmark(token,item)
    }

    private fun removeBookmark(token:String,item: BookmarkRequest){
        bookmarkViewModel.deleteBookmark(token,item)
    }

    private fun isLoading(loading:Boolean){
        if (loading){
            binding.apply {
                this.loading.visibility = View.VISIBLE
                this.postsContent.visibility = View.GONE
                this.error.visibility = View.GONE
            }
        }else{
            binding.apply {
                this.loading.visibility = View.GONE
                this.postsContent.visibility = View.VISIBLE
            }
        }
    }

    private fun getDetail(token:String, id:String){
        communityViewModel.getPostById(token,id)
    }

    companion object{
        const val POST_ID = "POST_ID"
    }

    override fun onClick(v: View?) {
        when(v){
            binding.back->{
                finish()
            }
            binding.comments->{
                val modal = CommentsModalFragment()
                val bundle = Bundle()
                id?.let { bundle.putString("ID",it)}
                modal.arguments = bundle
                modal.show(supportFragmentManager,modal::class.java.simpleName)
            }
            binding.editPost->{
                openEditPost()
            }
        }
    }

}

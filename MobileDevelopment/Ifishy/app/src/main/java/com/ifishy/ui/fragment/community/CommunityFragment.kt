package com.ifishy.ui.fragment.community

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.Toast
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.ifishy.R
import com.ifishy.data.model.community.response.PostsItem
import com.ifishy.data.preference.PreferenceViewModel
import com.ifishy.databinding.FragmentCommunityBinding
import com.ifishy.ui.activity.add_post.AddPostActivity
import com.ifishy.ui.activity.detail_post.DetailPostActivity
import com.ifishy.ui.adapter.community.post.CommunityPostsAdapter
import com.ifishy.ui.adapter.community.post.VoteErrorCodes
import com.ifishy.ui.viewmodel.community.CommunityViewModel
import com.ifishy.utils.ResponseState
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class CommunityFragment : Fragment() {

    private val communityViewModel: CommunityViewModel by viewModels()
    private val preferencesViewModel: PreferenceViewModel by viewModels()
    private var _binding: FragmentCommunityBinding? = null
    private val binding get() = _binding!!
    private var listCommunity: List<PostsItem>? = null
    private val adapter by lazy { CommunityPostsAdapter() }
    private var searchValue: String? = null
    private var token: String? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCommunityBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        token = null
        binding.community.apply {
            adapter = this@CommunityFragment.adapter
            layoutManager = LinearLayoutManager(requireActivity())
        }
        adapter.onItemClicked(object : CommunityPostsAdapter.OnClick {
            override fun getDetail(id: String?) {
                val postId = id ?: return
                startActivity(
                    Intent(requireActivity(), DetailPostActivity::class.java)
                        .putExtra(DetailPostActivity.POST_ID, postId)
                )
            }

            override fun upVote(id: String?) {
                val postId = id ?: return
                this@CommunityFragment.token?.let { upVote(it, postId) }
            }

            override fun downVote(id: String?) {
                val postId = id ?: return
                this@CommunityFragment.token?.let { downVote(it, postId) }
            }

            override fun removeUpVote(id: String?) {
                val postId = id ?: return
                this@CommunityFragment.token?.let { removeUpVote(it, postId) }
            }

            override fun removeDownVote(id: String?) {
                val postId = id ?: return
                this@CommunityFragment.token?.let { removeDownVote(it, postId) }
            }
        })

        communityViewModel.posts.observe(viewLifecycleOwner) { response ->
            when (response) {
                is ResponseState.Loading -> {
                    isLoading(true)
                }

                is ResponseState.Success -> {
                    isLoading(false)
                    if (response.data.posts?.isEmpty() == true) {
                        binding.community.visibility = View.GONE
                        binding.error.apply {
                            this.visibility = View.VISIBLE
                            this.text =
                                ContextCompat.getString(requireActivity(), R.string.no_post)
                        }
                    } else {
                        binding.community.visibility = View.VISIBLE
                        binding.error.apply {
                            this.visibility = View.GONE
                            this.text = ""
                        }
                        response.data.posts?.let { submitPosts(it) }
                    }

                }


                is ResponseState.Error -> {
                    isLoading(false)
                    binding.community.visibility = View.GONE
                    binding.error.apply {
                        this.text = response.message
                        this.visibility = View.VISIBLE
                    }
                }
            }
        }

        listOf(
            communityViewModel.addUpvote,
            communityViewModel.addDownVote,
            communityViewModel.removeUpvote,
            communityViewModel.removeDownVote
        ).forEach { voteEvent ->
            voteEvent.observe(viewLifecycleOwner) { event ->
                event.getContentIfNotHandled()?.let { response ->
                    when (response) {
                        is ResponseState.Loading -> Unit
                        is ResponseState.Success -> token?.let { getALlPosts(it) }
                        is ResponseState.Error -> {
                            token?.let { getALlPosts(it) }
                            if (response.code !in VoteErrorCodes.DESYNC) {
                                Toast.makeText(
                                    requireContext(),
                                    response.message,
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            Unit
                        }
                    }
                }
            }
        }

        preferencesViewModel.token.observe(viewLifecycleOwner) { token ->
            this.token = token
            getALlPosts(token)
        }

        binding.addPost.setOnClickListener {
            startActivity(Intent(requireActivity(), AddPostActivity::class.java))
        }

        binding.search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {}
            override fun onTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {}
            override fun afterTextChanged(search: Editable?) {
                search.let {
                    searchValue = search.toString()
                    listCommunity?.let { submitPosts(it) }
                }
            }

        })

    }

    private fun isLoading(loading: Boolean) {
        if (loading) {
            binding.apply {
                this.loading.visibility = View.VISIBLE
                this.loading.startShimmer()
                this.community.visibility = View.GONE
                this.error.visibility = View.GONE
            }
        } else {
            binding.apply {
                this.loading.stopShimmer()
                this.loading.visibility = View.GONE
                this.community.visibility = View.VISIBLE
            }
        }
    }

    private fun submitPosts(posts: List<PostsItem>) {
        listCommunity = posts
        val query = searchValue
        val visible = if (query.isNullOrEmpty()) {
            posts
        } else {
            posts.filter { it.title?.trim()?.contains(query.trim(), true) == true }
        }
        adapter.submitData(visible)
    }

    private fun getALlPosts(token: String) {
        communityViewModel.getAllPosts(token)
    }

    private fun upVote(token: String, id: String) {
        communityViewModel.addUpvote(token, id)
    }

    private fun downVote(token: String, id: String) {
        communityViewModel.addDownVote(token, id)
    }

    private fun removeUpVote(token: String, id: String) {
        communityViewModel.removeUpvote(token, id)
    }

    private fun removeDownVote(token: String, id: String) {
        communityViewModel.removeDownVote(token, id)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
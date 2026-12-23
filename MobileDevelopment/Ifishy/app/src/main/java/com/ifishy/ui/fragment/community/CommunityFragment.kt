package com.ifishy.ui.fragment.community

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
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
                        response.data.posts?.let {
                            adapter.submitData(it)
                            listCommunity = it
                        }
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

        communityViewModel.addUpvote.observe(viewLifecycleOwner) { event ->
            if (event.getContentIfNotHandled() is ResponseState.Success) {
                token?.let { getALlPosts(it) }
            }
        }

        communityViewModel.addDownVote.observe(viewLifecycleOwner) { event ->
            if (event.getContentIfNotHandled() is ResponseState.Success) {
                token?.let { getALlPosts(it) }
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
                    if (search.isNullOrEmpty()) {
                        listCommunity?.let {
                            adapter.submitData(it)
                        }
                    } else {
                        listCommunity?.filter {
                            it.title?.trim()?.contains(search.trim(), true) == true
                        }
                            ?.let { data -> adapter.submitData(data) }
                    }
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

    private fun getALlPosts(token: String) {
        communityViewModel.getAllPosts(token)
    }

    private fun upVote(token: String, id: String) {
        communityViewModel.addUpvote(token, id)
    }

    private fun downVote(token: String, id: String) {
        communityViewModel.addDownVote(token, id)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
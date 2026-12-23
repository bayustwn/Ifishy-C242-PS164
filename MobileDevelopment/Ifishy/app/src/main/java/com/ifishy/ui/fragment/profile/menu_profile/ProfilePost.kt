package com.ifishy.ui.fragment.profile.menu_profile

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.ifishy.R
import com.ifishy.databinding.FragmentProfilePostBinding
import com.ifishy.ui.adapter.community.post.CommunityPostsAdapter
import com.ifishy.ui.adapter.community.post.VoteErrorCodes
import com.ifishy.ui.viewmodel.community.CommunityViewModel
import com.ifishy.data.preference.PreferenceViewModel
import com.ifishy.ui.activity.detail_post.DetailPostActivity
import com.ifishy.utils.ResponseState
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ProfilePost : Fragment() {

    private val communityViewModel: CommunityViewModel by viewModels()
    private val preferenceViewModel: PreferenceViewModel by viewModels()
    private var _binding: FragmentProfilePostBinding? = null
    private val binding get() = _binding!!
    private val adapter by lazy { CommunityPostsAdapter() }
    private var token: String? = null

    companion object {
        private const val USERNAME = "USERNAME"

        fun newInstance(data: String): ProfilePost {
            val fragment = ProfilePost()
            val bundle = Bundle()
            bundle.putString(USERNAME, data)
            fragment.arguments = bundle
            return fragment
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfilePostBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        token = null
        binding.profilePost.apply {
            adapter = this@ProfilePost.adapter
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
                this@ProfilePost.token?.let { upVote(it, postId) }
            }

            override fun downVote(id: String?) {
                val postId = id ?: return
                this@ProfilePost.token?.let { downVote(it, postId) }
            }

            override fun removeUpVote(id: String?) {
                val postId = id ?: return
                this@ProfilePost.token?.let { removeUpVote(it, postId) }
            }

            override fun removeDownVote(id: String?) {
                val postId = id ?: return
                this@ProfilePost.token?.let { removeDownVote(it, postId) }
            }
        })

        communityViewModel.posts.observe(viewLifecycleOwner) { response ->
            when(response){
                is ResponseState.Loading -> {
                    isLoading(true)
                }
                is ResponseState.Success -> {
                    isLoading(false)
                    val myPost = response.data.posts.orEmpty()
                        .filter { it.username == arguments?.getString(USERNAME) }
                    if (myPost.isNotEmpty()) {
                        adapter.submitData(myPost)
                    } else {
                        binding.profilePost.visibility = View.GONE
                        binding.error.apply {
                            this.visibility = View.VISIBLE
                            this.text = ContextCompat.getString(requireContext(), R.string.no_post)
                        }
                    }
                }
                is ResponseState.Error -> {
                    isLoading(false)
                    binding.profilePost.visibility = View.GONE
                    binding.error.apply {
                        this.visibility = View.VISIBLE
                        this.text = response.message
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
                        is ResponseState.Success -> token?.let { getPosts(it) }
                        is ResponseState.Error -> {
                            token?.let { getPosts(it) }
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

        preferenceViewModel.token.observe(viewLifecycleOwner) { token ->
            this.token = token
            getPosts(token)
        }

    }

    private fun isLoading(loading:Boolean){
        if (loading){
            binding.loadingMypost.apply {
                this.visibility = View.VISIBLE
                this.startShimmer()
            }
            binding.profilePost.visibility = View.GONE
            binding.error.visibility = View.GONE
        }else{
            binding.loadingMypost.apply {
                this.visibility = View.GONE
                this.stopShimmer()
            }
            binding.profilePost.visibility = View.VISIBLE
            binding.error.visibility = View.GONE
        }
    }

    private fun getPosts(token: String) {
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

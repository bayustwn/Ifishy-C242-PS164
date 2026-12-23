package com.ifishy.ui.fragment.profile

import android.content.Intent
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.viewModels
import com.bumptech.glide.Glide
import com.google.android.material.tabs.TabLayoutMediator
import com.ifishy.R
import com.ifishy.data.preference.PreferenceViewModel
import com.ifishy.databinding.FragmentProfileBinding
import com.ifishy.ui.activity.bookmark.BookmarkActivity
import com.ifishy.ui.activity.setting.SettingActivity
import com.ifishy.ui.adapter.profile.ProfilePagerAdapter
import com.ifishy.ui.viewmodel.profile.ProfileViewModel
import com.ifishy.utils.ResponseState
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding?=null
    private val binding get() =_binding!!

    private val preferenceViewModel: PreferenceViewModel by viewModels()
    private val profileViewModel: ProfileViewModel by viewModels()
    private var token: String = ""
    private var email: String = ""
    private var username: String = ""
    private var isUsernameLoaded: Boolean = false
    private var tabLayoutMediator: TabLayoutMediator? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(layoutInflater,container,false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        token = ""
        email = ""
        username = ""
        isUsernameLoaded = false

        binding.settings.setOnClickListener {
            startActivity(Intent(requireActivity(),SettingActivity::class.java))
        }

        binding.bookmark.setOnClickListener {
            startActivity(Intent(requireActivity(),BookmarkActivity::class.java))
        }

        preferenceViewModel.email.observe(viewLifecycleOwner) { value ->
            email = value.orEmpty()
            setupPagerIfReady()
            loadProfileIfReady()
        }

        preferenceViewModel.token.observe(viewLifecycleOwner) { value ->
            token = value.orEmpty()
            loadProfileIfReady()
        }

        profileViewModel.profile.observe(viewLifecycleOwner) { response ->
            when (response) {
                is ResponseState.Loading -> {
                    isLoading(true)
                }
                is ResponseState.Success -> {
                    isLoading(false)
                    val profile = response.data.profile
                    binding.username.text = profile?.username
                    profile?.username?.let {
                        username = it
                        isUsernameLoaded = true
                        setupPagerIfReady()
                    }
                    Glide.with(requireContext())
                        .load(profile?.profilePhoto)
                        .placeholder(ContextCompat.getDrawable(requireContext(), R.drawable.user_placeholder))
                        .error(ContextCompat.getDrawable(requireContext(), R.drawable.user_placeholder))
                        .into(binding.pp)
                }
                is ResponseState.Error -> {
                    isLoading(false)
                }
            }
        }
    }

    private fun loadProfileIfReady() {
        if (token.isNotEmpty() && email.isNotEmpty()) {
            getProfile(email, token)
        }
    }

    private fun setupPagerIfReady() {
        if (binding.content.adapter != null) return
        if (email.isEmpty() || !isUsernameLoaded) return
        binding.content.adapter = ProfilePagerAdapter(this, email, username)
        tabLayoutMediator = TabLayoutMediator(binding.selector, binding.content) { tab, position ->
            tab.text = when (position) {
                0 -> "Pribadi"
                1 -> "Postingan"
                else -> null
            }
        }.also { it.attach() }
    }

    private fun isLoading(loading:Boolean){
        if (loading){
            binding.loadingUsername.apply {
                this.startShimmer()
                this.visibility = View.VISIBLE
            }
            binding.username.visibility = View.INVISIBLE
        }else{
            binding.loadingUsername.apply {
                this.stopShimmer()
                this.visibility = View.GONE
            }
            binding.username.visibility = View.VISIBLE
        }
    }

    private fun getProfile(email:String,token:String){
        profileViewModel.getProfile(token,email)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        tabLayoutMediator?.detach()
        tabLayoutMediator = null
        _binding = null
    }

}

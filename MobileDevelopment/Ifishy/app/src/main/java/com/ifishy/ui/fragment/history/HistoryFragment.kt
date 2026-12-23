package com.ifishy.ui.fragment.history

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.viewModels
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.ifishy.R
import com.ifishy.data.model.community.response.PostsItem
import com.ifishy.data.model.history.Data
import com.ifishy.data.model.history.DataItem
import com.ifishy.data.preference.PreferenceViewModel
import com.ifishy.databinding.FragmentHistoryBinding
import com.ifishy.ui.activity.history.HistoryDetailActivity
import com.ifishy.ui.adapter.history.HistoryAdapter
import com.ifishy.ui.fragment.date.DatePickerFragment
import com.ifishy.ui.viewmodel.history.HistoryViewModel
import com.ifishy.ui.viewmodel.profile.ProfileViewModel
import com.ifishy.utils.Date
import com.ifishy.utils.ResponseState
import com.ifishy.utils.ScanConfidence
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class HistoryFragment : Fragment() {

    private var _binding: FragmentHistoryBinding?=null
    private val binding get() = _binding!!
    private val profileViewModel: ProfileViewModel by viewModels()
    private val preferenceViewModel: PreferenceViewModel by viewModels()
    private val historyViewModel: HistoryViewModel by viewModels()
    private val adapter: HistoryAdapter by lazy { HistoryAdapter() }
    private var lisHistory: List<DataItem>? = null
    private var token: String = ""
    private var email: String = ""
    private var profileRequested: Boolean = false

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHistoryBinding.inflate(layoutInflater,container,false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        token = ""
        email = ""
        profileRequested = false

        binding.history.adapter = adapter
        binding.history.layoutManager = LinearLayoutManager(requireActivity())
        adapter.setOnItemClickListener(object : HistoryAdapter.OnClick {
            override fun onItemClicked(item: DataItem) {
                startActivity(
                    Intent(requireActivity(), HistoryDetailActivity::class.java)
                        .putExtra(HistoryDetailActivity.DISEASE_NAME, item.disease)
                        .putExtra(HistoryDetailActivity.PERCENTAGE, item.confidence?.let { ScanConfidence.formatRatio(it) } ?: "")
                        .putExtra(HistoryDetailActivity.DISEASE_CAUSE, item.description)
                        .putExtra(
                            HistoryDetailActivity.VALIDATION,
                            item.validation?.toString().orEmpty()
                        )
                        .putExtra(HistoryDetailActivity.DISEASE_IMAGE, item.fishImage)
                        .putExtra(HistoryDetailActivity.DISEASE_TREATMENT, item.treatment)
                )
            }
        })

        preferenceViewModel.token.observe(viewLifecycleOwner) { value ->
            token = value.orEmpty()
            loadProfileIfReady()
        }

        preferenceViewModel.email.observe(viewLifecycleOwner) { value ->
            email = value.orEmpty()
            loadProfileIfReady()
        }

        profileViewModel.profile.observe(viewLifecycleOwner) { response ->
            if (!profileRequested) return@observe
            when (response) {
                is ResponseState.Loading -> {
                    isLoading(true)
                }
                is ResponseState.Success -> {
                    val userId = response.data.profile?.id
                    if (userId == null) {
                        isLoading(false)
                        binding.history.visibility = View.GONE
                        binding.error.apply {
                            visibility = View.VISIBLE
                            text = getString(R.string.load_profile_error)
                        }
                    } else {
                        getHistory(token, userId)
                    }
                }
                is ResponseState.Error -> {
                    isLoading(false)
                    binding.history.visibility = View.GONE
                    binding.error.apply {
                        visibility = View.VISIBLE
                        text = response.message
                    }
                }
            }
        }

        historyViewModel.getScanHistory.observe(viewLifecycleOwner) { response ->
            when (response) {
                is ResponseState.Loading -> {
                    isLoading(true)
                }
                is ResponseState.Success -> {
                    isLoading(false)
                    val historyData = response.data.data.orEmpty()
                    lisHistory = historyData
                    if (historyData.isEmpty()) {
                        binding.history.visibility = View.GONE
                        binding.error.apply {
                            visibility = View.VISIBLE
                            text = context.getString(R.string.belum_ada_history)
                        }
                    } else {
                        adapter.submitData(historyData)
                        binding.history.visibility = View.VISIBLE
                    }
                }
                is ResponseState.Error -> {
                    isLoading(false)
                    binding.history.visibility = View.GONE
                    binding.error.visibility = View.VISIBLE
                    binding.error.text = response.message
                }
            }
        }

        parentFragmentManager.setFragmentResultListener(
            DatePickerFragment.REQUEST_KEY,
            viewLifecycleOwner
        ) { _, bundle ->
            bundle.getString(DatePickerFragment.DATE_KEY)?.let { selectedDate ->
                filterByDate(selectedDate)
            }
        }

        binding.dateButton.setOnClickListener {
            DatePickerFragment().show(
                parentFragmentManager,
                DatePickerFragment::class.java.simpleName
            )
        }

        binding.search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {}
            override fun onTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {}
            override fun afterTextChanged(search: Editable?) {
                search.let {
                    if (search.isNullOrEmpty()) {
                        lisHistory?.let {
                            adapter.submitData(it)
                        }
                    } else {
                        lisHistory?.filter {
                            it.disease?.trim()?.contains(search.trim(), true) == true
                        }
                            ?.let { data -> adapter.submitData(data) }
                    }
                }
            }

        })

    }

    private fun loadProfileIfReady() {
        if (token.isNotEmpty() && email.isNotEmpty()) {
            getProfileInfo(token, email)
        }
    }

    private fun isLoading(loading:Boolean){
        if (loading){
            binding.loading.apply {
                this.startShimmer()
                this.visibility = View.VISIBLE
            }
            binding.error.visibility = View.GONE
            binding.history.visibility = View.GONE
        }else{
            binding.loading.apply {
                this.stopShimmer()
                this.visibility = View.GONE
            }
            binding.error.visibility = View.GONE
            binding.history.visibility = View.VISIBLE
        }
    }

    private fun filterByDate(selectedDate: String) {
        lisHistory?.let { historyList ->

            val filteredData = historyList.filter { Date.formatHistoryDate(it.scanTimestamp) == selectedDate }

            if (filteredData.isNotEmpty()) {
                binding.history.visibility = View.VISIBLE
                adapter.submitData(filteredData)
                binding.error.visibility = View.GONE
            } else {
                binding.history.visibility = View.GONE
                binding.error.apply {
                    visibility = View.VISIBLE
                    text = context.getString(R.string.tidak_ada_data_untuk_tanggal, Date.beautifyDate(selectedDate))
                }
            }
        }
    }

    private fun getHistory(token: String, userId: String){
        historyViewModel.getScanHistory(token, userId)
    }

    private fun getProfileInfo(token: String, email: String) {
        profileRequested = true
        profileViewModel.getProfile(token, email)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

}

package com.ifishy.ui.activity.bookmark.fragmentBookmark

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.ifishy.R
import com.ifishy.data.model.article.DataItem
import com.ifishy.data.preference.PreferenceViewModel
import com.ifishy.databinding.FragmentBookmarkArticleBinding
import com.ifishy.databinding.FragmentBookmarkPostBinding
import com.ifishy.ui.activity.detail_article.DetailArticleActivity
import com.ifishy.ui.adapter.article.ArticleVerticalAdapter
import com.ifishy.ui.viewmodel.BookmarkViewModel
import com.ifishy.ui.viewmodel.article.ArticleViewModel
import com.ifishy.utils.ResponseState
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class BookmarkArticleFragment : Fragment() {

    private var _binding: FragmentBookmarkArticleBinding?=null
    private val binding get() = _binding!!
    private val bookmarkViewModel: BookmarkViewModel by viewModels()
    private val articleViewModel: ArticleViewModel by viewModels()
    private val preferenceViewModel: PreferenceViewModel by viewModels()
    private var bookmarkArticleIds: List<String> = emptyList()
    private var activeToken: String? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentBookmarkArticleBinding.inflate(layoutInflater,container,false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        bookmarkArticleIds = emptyList()
        activeToken = null

        bookmarkViewModel.allBookmark.observe(viewLifecycleOwner){response->
            if (activeToken == null) return@observe
            when(response){
                is ResponseState.Loading -> {
                    isLoading(true)
                }
                is ResponseState.Success -> {
                    bookmarkArticleIds = response.data.bookmarks.orEmpty()
                        .filter { it.type == "article" }
                        .mapNotNull { it.itemId }
                    getAllArticle()
                }
                is ResponseState.Error -> {
                    isLoading(false)
                    binding.rvArticle.visibility = View.GONE
                    binding.error.apply {
                        this.text = response.message
                        this.visibility = View.VISIBLE
                    }
                }
            }
        }

        articleViewModel.article.observe(viewLifecycleOwner){response->
            if (activeToken == null) return@observe
            when(response){
                is ResponseState.Loading -> {}
                is ResponseState.Success -> {
                    val filtered = response.data.data.orEmpty()
                        .filter { it.id in bookmarkArticleIds }
                    bookmarkViewModel.listArticle.clear()
                    if (filtered.isEmpty()){
                        isLoading(false)
                        binding.rvArticle.visibility = View.GONE
                        binding.error.apply {
                            this.text = ContextCompat.getString(requireContext(),R.string.no_bookmark_yet)
                            this.visibility = View.VISIBLE
                        }
                    }else{
                        bookmarkViewModel.listArticle.addAll(filtered)
                        isLoading(false)
                        val adapter = ArticleVerticalAdapter(bookmarkViewModel.listArticle.toList())
                        binding.rvArticle.adapter = adapter
                        binding.rvArticle.layoutManager = LinearLayoutManager(requireActivity())
                        adapter.onItemClicked(object : ArticleVerticalAdapter.OnClickArticlesVertical{
                            override fun toDetail(id: String) {
                                startActivity(Intent(requireContext(),DetailArticleActivity::class.java)
                                    .putExtra(DetailArticleActivity.ID,id)
                                )
                            }

                        })
                    }
                }
                is ResponseState.Error -> {
                    isLoading(false)
                    binding.rvArticle.visibility = View.GONE
                    binding.error.apply {
                        this.text = response.message
                        this.visibility = View.VISIBLE
                    }
                }
            }
        }

        preferenceViewModel.token.observe(viewLifecycleOwner){token->
            activeToken = token
            bookmarkViewModel.listArticle.clear()
            getAllArticleBookmark(token)
        }

    }

    private fun isLoading(loading:Boolean){
        if (loading){
            binding.loading.apply {
                this.startShimmer()
                this.visibility =View.VISIBLE
            }
            binding.rvArticle.visibility = View.GONE
            binding.error.visibility = View.GONE
        }else{
            binding.loading.apply {
                this.stopShimmer()
                this.visibility =View.GONE
            }
            binding.rvArticle.visibility = View.VISIBLE
            binding.error.visibility = View.GONE
        }
    }

    private fun getAllArticleBookmark(token:String){
        bookmarkViewModel.getAllBookmark(token)
    }

    private fun getAllArticle(){
        articleViewModel.getArticle()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

}

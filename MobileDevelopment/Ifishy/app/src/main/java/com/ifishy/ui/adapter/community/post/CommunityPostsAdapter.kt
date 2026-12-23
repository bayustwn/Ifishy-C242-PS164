package com.ifishy.ui.adapter.community.post

import android.content.Context
import android.graphics.drawable.ColorDrawable
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.AsyncListDiffer
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.ifishy.R
import com.ifishy.data.model.community.response.PostsItem
import com.ifishy.databinding.CommunityItemBinding
import com.ifishy.utils.Date

class CommunityPostsAdapter : RecyclerView.Adapter<CommunityPostsAdapter.ViewHolder>(){

    private lateinit var onItemClickListener: OnClick

    fun onItemClicked(onItemClickListener: OnClick) {
        this.onItemClickListener = onItemClickListener
    }

    private val diffUtil = object : DiffUtil.ItemCallback<PostsItem>() {
        override fun areItemsTheSame(oldItem: PostsItem, newItem: PostsItem): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: PostsItem, newItem: PostsItem): Boolean {
            return oldItem == newItem
        }
    }

    private val asyncListDiffer = AsyncListDiffer(this, diffUtil)

    fun submitData( data: List<PostsItem>){
        asyncListDiffer.submitList(data)
    }

    inner class ViewHolder(private val binding: CommunityItemBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(item: PostsItem, context: Context) {
            binding.content.setOnClickListener {
                onItemClickListener.getDetail(item.id)
            }
            binding.date.text = item.createdAt?.let { Date.format(it) }
            binding.user.text = item.username
            binding.commentsCount.text = (item.comments?.size ?: 0).toString()
            binding.title.text = item.title
            binding.shareCount.text = (item.shareCount ?: 0).toString()
            val voteCount = item.voteCount ?: 0
            binding.voteCount.text = voteCount.toString()
            binding.upvote.setImageDrawable(
                if (item.voteStatus == "upvote") ContextCompat.getDrawable(
                    context,
                    R.drawable.vote_fill
                ) else ContextCompat.getDrawable(context, R.drawable.vote_false)
            )
            binding.downvote.imageTintList =
                if (item.voteStatus == "downvote") ContextCompat.getColorStateList(
                    context,
                    R.color.hint_edit_text
                ) else ContextCompat.getColorStateList(context, R.color.secondary_light)
            fun setUpvoteAction() {
                binding.upvote.setImageDrawable(
                    ContextCompat.getDrawable(
                        context,
                        R.drawable.vote_fill
                    )
                )
                binding.downvote.imageTintList =
                    ContextCompat.getColorStateList(context, R.color.secondary_light)
                onItemClickListener.upVote(item.id)
            }

            fun setDownvoteAction() {
                binding.upvote.setImageDrawable(
                    ContextCompat.getDrawable(
                        context,
                        R.drawable.vote_false
                    )
                )
                binding.downvote.imageTintList = ContextCompat.getColorStateList(context, R.color.hint_edit_text)
                onItemClickListener.downVote(item.id)
            }

            when (item.voteStatus) {
                "upvote" -> {
                    binding.downvote.setOnClickListener { setDownvoteAction() }
                    binding.upvote.setOnClickListener { setUpvoteAction() }
                }

                "downvote" -> {
                    binding.upvote.setOnClickListener { setUpvoteAction() }
                    binding.downvote.setOnClickListener { setDownvoteAction() }
                }

                else -> {
                    binding.upvote.setOnClickListener {
                        if (binding.voteCount.text.toString().toIntOrNull() == voteCount + 1){
                            setUpvoteAction()
                        }else{
                            binding.voteCount.text = (voteCount + 1).toString()
                            setUpvoteAction()
                        }
                    }
                    binding.downvote.setOnClickListener {
                        if (binding.voteCount.text.toString().toIntOrNull() == voteCount + 1){
                            setDownvoteAction()
                        }else{
                            binding.voteCount.text = (voteCount + 1).toString()
                            setDownvoteAction()
                        }
                    }
                }
            }
            Glide.with(context)
                .load(item.imageUrl)
                .placeholder(ColorDrawable(ContextCompat.getColor(context, R.color.shimmer)))
                .error(ColorDrawable(ContextCompat.getColor(context, R.color.shimmer)))
                .into(binding.image)
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding =
            CommunityItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun getItemCount(): Int = asyncListDiffer.currentList.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val post = asyncListDiffer.currentList[position]
        holder.bind(post, holder.itemView.context)
    }

    interface OnClick {
        fun getDetail(id: String?)
        fun upVote(id: String?)
        fun downVote(id: String?)
    }

}

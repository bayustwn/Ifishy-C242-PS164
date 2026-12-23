package com.ifishy.ui.adapter.comments

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.AsyncListDiffer
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.ifishy.R
import com.ifishy.data.model.comments.CommentsItem
import com.ifishy.databinding.CommentsItemBinding
import com.ifishy.utils.Date

class PostsCommentsAdapter :
    RecyclerView.Adapter<PostsCommentsAdapter.ViewHolder>() {

    private lateinit var onItemClick: OnClick

    fun onItemClicked(onItemClick: OnClick) {
        this.onItemClick = onItemClick
    }

    private val diffUtil = object : DiffUtil.ItemCallback<CommentsItem>() {
        override fun areItemsTheSame(oldItem: CommentsItem, newItem: CommentsItem): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: CommentsItem, newItem: CommentsItem): Boolean {
            return oldItem == newItem
        }
    }

    private val asyncListDiffer = AsyncListDiffer(this, diffUtil)

    fun submitData( data: List<CommentsItem>){
        asyncListDiffer.submitList(data)
    }

    inner class ViewHolder(private val binding: CommentsItemBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(item: CommentsItem, context: Context) {

            binding.content.text = item.content
            binding.username.text = item.username
            binding.date.text = item.createdAt?.let { Date.format(it) } ?: ""
            binding.reply.text = context.getString(R.string.reply, item.replies?.size ?: 0)
            binding.likeCount.text = (item.likeCount ?: 0).toString()

            val icon = if (item.userLiked) R.drawable.like_fill else R.drawable.like_false
            binding.likeIcon.setImageDrawable(ContextCompat.getDrawable(context, icon))

            binding.likeIcon.setOnClickListener {
                val id = item.id ?: return@setOnClickListener
                if (item.userLiked) {
                    onItemClick.unLike(id)
                } else {
                    onItemClick.like(id)
                }
            }

            Glide.with(context)
                .load(item.profilePic)
                .error(ContextCompat.getDrawable(context, R.drawable.user_placeholder))
                .placeholder(ContextCompat.getDrawable(context, R.drawable.user_placeholder))
                .into(binding.profilePicture)
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding =
            CommentsItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun getItemCount(): Int = asyncListDiffer.currentList.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val comment = asyncListDiffer.currentList[position]
        holder.bind(comment, holder.itemView.context)
        holder.itemView.setOnClickListener {
            comment.id?.let { onItemClick.onClickedItem(it) }
        }

    }

    interface OnClick {
        fun onClickedItem(id: String)
        fun like(id: String)
        fun unLike(id: String)
    }

}
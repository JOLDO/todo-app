package com.todo.todo_xml.chat

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.todo.todo_xml.base.formatDateTime
import com.todo.todo_xml.databinding.ItemConversationBinding

class ConversationAdapter(
    private val onClick: (ConversationResponse) -> Unit,
    private val onDelete: (ConversationResponse) -> Unit,
) : ListAdapter<ConversationResponse, ConversationAdapter.ViewHolder>(DIFF) {

    class ViewHolder(val binding: ItemConversationBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemConversationBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val conversation = getItem(position)
        with(holder.binding) {
            titleText.text = conversation.title
            timeText.text = formatDateTime(conversation.updatedAt)
            root.setOnClickListener { onClick(conversation) }
            deleteButton.setOnClickListener { onDelete(conversation) }
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<ConversationResponse>() {
            override fun areItemsTheSame(oldItem: ConversationResponse, newItem: ConversationResponse) = oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: ConversationResponse, newItem: ConversationResponse) = oldItem == newItem
        }
    }
}

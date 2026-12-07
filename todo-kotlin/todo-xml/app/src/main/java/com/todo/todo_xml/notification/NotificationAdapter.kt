package com.todo.todo_xml.notification

import android.graphics.Typeface
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.todo.todo_xml.base.formatDateTime
import com.todo.todo_xml.databinding.ItemNotificationBinding

class NotificationAdapter(
    private val onClick: (NotificationResponse) -> Unit,
    private val onDelete: (NotificationResponse) -> Unit,
) : ListAdapter<NotificationResponse, NotificationAdapter.ViewHolder>(DIFF) {

    class ViewHolder(val binding: ItemNotificationBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemNotificationBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val notification = getItem(position)
        with(holder.binding) {
            titleText.text = notification.title
            titleText.setTypeface(null, if (notification.read) Typeface.NORMAL else Typeface.BOLD)
            messageText.text = notification.message
            timeText.text = formatDateTime(notification.sentAt)
            root.alpha = if (notification.read) 0.6f else 1f
            root.setOnClickListener { onClick(notification) }
            deleteButton.setOnClickListener { onDelete(notification) }
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<NotificationResponse>() {
            override fun areItemsTheSame(oldItem: NotificationResponse, newItem: NotificationResponse) = oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: NotificationResponse, newItem: NotificationResponse) = oldItem == newItem
        }
    }
}

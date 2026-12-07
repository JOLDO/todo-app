package com.todo.todo_xml.chat

import android.content.res.ColorStateList
import android.view.Gravity
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.todo.todo_xml.R
import com.todo.todo_xml.databinding.ItemChatMessageBinding
import io.noties.markwon.Markwon

class ChatAdapter(
    private val onConfirm: (ChatMessage, PendingActionResponse) -> Unit,
) : ListAdapter<ChatMessage, ChatAdapter.ViewHolder>(DIFF) {

    class ViewHolder(val binding: ItemChatMessageBinding, val markwon: Markwon) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemChatMessageBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding, Markwon.create(parent.context))  //바인딩, 마크다운->텍스트 변환기 생성
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val message = getItem(position)
        with(holder.binding) {
            (bubble.layoutParams as LinearLayout.LayoutParams).gravity =
                if (message.isMine) Gravity.END else Gravity.START  //내말 우측, ai 좌측
            val colorRes = if (message.isMine) R.color.chat_mine else R.color.chat_bot
            bubble.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(root.context, colorRes))  //백그라운드컬러로 하면 xml로 둥근 모서리를 만들어 넣었어도 각 네모가 됨
            if (message.isMine) {
                messageText.text = message.text
            } else {
                holder.markwon.setMarkdown(messageText, message.text)
            }
            toolText.text = message.toolLabel
            toolText.isVisible = message.toolLabel != null

            /* 삭제 대기 버튼 시퀀스
            1. AI가 삭제 도구를 부르면, 서버가 확인 대기를 만들어 DB에 저장하고 턴에도 담습니다.
            2. 답변이 끝나면 finish가 턴에 담긴 대기 목록을 done에 실어 보냅니다.
            3. 앱이 그 목록을 봇 말풍선에 확인 버튼으로 띄웁니다.
            */
            actionContainer.removeAllViews()
            message.pendingActions.forEach { action ->
                val button = MaterialButton(root.context).apply {
                    text = "확인: ${action.summary}"
                    setOnClickListener { onConfirm(message, action) }
                }
                actionContainer.addView(button)
            }
            actionContainer.isVisible = message.pendingActions.isNotEmpty()
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<ChatMessage>() {
            override fun areItemsTheSame(oldItem: ChatMessage, newItem: ChatMessage) = oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: ChatMessage, newItem: ChatMessage) = oldItem == newItem
        }
    }
}

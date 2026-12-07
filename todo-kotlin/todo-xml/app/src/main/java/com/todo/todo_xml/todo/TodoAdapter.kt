package com.todo.todo_xml.todo

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.todo.todo_xml.base.formatDateTime
import com.todo.todo_xml.databinding.ItemTodoBinding

class TodoAdapter(
    private val onCheckedChange: (TodoResponse, Boolean) -> Unit,
    private val onClick: (TodoResponse) -> Unit,
) : ListAdapter<TodoResponse, TodoAdapter.ViewHolder>(DIFF) {

    class ViewHolder(val binding: ItemTodoBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemTodoBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val todo = getItem(position)
        with(holder.binding) {
            completedCheck.setOnCheckedChangeListener(null) //뷰를 재사용하기 때문에 스크롤해서 아이템이 바뀌면 이전 아이템의 리스너를 먼저 떼야, 아래에서 isChecked를 바꿀 때 그 리스너가 실행되지 않는다.
            completedCheck.isChecked = todo.completed
            completedCheck.setOnCheckedChangeListener { _, isChecked -> onCheckedChange(todo, isChecked) }
            titleText.text = todo.title
            timeText.text = "${formatDateTime(todo.startAt)} ~ ${formatDateTime(todo.endAt)}"
            priorityText.text = "중요도 ${todo.priority}"
            root.setOnClickListener { onClick(todo) }   //리스트 item의 한칸 전체라서 root으로 linearlayout전체로 잡으면 됨, 그리고 null을 넣을 필요가 없는게 이건 직접 눌러서 실행하기 때문에 재사용과 상관없음
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<TodoResponse>() {
            override fun areItemsTheSame(oldItem: TodoResponse, newItem: TodoResponse) = oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: TodoResponse, newItem: TodoResponse) = oldItem == newItem
        }
    }
}

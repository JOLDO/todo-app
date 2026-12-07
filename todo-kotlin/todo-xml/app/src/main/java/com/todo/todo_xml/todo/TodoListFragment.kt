package com.todo.todo_xml.todo

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import com.todo.todo_xml.base.BaseFragment
import com.todo.todo_xml.databinding.FragmentTodoListBinding
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class TodoListFragment : BaseFragment<FragmentTodoListBinding>(FragmentTodoListBinding::inflate) {

    private val viewModel: TodoListViewModel by viewModels()
    private val adapter = TodoAdapter(
        onCheckedChange = { todo, checked -> viewModel.setCompleted(todo, checked) },
        onClick = { todo ->
            findNavController().navigate(TodoListFragmentDirections.actionTodoListToTodoDetail(todoId = todo.id))
            // TodoListFragmentDirections => 출발 화면의 android:name(TodoListFragment) + Directions
            // actionTodoListToTodoDetail => <action>의 id action_todoList_to_todoDetail을 카멜케이스
            // todoId = todo.id) => 도착 화면(destination)의 <argument> 이름과 argType
            // nav_graph의 내용 기준으로 함수 이름이 정해지는 safe args
        },
    )

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter.submitList(null)
        viewModel.load()    //뷰모델의 init에서 실행하면 삭제를 하고 돌아와도 viewmodel이 계속 살아있었기때문에 화면으로 왔을때 다시 로드 하지 않아서 onviewcreated에 넣어서 다시 실행되게 함

        binding.todoRecycler.layoutManager = LinearLayoutManager(requireContext())
        binding.todoRecycler.addItemDecoration(DividerItemDecoration(requireContext(), DividerItemDecoration.VERTICAL))
        binding.todoRecycler.adapter = adapter

        binding.addButton.setOnClickListener {
            findNavController().navigate(TodoListFragmentDirections.actionTodoListToTodoForm())
        }

        viewModel.state.collectUiState(
            onSuccess = { todos ->
                adapter.submitList(todos)
                binding.emptyText.isVisible = todos.isEmpty()
            },
        )

        viewModel.error.collectOnStarted { message ->
            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
            adapter.notifyDataSetChanged()
        }
    }
}

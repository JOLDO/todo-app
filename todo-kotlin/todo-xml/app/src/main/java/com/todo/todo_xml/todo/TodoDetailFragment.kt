package com.todo.todo_xml.todo

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.todo.todo_xml.base.BaseFragment
import com.todo.todo_xml.base.formatDateTime
import com.todo.todo_xml.databinding.FragmentTodoDetailBinding
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class TodoDetailFragment : BaseFragment<FragmentTodoDetailBinding>(FragmentTodoDetailBinding::inflate) {

    private val viewModel: TodoDetailViewModel by viewModels()
//    private val args: TodoDetailFragmentArgs by navArgs() //프래그먼트에서 safe args받기

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel.load()

//        args.todoId   //프래그먼트에서 safe args받기

        binding.editButton.setOnClickListener {
            findNavController().navigate(TodoDetailFragmentDirections.actionTodoDetailToTodoForm(todoId = viewModel.todoId))
        }
        binding.deleteButton.setOnClickListener { viewModel.delete() }

        viewModel.deleteState.collectUiState(
            onLoading = { loading -> binding.deleteButton.isEnabled = !loading },
            onSuccess = {
                Toast.makeText(requireContext(), "삭제했습니다.", Toast.LENGTH_SHORT).show()
                findNavController().popBackStack()
            },
        )

        viewModel.state.collectUiState(
            onSuccess = { todo ->
                with(binding) {
                    titleText.text = todo.title
                    contentText.text = todo.content ?: "내용 없음"
                    timeText.text = "${formatDateTime(todo.startAt)} ~ ${formatDateTime(todo.endAt)}"
                    priorityText.text = "중요도 ${todo.priority}"
                    remindText.text = if (todo.remindMinutesBefore == null) "알람 없음" else "${todo.remindMinutesBefore}분 전 알람"
                    completedText.text = if (todo.completed) "완료" else "미완료"
                    sourceText.text = if (todo.source == "AI") "챗봇이 작성" else "직접 작성"
                }
            },
        )
    }
}

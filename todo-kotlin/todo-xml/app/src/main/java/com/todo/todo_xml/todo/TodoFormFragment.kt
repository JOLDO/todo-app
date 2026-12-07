package com.todo.todo_xml.todo

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.todo.todo_xml.base.BaseFragment
import com.todo.todo_xml.base.formatDateTime
import com.todo.todo_xml.databinding.FragmentTodoFormBinding
import dagger.hilt.android.AndroidEntryPoint
import java.time.LocalDateTime

@AndroidEntryPoint
class TodoFormFragment : BaseFragment<FragmentTodoFormBinding>(FragmentTodoFormBinding::inflate) {

    private val viewModel: TodoFormViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        showDateTimes()

        binding.startButton.setOnClickListener {
            pickDateTime(viewModel.startAt) { picked ->
                viewModel.startAt = picked
                showDateTimes()
            }
        }

        binding.endButton.setOnClickListener {
            pickDateTime(viewModel.endAt ?: viewModel.startAt?.plusHours(1)) { picked ->
                viewModel.endAt = picked
                showDateTimes()
            }
        }

        binding.saveButton.setOnClickListener {
            viewModel.save(
                title = binding.titleInput.text.toString(),
                content = binding.contentInput.text.toString(),
                priority = binding.prioritySlider.value.toInt(),
                remindMinutesBefore = binding.remindInput.text.toString().toIntOrNull(),
            )
        }

        viewModel.saveState.collectUiState(
            onLoading = { loading -> binding.saveButton.isEnabled = !loading },
            onSuccess = {
                Toast.makeText(requireContext(), "저장했습니다.", Toast.LENGTH_SHORT).show()
                findNavController().popBackStack()
            },
        )

        viewModel.loadState.collectUiState(
            onSuccess = { todo ->
                with(binding) {
                    titleInput.setText(todo.title)
                    contentInput.setText(todo.content)
                    prioritySlider.value = todo.priority.toFloat()
                    remindInput.setText(todo.remindMinutesBefore?.toString())
                }
                showDateTimes()
            },
        )
    }

    private fun showDateTimes() {
        binding.startButton.text = viewModel.startAt?.let { "시작: ${formatDateTime(it.toString())}" } ?: "시작 시간 선택"
        binding.endButton.text = viewModel.endAt?.let { "끝: ${formatDateTime(it.toString())}" } ?: "끝 시간 선택"
    }

    private fun pickDateTime(initial: LocalDateTime?, onPicked: (LocalDateTime) -> Unit) {
        val base = initial ?: LocalDateTime.now()
        DatePickerDialog(
            requireContext(),
            { _, year, month, day ->
                TimePickerDialog(
                    requireContext(),
                    { _, hour, minute -> onPicked(LocalDateTime.of(year, month + 1, day, hour, minute)) },  //창이 0번이면 1월, 11번이면 12월
                    base.hour,
                    base.minute,
                    true,
                ).show()
            },
            base.year,
            base.monthValue - 1,    //월은 0번이면 1월, 11번이이면 12월이다.
            base.dayOfMonth,
        ).show()
    }
}

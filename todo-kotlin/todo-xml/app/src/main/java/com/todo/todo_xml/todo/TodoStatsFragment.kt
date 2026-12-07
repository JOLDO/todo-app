package com.todo.todo_xml.todo

import android.os.Bundle
import android.view.View
import androidx.fragment.app.viewModels
import com.todo.todo_xml.base.BaseFragment
import com.todo.todo_xml.databinding.FragmentTodoStatsBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlin.math.roundToInt

@AndroidEntryPoint
class TodoStatsFragment : BaseFragment<FragmentTodoStatsBinding>(FragmentTodoStatsBinding::inflate) {

    private val viewModel: TodoStatsViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel.load()

        viewModel.state.collectUiState(
            onSuccess = { stats ->
                binding.countText.text = "전체 ${stats.total}개 · 완료 ${stats.completed}개"
                binding.rateText.text = "완료율 ${stats.completionRate}%"
                binding.rateProgress.progress = stats.completionRate.roundToInt()
                binding.priorityText.text = (5 downTo 1).joinToString("\n") { priority ->
                    val count = stats.byPriority.find { it.priority == priority }
                    "중요도 $priority: 완료 ${count?.completed ?: 0} / 전체 ${count?.total ?: 0}"
                }
            },
        )
    }
}

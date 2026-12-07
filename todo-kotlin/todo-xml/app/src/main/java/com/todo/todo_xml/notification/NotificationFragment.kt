package com.todo.todo_xml.notification

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import com.todo.todo_xml.base.BaseFragment
import com.todo.todo_xml.databinding.FragmentNotificationBinding
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class NotificationFragment : BaseFragment<FragmentNotificationBinding>(FragmentNotificationBinding::inflate) {

    private val viewModel: NotificationViewModel by viewModels()
    private val adapter = NotificationAdapter(
        onClick = { notification ->
            viewModel.markRead(notification)
            notification.todoId?.let { todoId ->
                findNavController().navigate(NotificationFragmentDirections.actionNotificationToTodoDetail(todoId = todoId))
            }
        },
        onDelete = { notification -> viewModel.delete(notification) },
    )

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter.submitList(null)
        viewModel.load()

        binding.notificationRecycler.layoutManager = LinearLayoutManager(requireContext())
        binding.notificationRecycler.addItemDecoration(DividerItemDecoration(requireContext(), DividerItemDecoration.VERTICAL))
        binding.notificationRecycler.adapter = adapter

        binding.readAllButton.setOnClickListener {
            viewModel.markAllRead()
        }

        viewModel.state.collectUiState(
            onSuccess = { notifications ->
                adapter.submitList(notifications)
                binding.emptyText.isVisible = notifications.isEmpty()
            },
        )

        viewModel.error.collectOnStarted { message ->
            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
        }
    }
}

package com.todo.todo_xml.chat

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import com.todo.todo_xml.base.BaseFragment
import com.todo.todo_xml.databinding.FragmentConversationListBinding
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ConversationListFragment : BaseFragment<FragmentConversationListBinding>(FragmentConversationListBinding::inflate) {

    private val viewModel: ConversationListViewModel by viewModels()
    private val adapter = ConversationAdapter(
        onClick = { conversation ->
            findNavController().previousBackStackEntry?.savedStateHandle?.set(RESULT_CONVERSATION_ID, conversation.id)  //previousBackStackEntry는 지금 화면 바로 아래에 쌓여 있는 화면, 즉 뒤로가기를 하면 나올 화면에 키-값을 등록해준다.
            findNavController().popBackStack()  //뒤로가기
        },
        onDelete = { conversation -> viewModel.delete(conversation) },
    )

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter.submitList(null)
        viewModel.load()

        binding.conversationRecycler.layoutManager = LinearLayoutManager(requireContext())
        binding.conversationRecycler.addItemDecoration(DividerItemDecoration(requireContext(), DividerItemDecoration.VERTICAL))
        binding.conversationRecycler.adapter = adapter

        viewModel.state.collectUiState(
            onSuccess = { conversations ->
                adapter.submitList(conversations)
                binding.emptyText.isVisible = conversations.isEmpty()
            },
        )

        viewModel.error.collectOnStarted { message ->
            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
        }
    }

    companion object {
        const val RESULT_CONVERSATION_ID = "conversationId"
    }
}

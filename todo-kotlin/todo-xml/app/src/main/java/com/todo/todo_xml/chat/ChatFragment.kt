package com.todo.todo_xml.chat

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.todo.todo_xml.base.BaseFragment
import com.todo.todo_xml.databinding.FragmentChatBinding
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ChatFragment : BaseFragment<FragmentChatBinding>(FragmentChatBinding::inflate) {

    private val viewModel: ChatViewModel by viewModels()
    private val adapter = ChatAdapter(
        onConfirm = { message, action -> viewModel.confirm(message.id, action) },
    )

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.messageRecycler.layoutManager = LinearLayoutManager(requireContext()).apply { stackFromEnd = true } //stackFromEnd: 아래부터 채움
        binding.messageRecycler.adapter = adapter
        binding.messageRecycler.itemAnimator = null //아이템 애니메이션으로 인해 submitlist할때 화면이 깨지는 문제 없애기 위해 애니메이션 없앰

        binding.conversationListButton.setOnClickListener {
            findNavController().navigate(ChatFragmentDirections.actionChatToConversationList())
        }

        binding.newConversationButton.setOnClickListener {
            viewModel.newConversation()
        }

        //대화 목록에서 대화 선택으로 다시 이화면으로 돌아왔을때 뷰모델은 켜져있고 onViewCreated가 다시 돌면서 대화를 읽어옴
        val savedStateHandle = findNavController().currentBackStackEntry!!.savedStateHandle //currentBackStackEntry: 백스택에서 지금 화면(최상위), savedStateHandle: 그 항목에 붙은 키-값 저장소(목록에서 대화 선택 후 돌아오면 { "conversationId": "92e21239-d931-435e-afc7-25d99b5ce4d9" })
        savedStateHandle.getLiveData<String>(ConversationListFragment.RESULT_CONVERSATION_ID).observe(viewLifecycleOwner) { conversationId ->   //viewLifecycleOwner 생명주기에 맞춰, 현재 화면 저장소의 conversationId 키에 값이 들어오길 기다림
            savedStateHandle.remove<String>(ConversationListFragment.RESULT_CONVERSATION_ID)    // conversationId가 들어오면 키-값 저장소에서 그 id를 지우고
            viewModel.open(conversationId)  //그 id를 이용해서 대화를 읽어옴
        }

        binding.sendButton.setOnClickListener {
            viewModel.send(binding.messageInput.text.toString())
            binding.messageInput.text = null
        }

        viewModel.messages.collectOnStarted { messages ->
            adapter.submitList(messages) {  //메시지 리스트를 submitList한 후, 메시지 리스트가 비어있지 않다면
                if (messages.isNotEmpty()) binding.messageRecycler.scrollToPosition(messages.size - 1)  //가장 마지막 메시지 포지션으로 스크롤 이동
            }
        }

        viewModel.sending.collectOnStarted { sending ->
            binding.sendButton.isEnabled = !sending //메시지를 보내고 응답이 스트림이 마무리 되면 버튼 활성화
        }

        viewModel.toast.collectOnStarted { message ->
            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
        }
    }
}

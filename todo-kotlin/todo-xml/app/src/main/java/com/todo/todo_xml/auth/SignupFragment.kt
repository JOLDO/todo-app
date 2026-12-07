package com.todo.todo_xml.auth

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.todo.todo_xml.base.BaseFragment
import com.todo.todo_xml.databinding.FragmentSignupBinding
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class SignupFragment : BaseFragment<FragmentSignupBinding>(FragmentSignupBinding::inflate) {

    private val viewModel: SignupViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.signupButton.setOnClickListener {
            viewModel.signup(
                binding.emailInput.text.toString(),
                binding.passwordInput.text.toString(),
                binding.nicknameInput.text.toString(),
            )
        }

        viewModel.state.collectUiState(
            onLoading = { loading -> binding.signupButton.isEnabled = !loading },
            onSuccess = {
                Toast.makeText(requireContext(), "회원가입 완료. 로그인하세요.", Toast.LENGTH_SHORT).show()
                findNavController().popBackStack()
            },
        )
    }
}

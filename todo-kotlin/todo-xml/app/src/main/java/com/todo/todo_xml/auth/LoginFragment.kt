package com.todo.todo_xml.auth

import android.os.Bundle
import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnAttach
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.todo.todo_xml.R
import com.todo.todo_xml.base.BaseFragment
import com.todo.todo_xml.databinding.FragmentLoginBinding
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class LoginFragment : BaseFragment<FragmentLoginBinding>(FragmentLoginBinding::inflate) {   //FragmentLoginBinding::inflate가 알아서 fragment_login.xml을 씀

    private val viewModel: LoginViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val padding = view.paddingTop
        ViewCompat.setOnApplyWindowInsetsListener(view) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            v.setPadding(padding + systemBars.left, padding + systemBars.top, padding + systemBars.right, padding + maxOf(systemBars.bottom, ime.bottom))
            insets
        }
        view.doOnAttach { ViewCompat.requestApplyInsets(it) }   //화면이 창에 붙는 순간 시스템에 바 높이(insets)를 다시 보내달라고 요청해서 위 리스너를 실행시킴, 나중에 붙는 화면(프레그먼트)은 이게 없으면 바 높이를 못 받아 패딩이 안 들어감

        binding.loginButton.setOnClickListener {
            viewModel.login(
                binding.emailInput.text.toString(),
                binding.passwordInput.text.toString(),
            )
        }

        binding.goSignupButton.setOnClickListener {
            findNavController().navigate(R.id.action_login_to_signup)
        }

        viewModel.state.collectUiState(
            onLoading = { loading -> binding.loginButton.isEnabled = !loading },
            onSuccess = {
                //앱이 꺼져있을때 알림을 누르면 Firebase가 시작화면인 AuthActivity를 열고, data를 넣어준다.
                //requireActivity().intent.extras로 AuthActivity가 받은 data를 MainActivity로 보내기 위해(그렇게 되면 oncreate에서 openTodoDetail함수로 인해 할일 상세화면으로 이동)
                findNavController().navigate(R.id.action_login_to_main, requireActivity().intent.extras)
                requireActivity().finish()
            },
        )
    }
}

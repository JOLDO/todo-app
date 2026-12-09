package com.todo.todo_xml.user

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.Toast
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.todo.todo_xml.AuthActivity
import com.todo.todo_xml.base.BaseActivity
import com.todo.todo_xml.base.BaseFragment
import com.todo.todo_xml.base.formatDateTime
import com.todo.todo_xml.databinding.FragmentMyPageBinding
import com.todo.todo_xml.kiosk.Kiosk
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MyPageFragment : BaseFragment<FragmentMyPageBinding>(FragmentMyPageBinding::inflate) {

    private val viewModel: MyPageViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel.load()

        binding.saveNicknameButton.setOnClickListener {
            viewModel.updateNickname(binding.nicknameInput.text.toString())
        }

        binding.changePasswordButton.setOnClickListener {
            viewModel.changePassword(
                binding.currentPasswordInput.text.toString(),
                binding.newPasswordInput.text.toString(),
            )
        }

        binding.withdrawButton.setOnClickListener { showWithdrawDialog() }

        binding.statsButton.setOnClickListener {
            findNavController().navigate(MyPageFragmentDirections.actionMyPageToTodoStats())
        }

        val kioskDevice = Kiosk.isKioskDevice() //하드웨어가 켜질때 받아온 키오스크 모드 인지
        binding.kioskSettingCheck.isChecked = Kiosk.isKioskSetting()    //하드웨어에 키오스크 설정(네비바 제거) 지금 적용되었는지
        binding.kioskDeviceCheck.isChecked = kioskDevice
        binding.kioskModeCheck.isChecked = Kiosk.isOn(requireContext()) //startLockTask() 적용 여부
        binding.kioskModeCheck.isEnabled = !kioskDevice
        binding.kioskModeText.setTextColor(if (kioskDevice) Color.RED else Color.parseColor("#FF9800"))
        binding.navBarCheck.isChecked = Kiosk.isNavBarVisible(requireContext()) //쉐어드에 값이 네비바 보이게 저장되었는지

        binding.kioskSettingCheck.setOnClickListener {
            binding.kioskSettingCheck.isChecked = Kiosk.isKioskSetting()
            showKioskSettingDialog()
        }

        binding.kioskModeCheck.setOnClickListener {
            if (binding.kioskModeCheck.isChecked) {
                Kiosk.start(requireActivity())
            } else {
                Kiosk.stop(requireActivity())
            }
            (requireActivity() as BaseActivity<*>).applySystemBars()
        }

        binding.navBarCheck.setOnClickListener {
            Kiosk.setNavBarVisible(requireContext(), binding.navBarCheck.isChecked)
            (requireActivity() as BaseActivity<*>).applySystemBars()
        }

        viewModel.state.collectUiState(
            onLoading = { loading ->
                binding.saveNicknameButton.isEnabled = !loading
                binding.changePasswordButton.isEnabled = !loading
                binding.withdrawButton.isEnabled = !loading
            },
            onSuccess = { user ->
                binding.emailText.text = user.email
                binding.createdAtText.text = "가입일 ${formatDateTime(user.createdAt)}"
                binding.nicknameInput.setText(user.nickname)
            },
        )

        viewModel.message.collectOnStarted { message ->
            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
        }

        viewModel.loggedOut.collectOnStarted {
            startActivity(Intent(requireContext(), AuthActivity::class.java))
            requireActivity().finish()
        }
    }

    private fun showKioskSettingDialog() {
        val kioskSetting = Kiosk.isKioskSetting()
        val title = if (kioskSetting) "키오스크 해제" else "키오스크 설정"
        val mainkeys = if (kioskSetting) "0" else "1"
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(title)
            .setMessage(
                "PC에서 아래 명령어를 입력하세요.\n\n" +
                    "adb root\n" +
                    "adb shell setprop persist.sys.phh.mainkeys $mainkeys\n" +
                    "adb shell getprop persist.sys.phh.mainkeys\n" +
                    "adb reboot"
            )
            .setPositiveButton("닫기") { _, _ ->
                binding.kioskSettingCheck.isChecked = Kiosk.isKioskSetting()
            }
            .show()
    }

    private fun showWithdrawDialog() {
        val padding = (24 * resources.displayMetrics.density).toInt()
        val passwordInput = EditText(requireContext()).apply {
            hint = "비밀번호"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        val container = FrameLayout(requireContext()).apply {
            setPadding(padding, 0, padding, 0)
            addView(passwordInput)
        }
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("회원 탈퇴")
            .setMessage("할일, 대화, 알림이 모두 삭제되고 되돌릴 수 없습니다.\n비밀번호를 입력하세요.")
            .setView(container)
            .setNegativeButton("취소", null)
            .setPositiveButton("탈퇴") { _, _ -> viewModel.withdraw(passwordInput.text.toString()) }
            .show()
    }
}

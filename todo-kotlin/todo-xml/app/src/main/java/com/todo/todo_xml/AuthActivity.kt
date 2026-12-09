package com.todo.todo_xml

import android.content.Intent
import android.os.Bundle
import androidx.core.view.ViewCompat
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.todo.todo_xml.auth.AuthRepository
import com.todo.todo_xml.base.BaseActivity
import com.todo.todo_xml.databinding.ActivityAuthBinding
import com.todo.todo_xml.kiosk.Kiosk
import com.todo.todo_xml.network.TokenStore
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class AuthActivity : BaseActivity<ActivityAuthBinding>(ActivityAuthBinding::inflate) {

    @Inject
    lateinit var tokenStore: TokenStore

    @Inject
    lateinit var authRepository: AuthRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets -> insets } //패딩을 주지 않고 화면 가득 채움
        if (Kiosk.isKioskDevice()) {    //하드웨어 켜질때 받아온 네비바 제거 할지
            Kiosk.start(this)   //키오스크 소프트한 모드 적용
        }
        if (tokenStore.accessToken != null) {
            goMainActivity()
            return
        }
        binding.root.isVisible = false  //화면이 안보이게
        lifecycleScope.launch {
            try {
                authRepository.refresh()    //토큰 갱신
                goMainActivity()    //갱신되면 메인액티비티로(로그인된 상태로 인식)
            } catch (e: Exception) {
                binding.root.isVisible = true   //갱신 실패시 화면 보이게
            }
        }
    }

    private fun goMainActivity() {
        val mainIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP   //메인이 중복으로 뜨지 않게 하기 위해
            putExtras(intent)   //AuthActivity시작때 받아온 Intent를 담아서 메인으로 보낸다.
        }
        startActivity(mainIntent)
        finish()
    }
}

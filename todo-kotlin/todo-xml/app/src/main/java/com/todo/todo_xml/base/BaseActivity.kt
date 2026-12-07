package com.todo.todo_xml.base

import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.viewbinding.ViewBinding
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

abstract class BaseActivity<VB : ViewBinding>(
    private val inflate: (LayoutInflater) -> VB,
) : AppCompatActivity() {

    protected lateinit var binding: VB

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()  //앱을 상단바 위까지, 하단바 밑까지(화면 사이즈만큼) 채워서 그림,
        binding = inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->   //가장 외부 영역
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())    //시스템바와 키보드가 올라온 크기중 큰 값 만큼
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)  //패딩을 줘서 하단바, 상단바의 크기만큼 상하좌우 패딩(안쪽으로 줄임)을 줌
            insets
        }
    }

    protected fun <T> Flow<T>.collectOnStarted(block: (T) -> Unit) {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                collect { block(it) }
            }
        }
    }

    protected fun <T> Flow<UiState<T>>.collectUiState(
        onLoading: (Boolean) -> Unit = {},
        onError: (String) -> Unit = { message ->
            Toast.makeText(this@BaseActivity, message, Toast.LENGTH_SHORT).show()   //onError를 사용안하면 기본으로 토스트
        },
        onSuccess: (T) -> Unit,
    ) {
        collectOnStarted { state ->
            onLoading(state is UiState.Loading)

            when (state) {
                UiState.Idle -> Unit
                UiState.Loading -> Unit
                is UiState.Success -> onSuccess(state.data)
                is UiState.Error -> onError(state.message)
            }
        }
    }
}

package com.todo.todo_xml.base

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.viewbinding.ViewBinding
import com.todo.todo_xml.R
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

abstract class BaseFragment<VB : ViewBinding>(  //꺽쇠는 타입을 받아옴(VB), 해당 타입은 ViewBinding이어야 함
    private val inflate: (LayoutInflater, ViewGroup?, Boolean) -> VB,
) : Fragment() {

    private var _binding: VB? = null
    protected val binding: VB get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = inflate(inflater, container, false)
        return binding.root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    protected fun <T> Flow<T>.collectOnStarted(block: (T) -> Unit) {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                collect { block(it) }
            }
        }
    }

    protected fun <T> Flow<UiState<T>>.collectUiState(
        onLoading: (Boolean) -> Unit = {},
        onSuccess: (T) -> Unit,
    ) {
        val progress = binding.root.findViewById<View>(R.id.progress)
        val errorText = binding.root.findViewById<TextView>(R.id.errorText)
        collectOnStarted { state ->
            val loading = state is UiState.Loading
            progress.isVisible = loading
            errorText.isVisible = state is UiState.Error
            onLoading(loading)

            when (state) {
                UiState.Idle -> Unit
                UiState.Loading -> Unit
                is UiState.Success -> onSuccess(state.data)
                is UiState.Error -> errorText.text = state.message
            }
        }
    }
}

package com.todo.todo_xml.base

import android.graphics.Color
import android.graphics.Rect
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MotionEvent
import android.widget.EditText
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.viewbinding.ViewBinding
import com.todo.todo_xml.kiosk.Kiosk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

abstract class BaseActivity<VB : ViewBinding>(
    private val inflate: (LayoutInflater) -> VB,
) : AppCompatActivity() {

    protected lateinit var binding: VB

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            //색을 투명으로 해서 배경색과 맞추려고 상태바와 네비바 둘다(배경색만)    //아래의 padding만큼(상태바, 네비바와 겹치지 않게) 화면을 그리기때문에 이것만으론 화면의 색과 맞추진 못함
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),    //첫번째 인자는 상태바의 배경색을 밝게, 아이콘을 어둡게하고(실제 쓰는 건 첫번째 인자), 두번째 인자는 첫번째 인자(아이콘 어둡게) 못하는 옛날 안드로이드에서 대신 쓰는 배경색
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )  //앱을 상단바 위까지, 하단바 밑까지(화면 사이즈만큼) 채워서 그림,
        binding = inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->   //가장 외부 영역
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, maxOf(systemBars.bottom, ime.bottom))  //시스템바와 키보드가 올라온 크기중 큰 값 만큼, 패딩을 줘서 하단바, 상단바의 크기만큼 상하좌우 패딩(안쪽으로 줄임)을 줌
            insets
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {  //앱이 화면에 올라왔을때
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) applySystemBars()
    }

    fun applySystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE  //스와이프 해서 시스템바 나오도록 함
        if (Kiosk.isOn(this)) { //Kiosk.startLockTask()가 적용되었을때
            controller.show(WindowInsetsCompat.Type.statusBars())
            controller.hide(WindowInsetsCompat.Type.navigationBars())
        } else {
            controller.hide(WindowInsetsCompat.Type.statusBars())
            if (Kiosk.isNavBarVisible(this)) {  //네비바를 보이게 쉐어드에 저장되어있는지
                controller.show(WindowInsetsCompat.Type.navigationBars())
                controller.isAppearanceLightNavigationBars = true   //하단바 아이콘 색을 어둡게
            } else {
                controller.hide(WindowInsetsCompat.Type.navigationBars())
                controller.isAppearanceLightNavigationBars = false  //하단바 아이콘 색을 밝게
            }
        }
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean { //화면 터치는 어느 뷰로 가든 모두 Activity의 이 함수를 먼저 지나감
        val focused = currentFocus  //커서가 있는 뷰
        if (ev.action == MotionEvent.ACTION_DOWN && focused is EditText) {  //손가락이 닿은 순간 && 커서가 있는 뷰가 EditText일때
            val area = Rect()
            focused.getGlobalVisibleRect(area)  //입력창이 차지하는 사각형
            if (!area.contains(ev.x.toInt(), ev.y.toInt())) {   //입력창이 차지하는 사각형에 닿은 포인트가 포함되지 않으면
                WindowCompat.getInsetsController(window, focused).hide(WindowInsetsCompat.Type.ime())   //키보드를 내리고
                focused.clearFocus()    //포커스를 잃음
            }
        }
        return super.dispatchTouchEvent(ev)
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

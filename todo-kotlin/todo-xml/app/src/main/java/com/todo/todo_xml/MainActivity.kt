package com.todo.todo_xml

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.NavigationUI
import androidx.navigation.ui.setupWithNavController
import com.todo.todo_xml.base.BaseActivity
import com.todo.todo_xml.databinding.ActivityMainBinding
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : BaseActivity<ActivityMainBinding>(ActivityMainBinding::inflate) {

    private val viewModel: MainViewModel by viewModels()

    private val notificationPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}  //알림 권한 창을 띄우는 도구 등록

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {    //안드로이드 13이상 이상은 권한 필요
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)   //알림 권한 창 실행
        }

        val navController = (supportFragmentManager.findFragmentById(R.id.nav_host) as NavHostFragment).navController
        val toolbar = binding.toolbar
        val bottomNav = binding.bottomNav

        val appBarConfiguration = AppBarConfiguration(  //최상위 화면 목록(여기에 목록에 있으면 최상위라 화살표 뒤로가기가 안나옴)
            setOf(
                R.id.todoListFragment,  //nav_graph.xml의 fragment의 id
                R.id.chatFragment,
                R.id.notificationFragment,
                R.id.myPageFragment
            )
        )
        toolbar.setupWithNavController(navController, appBarConfiguration)  //nav_graph의 각 프레그먼트 라벨을 출력 그리고 화살표 제거 리스트
        bottomNav.setupWithNavController(navController) //item id와 같은 id의 nav_graph 화면으로 이동 + 현재 화면의 탭에 선택 표시
        bottomNav.setOnItemSelectedListener { item ->   //다른 탭버튼 눌렀을때
            NavigationUI.onNavDestinationSelected(item, navController)  //그 탭에서 마지막으로 보던 화면으로 이동
            true    //복원된 화면 id(todoDetailFragment)가 탭 id(todoListFragment)와 달라도 누른 탭에 선택 표시 (false면 이전 탭에 표시가 남음)
        }
        bottomNav.setOnItemReselectedListener { item -> //같은 탭버튼 눌렀을때
            navController.popBackStack(item.itemId, false)  //탭 item의 목적지 id ,목록 화면은 남기고, 뒤에 덮힌 화면만 닫음
        }

        navController.addOnDestinationChangedListener { _, _, _ ->  //화면이 바뀔때마다
            viewModel.refreshUnreadCount()  //개수 새로 계산
        }

        viewModel.sessionExpired.collectOnStarted {
            Toast.makeText(this, "로그인이 만료되었습니다. 다시 로그인하세요.", Toast.LENGTH_SHORT).show()
            goAuthActivity()
        }

        viewModel.unreadCount.collectOnStarted { count ->
            val badge = bottomNav.getOrCreateBadge(R.id.notificationFragment)   //하단탭에 뱃지 생성
            badge.number = count.toInt()    //안읽은 갯수
            badge.isVisible = count > 0 //갯수가 있으면 표시
        }

        ViewCompat.setOnApplyWindowInsetsListener(bottomNav) { view, insets ->  //키보드가 올라오면 insets(화면 가장자리에서 시스템이 가리는 영역(상단바, 하단 내비게이션 바, 키보드))가 바뀜
            view.isVisible = !insets.isVisible(WindowInsetsCompat.Type.ime())   //키보드가 나오면 !true이므로 false가 되어 탭바 숨김
            view.updatePadding(bottom = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom)  //하단 탭 아래에 하단바 높이만큼 여백을 줌(높이가 wrap_content인 경우는 크기가 내용에 맞추기때문에 뷰가 패딩만큼 올라감)
            insets
        }

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->   //메인엑티비티의 최상위 뷰
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars()) //시스템바 높이 만큼
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())   //키보드 크기 만큼
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, ime.bottom)  //키보드가 없을때는 화면 가장 아래까지 그림
            insets
        }

        openTodoDetail(intent)

        toolbar.inflateMenu(R.menu.toolbar_menu)    //툴바에 메뉴 집어넣음
        toolbar.setOnMenuItemClickListener { item ->    //item 클릭리스너
            when (item.itemId) {
                R.id.logout -> {
                    viewModel.logout()
                    true
                }
                else -> false
            }
        }

        viewModel.state.collectUiState (
            onLoading = { loading -> toolbar.menu.findItem(R.id.logout).isEnabled = !loading },
            onError = { message ->
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
                goAuthActivity()
            },
            onSuccess = {
                goAuthActivity()
            },
        )
    }

    //이미 떠있는 Activity에 알림을 눌러서(pendingIntent로 Activity를 호출 하지만, singletop이라서 onNewIntent함수로 intent만 주입받는데
    // 거기에 값이 실려오는데 todoId를 키로 하는 할일 id를 읽어옴
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openTodoDetail(intent)
    }

    private fun openTodoDetail(intent: Intent) {
        intent.getStringExtra(EXTRA_NOTIFICATION_ID)?.toLongOrNull()?.let { notificationId ->
            intent.removeExtra(EXTRA_NOTIFICATION_ID)
            viewModel.markNotificationRead(notificationId)
        }
        val todoId = intent.getStringExtra(EXTRA_TODO_ID)?.toLongOrNull() ?: return
        intent.removeExtra(EXTRA_TODO_ID)   //실려온 값을 제거
        val navController = (supportFragmentManager.findFragmentById(R.id.nav_host) as NavHostFragment).navController
        navController.navigate(NavGraphDirections.actionGlobalTodoDetail(todoId = todoId))  //할일 상세 화면으로 이동
    }

    private fun goAuthActivity() {
        startActivity(Intent(this, AuthActivity::class.java))
        finish()
    }

    companion object {
        const val EXTRA_TODO_ID = "todoId"
        const val EXTRA_NOTIFICATION_ID = "notificationId"
    }
}

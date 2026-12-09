package com.todo_app.todo_flutter

import android.app.ActivityManager
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowInsets
import android.view.WindowInsetsController
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel

class MainActivity : FlutterActivity() {
    override fun configureFlutterEngine(flutterEngine: FlutterEngine) { //플러터 엔진이 준비될때 한번 실행됨
        super.configureFlutterEngine(flutterEngine)
        //MethodChannel: Dart 코드와 Kotlin 코드가 서로 함수를 부를 수 있게 이어 주는 통로
        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, "kiosk").setMethodCallHandler { call, result ->
            val devicePolicyManager = getSystemService(DevicePolicyManager::class.java) //기기 관리 기능을 쓰는 객체
            val admin = ComponentName(this, MyAdminReceiver::class.java)    //이 앱이 기기 소유자라는 증명(com.todo_app.todo_flutter/.MyAdminReceiver이 들어감)
            //adb shell dpm set-device-owner com.todo_app.todo_flutter/.MyAdminReceiver로 소유자로 지정했기 때문에 true가 됨
            // (소유자 지정을 안했으면 devicePolicyManager 명령어에서 앱이 꺼짐)
            val isOwner = devicePolicyManager.isDeviceOwnerApp(packageName)
            when (call.method) {
                //dart의 lib/kiosk/kiosk_channel에서 값을 보내주면 kotlin의 MainActivity에서 실행
                //키오스크 모드 소프트 적용은 "start"(알림창 안나오고, 하단바의 홈, 최근앱 없앰)로 스와이프는 막을 수 없음 그래서 상단바는 화면과 겹치지 않게 투명색으로
                //키오스크 모드 하드 적용은 "start" + adb 설정
                //모드 적용 전용
                "start" -> {    //소프트한 키오스크 적용(알림창 안나오고, 하단바의 홈, 최근앱 없앰), 대신 스와이프로 시스템 바 보이는건 막을수 없음
                    if (isOwner) {
                        devicePolicyManager.setLockTaskPackages(admin, arrayOf(packageName))    //잠금 허용 앱 목록에 이 앱(com.todo_app.todo_flutter)을 넣음(이게 있어야 확인창 없이 바로 잠기고, 뒤로+최근을 길게 눌러도 안 풀림)
                        devicePolicyManager.setLockTaskFeatures(admin, DevicePolicyManager.LOCK_TASK_FEATURE_GLOBAL_ACTIONS)  //잠긴 동안 홈·최근 앱·알림를 전부 끔
                        devicePolicyManager.setStatusBarDisabled(admin, true)   //상태바를 쓸어내려도 알림창이 안 열림
                    }
                    startLockTask() //앱을 화면에 고정, 기기 소유자면 확인창 없이 바로 잠기고 못 나감, 아니면 "앱을 고정할까요?" 확인창이 뜸(뒤로+최근 길게 누르면 풀림)
                    window.insetsController?.let { hideSystemBars(it, true) }
                    result.success(null)    //lib/kiosk/kiosk_channel의 호출한 곳으로 응답을 줌
                }
                "stop" -> { //소프트한 키오스크 해제
                    stopLockTask()  //화면 고정을 풀어서 홈·최근 앱으로 나갈 수 있게 됨
                    if (isOwner) {
                        devicePolicyManager.setStatusBarDisabled(admin, false)  //상태바를 쓸어내리면 알림창이 열리게 함(자동으로 안풀려서)
                        devicePolicyManager.setLockTaskPackages(admin, arrayOf())   //키오스크모드를 켠 후 앱을 다시 설치했을때 잠금이 예전 화면에 남아있어서 앱이 꺼지는데 그걸 막기 위해 예전화면의 것을 비움
                    }
                    window.insetsController?.let { hideSystemBars(it, false) }
                    result.success(null)
                }
                "setNavBarVisible" -> {
                    val visible = call.arguments as Boolean //dart에서 받아올 값의 타입을 지정
                    getSharedPreferences("kiosk", MODE_PRIVATE).edit().putBoolean("navBarVisible", visible).apply()
                    val activityManager = getSystemService(ActivityManager::class.java)
                    val kioskOn = activityManager.lockTaskModeState != ActivityManager.LOCK_TASK_MODE_NONE
                    window.insetsController?.let { hideSystemBars(it, kioskOn) }
                    result.success(null)
                }

                //ui 표시 전용
                "isOn" -> { //startLockTask() 함수가 적용되었는지
                    val activityManager = getSystemService(ActivityManager::class.java) //실행 중인 앱, 화면 상태를 알려주는 객체
                    result.success(activityManager.lockTaskModeState != ActivityManager.LOCK_TASK_MODE_NONE)    //LOCK_TASK_MODE_NONE(잠금 없음)이 아니면 잠긴 상태라 true를 보냄, startLockTask()함수가 작동중인지 봄
                }
                "isKioskDevice" -> {    //키오스크 모드로 부팅된 상황인진 확인
                    val process = Runtime.getRuntime().exec("getprop qemu.hw.mainkeys")
                    val mainkeys = process.inputStream.bufferedReader().readText().trim()
                    result.success(mainkeys == "1") //1이 적용
                }
                "isKioskSetting" -> {   //키오스크 모드 adb 설정 확인
                    val process = Runtime.getRuntime().exec("getprop persist.sys.phh.mainkeys")
                    val mainkeys = process.inputStream.bufferedReader().readText().trim()
                    result.success(mainkeys == "1") //1이 적용
                }
                "isNavBarVisible" -> {
                    result.success(getSharedPreferences("kiosk", MODE_PRIVATE).getBoolean("navBarVisible", true))
                }
                else -> result.notImplemented()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.viewTreeObserver.addOnPreDrawListener {
            if (window.navigationBarColor != Color.TRANSPARENT) {
                applySystemBars()
            }
            true
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {  //앱이 화면에 올라왔을때
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) return
        applySystemBars()
    }

    private fun applySystemBars() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        val controller = window.insetsController ?: return
        controller.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE    //스와이프 해서 시스템바 나오도록 함
        val activityManager = getSystemService(ActivityManager::class.java)
        val kioskOn = activityManager.lockTaskModeState != ActivityManager.LOCK_TASK_MODE_NONE
        hideSystemBars(controller, kioskOn)
    }

    private fun hideSystemBars(controller: WindowInsetsController, kioskOn: Boolean) {
        //위 바만 없앰(아래가 검은 색으로 칠해져서 색 설정을 같이 함)
        window.setDecorFitsSystemWindows(false)  //false일때 시스템화면이 덮힘 + 그리고 하단바의 색을 배경 아래쪽 색과 맞춤(상단바는 알아서 맞춰짐)
//        window.navigationBarColor = Color.argb(0x40, 0, 0, 0) //위 아래 바 색상 같게
        window.navigationBarColor = Color.TRANSPARENT   //네비바가 보이게 설정은 한 상태에서 덮이게 해서 뒤쪽에 아래 배경색을 네비바 자리까지 색칠한 후 투명으로 보이게 만듦
        if(kioskOn) {
            //상단바 보이도록(상단바를 스와이로 내려 오는걸로 하면 보기 안좋아서 미리 보이게 해서 변화가 생기지 않도록 했고,
            //더 중요한 이유는 상단바에 아무것도 없을때 스와이프해서 여러번 터치 하면 상단바가 고정이 되어서 화면에 남게됨)
            controller.show(WindowInsets.Type.statusBars()) //위 바만 보이게
            controller.hide(WindowInsets.Type.navigationBars())   //아래 바만 없앰
            window.statusBarColor = Color.TRANSPARENT   //하단바와 같은 이유로 배경이 상단바 위까지 색칠된 후 상단바를 투명으로 해서 배경색이 보이도록 함

            controller.setSystemBarsAppearance( //시스템바(상단바·하단바)의 아이콘 색을 정함, 여기서는 상단바만 바꿈, 바 배경색은 안 바뀜(배경은 statusBarColor·navigationBarColor가 정함)
                WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS,    //켤 값: APPEARANCE_LIGHT_STATUS_BARS면 아이콘을 검은색으로, 0이면 흰색(기본값)으로
                WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS     //바꿀 대상: 상단바 아이콘 색 설정만 바꾸고 다른 설정(하단바 버튼 색 등)은 그대로 둠
            )
//            controller.hide(WindowInsets.Type.systemBars()) //둘다 없앰
        } else {
            controller.hide(WindowInsets.Type.statusBars()) //위 바만 없앰
            val navBarVisible = getSharedPreferences("kiosk", MODE_PRIVATE).getBoolean("navBarVisible", true)
            val navIconAppearance: Int
            if (navBarVisible) {
                controller.show(WindowInsets.Type.navigationBars()) //하단 바만 없앰
                navIconAppearance = WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS //아이콘 어둡게
            } else {
                controller.hide(WindowInsets.Type.navigationBars())
                navIconAppearance = 0   //아이콘 어둡게 하는걸 끔(밝게)
            }
            window.isNavigationBarContrastEnforced = false  //하단 네비바에 자동으로 반투명 회색망을 깔지 못하게 함(기본으로 회색 반투명 막을 깐다)
            controller.setSystemBarsAppearance(
                navIconAppearance,
                WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
            )
        }
    }
}

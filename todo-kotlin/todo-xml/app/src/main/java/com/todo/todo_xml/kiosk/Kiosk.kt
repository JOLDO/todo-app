package com.todo.todo_xml.kiosk

import android.app.Activity
import android.app.ActivityManager
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context

object Kiosk {
    //키오스크 모드 소프트 적용은 start()(알림창 안나오고, 하단바의 홈, 최근앱 없앰)로 스와이프는 막을 수 없음 그래서 상단바는 화면과 겹치지 않게 투명색으로
    //키오스크 모드 하드 적용은 start() + adb 설정
    //모드 적용 전용
    fun start(activity: Activity) { //소프트한 키오스크 적용(알림창 안나오고, 하단바의 홈, 최근앱 없앰), 대신 스와이프로 시스템 바 보이는건 막을수 없음
        val devicePolicyManager = activity.getSystemService(DevicePolicyManager::class.java)    //기기 관리 기능을 쓰는 객체
        val admin = ComponentName(activity, MyAdminReceiver::class.java)    //이 앱이 기기 소유자라는 증명(com.todo.todo_xml/.kiosk.MyAdminReceiver이 들어감)

        //adb shell dpm set-device-owner com.todo.todo_xml/.kiosk.MyAdminReceiver로 소유자로 지정했기 때문에 true가 됨
        // (소유자 지정을 안했으면 devicePolicyManager 명령어에서 앱이 꺼짐)
        if (devicePolicyManager.isDeviceOwnerApp(activity.packageName)) {
            devicePolicyManager.setLockTaskPackages(admin, arrayOf(activity.packageName))   //잠금 허용 앱 목록에 이 앱(com.todo.todo_xml)을 넣음(이게 있어야 확인창 없이 바로 잠기고, 뒤로+최근을 길게 눌러도 안 풀림)
            devicePolicyManager.setLockTaskFeatures(admin, DevicePolicyManager.LOCK_TASK_FEATURE_GLOBAL_ACTIONS)    //잠긴 동안 홈·최근 앱·알림를 전부 끔
            devicePolicyManager.setStatusBarDisabled(admin, true)   //상태바를 쓸어내려도 알림창이 안 열림
        }
        activity.startLockTask()    //앱을 화면에 고정, 기기 소유자면 확인창 없이 바로 잠기고 못 나감, 아니면 "앱을 고정할까요?" 확인창이 뜸(뒤로+최근 길게 누르면 풀림)
    }

    fun stop(activity: Activity) {   //소프트한 키오스크 해제
        activity.stopLockTask() //화면 고정을 풀어서 홈·최근 앱으로 나갈 수 있게 됨
        val devicePolicyManager = activity.getSystemService(DevicePolicyManager::class.java)
        val admin = ComponentName(activity, MyAdminReceiver::class.java)
        if (devicePolicyManager.isDeviceOwnerApp(activity.packageName)) {
            devicePolicyManager.setStatusBarDisabled(admin, false)  //상태바를 쓸어내리면 알림창이 열리게 함(자동으로 안풀려서)
            devicePolicyManager.setLockTaskPackages(admin, arrayOf())   //키오스크모드를 켠 후 앱을 다시 설치했을때 잠금이 예전 화면에 남아있어서 앱이 꺼지는데 그걸 막기 위해 예전화면의 것을 비움
        }
    }

    fun isOn(context: Context): Boolean {   //startLockTask() 적용 여부
        val activityManager = context.getSystemService(ActivityManager::class.java)
        return activityManager.lockTaskModeState != ActivityManager.LOCK_TASK_MODE_NONE
    }

    fun isKioskDevice(): Boolean {  //하드웨어가 켜질때 받아온 키오스크 모드 인지
        return getProp("qemu.hw.mainkeys") == "1"
    }

    fun isKioskSetting(): Boolean { //하드웨어에 키오스크 설정(네비바 제거) 지금 적용되었는지
        return getProp("persist.sys.phh.mainkeys") == "1"
    }

    fun isNavBarVisible(context: Context): Boolean {    //쉐어드에 값이 네비바 보이게 저장되었는지
        return context.getSharedPreferences("kiosk", Context.MODE_PRIVATE).getBoolean("navBarVisible", true)
    }

    fun setNavBarVisible(context: Context, visible: Boolean) {  //쉐어드에 네비바 보이게 할지 값 저장
        context.getSharedPreferences("kiosk", Context.MODE_PRIVATE).edit().putBoolean("navBarVisible", visible).apply()
    }

    private fun getProp(name: String): String { //prop에서 읽어오는 값
        val process = Runtime.getRuntime().exec(arrayOf("getprop", name))
        return process.inputStream.bufferedReader().readText().trim()
    }
}

package com.todo_app.todo_flutter

import android.app.admin.DeviceAdminReceiver

//android/app/src/main/res/xml/device_admin.xml : 관리자로서 어떤 권한을 쓸지 적는 목록

//manifest에 application에 testonly true(리눅스 명령어로 기기 소유자 풀수 있게하려고), 리시버 등록
/*
<receiver
    android:name=".MyAdminReceiver"
    android:exported="true" //지금 이 앱 밖(안드로이드 시스템)에서 이 클래스를 부를 수 있게 함
    android:permission="android.permission.BIND_DEVICE_ADMIN">  //이 클래스를 부를수 있는건 시스템 뿐
    <meta-data
        android:name="android.app.device_admin"
        android:resource="@xml/device_admin" />
    <intent-filter>
        <action android:name="android.app.action.DEVICE_ADMIN_ENABLED" />   //관리자로 지정되었다는 시스템 신호를 받겠다는 표시
    </intent-filter>
</receiver>
*/

/*
 - dpm remove-active-admin으로 기기 소유자를 직접 풀었을 때
  - 앱을 삭제했다가 다시 설치했을 때
  - 폰을 공장 초기화했을 때는 이 명령어 들을 한번더 실행해줘야 된다

1. 폰 연결 확인
  adb devices
  - 폰이 한 줄 나오면 OK예요. 안 나오면 무선 디버깅부터 다시 연결해요.

  2. 계정 확인
  adb shell dumpsys account | grep "Account {"
  - 아무것도 안 나오면 OK → 3번으로 가요.
  - Account {name=...@gmail.com, type=com.google} 같은 줄이 나오면 폰의 설정 > 계정에서 그 계정을 삭제하고 다시 확인해요.

  3. 사용자 확인
  adb shell pm list users
  - UserInfo{0:...} 한 줄만 나오면 OK예요. 게스트 같은 사용자가 더 있으면 지정이 거부돼요.

  4. 새 앱 설치
  - IDE에서 ■로 멈추고 ▶로 다시 실행해요. AndroidManifest.xml이 바뀌어서 다시 설치해야 receiver가 폰에 등록돼요.

  5. 기기 소유자 지정
  adb shell dpm set-device-owner com.todo_app.todo_flutter/.MyAdminReceiver
  - 성공하면 Success: Device owner set to package ComponentInfo{com.todo_app.todo_flutter/com.todo_app.todo_flutter.MyAdminReceiver}가 나와요.
  - 실패하면 나온 메시지를 그대로 붙여 주세요. 대부분 "accounts"(2번 문제)나 "users"(3번 문제) 얘기예요.

  6. 확인
  adb shell dumpsys device_policy | grep -i "device owner" -A 3
  - com.todo_app.todo_flutter가 보이면 끝이에요.

  되돌리기 (필요할 때):
  adb shell dpm remove-active-admin com.todo_app.todo_flutter/.MyAdminReceiver  //앱에 문제가 생겼을때 유선으로 꽂아서 이걸 적어서 되돌리는 최후의 수단

  기기에서 시스템 개발자 디버그시 루트 권한 사용 을 활성화 해야 adb root가 실행된다.
  adb root
  adb shell setprop persist.sys.phh.mainkeys 1      (네비바 제거)
  adb shell getprop persist.sys.phh.mainkeys
  adb reboot 를 터미널에서 해줘야 아래 네비바를 완전히 제거 가능하다.

  adb root
  adb shell setprop persist.sys.phh.mainkeys 0      (네비바 생성)
  adb shell getprop persist.sys.phh.mainkeys
  adb reboot
*/
class MyAdminReceiver : DeviceAdminReceiver()   //"이 앱이 기기 관리자 역할을 한다"고 알리는 신분증 같은 클래스

import 'dart:async';
import 'dart:convert';

import 'package:firebase_messaging/firebase_messaging.dart';
import 'package:flutter_local_notifications/flutter_local_notifications.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

final _plugin = FlutterLocalNotificationsPlugin();  //기기 알림창에 알림띄우는 객체

//알림 눌림 신호 통로, 값은 {"todoId":"5","notificationId":"12"}
// 듣는 곳(MainShell)이 생기기 전에 들어온 신호는 쌓아뒀다가 듣는 곳이 준비가 되면
final _tapController = StreamController<Map<String, dynamic>>();

const _channel = AndroidNotificationChannel(  //알림채널 정보
  'reminder', //채널 id
  '할일 알림',  //채널이름
  importance: Importance.high,  //중요도
);

Future<void> initNotifications() async {
  await _plugin.initialize( //알림객체 초기화
    settings: const InitializationSettings(
      //알림의 작은 아이콘(android/app/src/main/res/drawable/ic_notifications.xml)은 여기서 문자열로만 불러서 써서 빌드도구에서 리소스를 지워버림
      //그래서 안에 android/app/src/main/res/raw/keep.xml의 파일 안에서 사용해서 빌드도구가 이 아이콘 리소스를 지우지 못하게 함
      android: AndroidInitializationSettings('ic_notifications'),
    ),
    //앱이 떠있을때 서버에서 FCM메시지가 오면 알림을 안띄우고 앱에게 넘겨준다. 그리고 앱에서 알림을 띄움
    onDidReceiveNotificationResponse: (response) {  //앱이 켜져 있을 때 showNotification으로 띄운 알림을 누르면 불림
      final payload = response.payload; // 알림에 실어둔 문자열 '{"todoId":"5","notificationId":"12"}'
      if (payload != null) {
        _tapController.add(jsonDecode(payload) as Map<String, dynamic>);   // 문자열 → Map으로 바꿔서 통로에 넣음
      }
    },
  );
  await _plugin
      .resolvePlatformSpecificImplementation<
        AndroidFlutterLocalNotificationsPlugin
      >() //안드로이드용 객체를 꺼내고
      ?.createNotificationChannel(_channel);  //할일 알림(reminder) 채널을 안드로이드에 등록
  await FirebaseMessaging.instance.requestPermission(); //알림 권한 창을 띄움
  //백그라운드 상태에서 firebase가 알림을 띄움
  FirebaseMessaging.onMessageOpenedApp.listen((message) { // 백그라운드 상태에서 Firebase 알림을 눌러 앱이 올라오면 불림
    _tapController.add(message.data); // data를 통로에 넣음
  });

  //앱이 완전히 꺼져있을때 firebase가 알림을 눌러 켜진 경우
  final initialMessage = await FirebaseMessaging.instance.getInitialMessage();  //알림으로 켜지지 않았다면 null
  if (initialMessage != null) {
    _tapController.add(initialMessage.data);  // data를 통로에 넣음
  }
  //앱이 완전히 꺼져 있을 때 앱이 띄운 알림을 눌러 켜진 경우
  final launchDetails = await _plugin.getNotificationAppLaunchDetails();  // 앱이 어떻게 켜졌는지 정보
  final launchPayload = launchDetails?.notificationResponse?.payload; // 우리 알림으로 켜졌으면 실어둔 문자열
  if (launchDetails?.didNotificationLaunchApp == true && launchPayload != null) { // 알림을 눌러 켜졌고 실어둔 게 있으면
    _tapController.add(jsonDecode(launchPayload) as Map<String, dynamic>);
  }
}

Future<void> showNotification(RemoteMessage message) async {
  final id = int.tryParse(message.data['notificationId'] ?? '') ?? 0;

  await _plugin.show( //여기서 pendingIntent를 만들고 알림을 탭하면 실행을 한다
    id: id,
    title: message.notification?.title,
    body: message.notification?.body,
    notificationDetails: NotificationDetails(
      android: AndroidNotificationDetails(
        _channel.id,
        _channel.name,
        importance: Importance.high,
        priority: Priority.high,
      ),
    ),
    payload: jsonEncode(message.data),  //알림에 data를 문자열로 실어둠, 주로 앱이 켜져 있거나,앱이 완전히 꺼진후 우리가 띄운 알림으로 누른 경우다
  );
}

final messageReceivedProvider = StreamProvider.autoDispose<RemoteMessage>((
  ref,
) {
  return FirebaseMessaging.onMessage; //FCM 메시지(RemoteMessage: 제목, 내용, data의 todoId/notificationId)가 오는 통로
});


//알림을 누르는 경우는 4가지 (앱이 살아있고 앱이 띄운 알림 / 앱이 백그라운드에 있고 Firebase가 띄운 알림 / 앱이 꺼져있고 앱이 띄운 알림 / 앱이 꺼져있고 Firebase가 띄운 알림)
//4가지 경우 모두 누르면 data({"todoId":"5","notificationId":"12"})를 이 통로에 넣고,
//MainShell이 받아서 할일 상세로 이동 + 알림 읽음 처리
final notificationTapProvider = StreamProvider<Map<String, dynamic>>((ref) {  //autoDispose가 아니라서 계속 살려둠
  return _tapController.stream;
});

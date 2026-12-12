import 'package:cookie_jar/cookie_jar.dart';
import 'package:firebase_core/firebase_core.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:material_ui/material_ui.dart';

import 'kiosk/kiosk_channel.dart';
import 'network/dio_provider.dart';
import 'network/secure_cookie_storage.dart';
import 'notification/local_notification.dart';
import 'router.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();  //플러그인(path_provider)를 runApp전에 사용하기 위해 준비
  await Firebase.initializeApp(); //FCM 사용을 위한 초기화
  await setBaseUrl();
  await initNotifications();
  if (await isKioskDevice()) {  //하단 네비바 완전 제거 했는지 확인
    await startKiosk(); //키오스크 모드 작동
  }
  final cookieJar = PersistCookieJar( //쿠키 보관소(정보 저장)
    storage: SecureCookieStorage(), //암호화된 내부 저장소에 저장
  );

  runApp(ProviderScope(  //ProviderScope로 앱을 감쌌고, 이렇게 하면 Provider 객체를 ref로 프로바이더 사용 함수를 꺼내 쓸수 있음
    //cookieJarProvider는 비어 있는 자리(throw)라서, 여기서 만든 cookieJar를 넣어줌
    // → 앱 어디서든 ref.watch(cookieJarProvider)를 하면 이 cookieJar(리프레시 토큰 쿠키를 저장하는 보관소)가 나옴
    //provider의 값을 바꿔 끼우는 목록으로 원래 cookieJarProvider는 throw UnimplementedError()를 보내야 하지만,
    //cookieJar값을 씀(앱을 껐다 켜도 여기서 리프레시 토큰을 쿠키 보관소에서 읽어 읽어 넣어주기때문에 리프레시 가능)
    overrides: [cookieJarProvider.overrideWithValue(cookieJar)],
    child: const MyApp(),
  ));
}

class MyApp extends StatelessWidget {
  const MyApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp.router(
      debugShowCheckedModeBanner: false,  //화면 우측 상단의 디버그 태그 제거
      title: 'Todo',
      theme: ThemeData(
        colorScheme: ColorScheme.fromSeed(seedColor: Colors.deepPurple),  //seed색 하나로 앱 전체 색 세트(버튼·배경·에러 등)
      ),
      routerConfig: router,
      builder: (context, child) => Listener(  //child는 보이는 화면 전체, Listener는 화면 전체의 리스너  //즉, 현재 보는 화면에서의 화면 전체 리스너
        onPointerDown: (event) {    //손가락이 화면에 닫는 순간
          final focused = FocusManager.instance.primaryFocus; //지금 커서가 있는 입력창 위젯
          final box = focused?.context?.findRenderObject(); //그 포커스를 가진 위젯의 정보(모양)
          if (box is RenderBox) {
            final area = box.localToGlobal(Offset.zero) & box.size; //입력창의 왼쪽위(localToGlobal(Offset.zero)) & 입력창의 크기(box.size) => 입력창이 차지하는 사각형 찾음
            if (area.contains(event.position)) return;  //누른 곳이 위에서 찾은 사각형 안인지 확인
          }
          focused?.unfocus(); //입력창 밖을 누른 경우 포커스 잃음
        },
        child: child,
      ),
    );
  }
}

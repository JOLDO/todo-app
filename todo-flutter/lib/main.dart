import 'package:cookie_jar/cookie_jar.dart';
import 'package:firebase_core/firebase_core.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:material_ui/material_ui.dart';

import 'network/dio_provider.dart';
import 'network/secure_cookie_storage.dart';
import 'notification/local_notification.dart';
import 'router.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();  //플러그인(path_provider)를 runApp전에 사용하기 위해 준비
  await Firebase.initializeApp(); //FCM 사용을 위한 초기화
  await initNotifications();  //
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
      title: 'Todo',
      theme: ThemeData(
        colorScheme: ColorScheme.fromSeed(seedColor: Colors.deepPurple),  //seed색 하나로 앱 전체 색 세트(버튼·배경·에러 등)
      ),
      routerConfig: router,
    );
  }
}

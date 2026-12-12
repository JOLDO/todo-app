import 'package:cookie_jar/cookie_jar.dart';
import 'package:device_info_plus/device_info_plus.dart';
import 'package:dio/dio.dart';
import 'package:dio_cookie_manager/dio_cookie_manager.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import 'token_refresh_interceptor.dart';
import 'token_store.dart';

late final String baseUrl;

Future<void> setBaseUrl() async {
  final androidInfo = await DeviceInfoPlugin().androidInfo;
  if (androidInfo.isPhysicalDevice) {
    baseUrl = 'http://172.30.1.78:8080/';
  } else {
    baseUrl = 'http://10.0.2.2:8080/';
  }
}

final cookieJarProvider = Provider<PersistCookieJar>((ref) {   // PersistCookieJar를 꺼내주는 provider
  throw UnimplementedError();                                   // 그런데 여기서는 만들지 않고 에러를 던짐(파일 경로가 필요한데 프로바이더에선 await을 못서서 메인의 overrides로 바꾼다.)
});


final dioProvider = Provider((ref) {
  final tokenStore = ref.watch(tokenStoreProvider);
  final cookieJar = ref.watch(cookieJarProvider);
  final dio = Dio(BaseOptions(baseUrl: baseUrl));
  final refreshDio = Dio(BaseOptions(baseUrl: baseUrl));

  refreshDio.interceptors.add(CookieManager(cookieJar));

  dio.interceptors.add(CookieManager(cookieJar));
  dio.interceptors.add(
    InterceptorsWrapper(
      onRequest: (options, handler) {
        final token = tokenStore.accessToken;
        if (token != null) {
          options.headers['Authorization'] = 'Bearer $token';
        }
        handler.next(options);
      },
    ),
  );
  dio.interceptors.add(TokenRefreshInterceptor(dio, refreshDio, tokenStore));
  dio.interceptors.add(LogInterceptor(requestBody: true, responseBody: true));

  return dio;
});

import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../device/device_repository.dart';
import '../network/error_response.dart';
import 'auth_repository.dart';


/*
AsyncValue<boole> 상태
- AsyncData(false): 대기
- AsyncLoading(): 요청 중
- AsyncData(true): 로그인 성공
- AsyncError('비밀번호가 일치하지 않습니다.\n남은 시도: 4회', ...): 실패
*/
class LoginNotifier extends Notifier<AsyncValue<bool>> {  //AsyncValue<boole>형태의 상태를 가지고 있다가 바뀌면 화면을 다시 그림
  @override
  AsyncValue<bool> build() => const AsyncData(false);

  Future<void> login(String email, String password) async {
    state = const AsyncLoading();
    try {
      /*
      - Riverpod이 다시 불러주는 곳(provider 만드는 함수, build()) → watch
      - 내가 부르는 곳(버튼 콜백, 메서드) → read
       */
      await ref.read(authRepositoryProvider).login(email, password);  //버튼 누를 때 불리는 메서드 안이라 read (한 번 꺼내 쓰기만), build() 안이면 watch (바뀌면 다시 만들기/그리기 등록)
      try {
        await ref.read(deviceRepositoryProvider).register();  //FCM에 이 기기 등록 + FID를 서버에 보냄
      } catch (_) {}
      state = const AsyncData(true);
    } catch (e, stackTrace) {
      state = AsyncError(e.toErrorMessage(), stackTrace);
    }
  }
}

final loginProvider = NotifierProvider<LoginNotifier, AsyncValue<bool>>(
  LoginNotifier.new,  //LoginNotifier객체 만드는 코드 () => LoginNotifier()
);

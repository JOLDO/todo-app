import 'package:flutter_riverpod/flutter_riverpod.dart';

import 'notification_repository.dart';

//getUnreadCount 함수가 반환하는 future값을  asyncvalue로 가지는 프로바이더
//autoDispose로 인해 mainshell화면이 없어지면 state를 제거
//mainshell에서 watch로 보기때문에 ref.invalidate(unreadCountProvider);을 하면 다시 함수 실행을 한다.
final unreadCountProvider = FutureProvider.autoDispose<int>((ref) async {
  return await ref.watch(notificationRepositoryProvider).getUnreadCount();
});

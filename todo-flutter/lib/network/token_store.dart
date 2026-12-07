import 'dart:async';

import 'package:flutter_riverpod/flutter_riverpod.dart';

class TokenStore {
  String? accessToken;

  //신호를 보내는통로로 add로 값을 넣으면 .stream으로 듣고 있는 곳에서 받을수 있음, void를 보내서 값 없이 신호만 보냄
  //broadcast: 여러곳에서 들어도되고 들은 뒤 다시 들어도 되는 통로
  final expired = StreamController<void>.broadcast(); //TokenStore.expired(MutableSharedFlow)와 같음
}

final tokenStoreProvider = Provider((ref) => TokenStore());

//StreamProvider : FutureProvider의 Stream버전(expired.add(null)로 보내면 main_shell.dart에서 받을수 있음)
final sessionExpiredProvider = StreamProvider.autoDispose<void>((ref) {
  return ref.watch(tokenStoreProvider).expired.stream;
});

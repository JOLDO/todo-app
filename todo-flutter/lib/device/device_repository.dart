import 'package:firebase_app_installations/firebase_app_installations.dart';
import 'package:firebase_messaging/firebase_messaging.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import 'device_api.dart';

class DeviceRepository {
  final DeviceApi _deviceApi;

  DeviceRepository(this._deviceApi);

  Future<void> register() async { //로그인 할때 사용
    await FirebaseMessaging.instance.register();  //등록
    final fid = await FirebaseInstallations.instance.getId(); //FID가져옴
    await _deviceApi.register(fid);
  }

  Future<void> registerFid(String fid) async {  //새로 기기 등록시 사용
    await _deviceApi.register(fid);
  }

  Future<void> unregister() async {
    final fid = await FirebaseInstallations.instance.getId(); //FID가져옴
    await _deviceApi.unregister(fid);
  }
}

final deviceRepositoryProvider = Provider(  //지금 파일을 프로바이더로 생성
  (ref) => DeviceRepository(ref.watch(deviceApiProvider)),  //디바이스 레포지토리 주입
);

final fidRegisteredProvider = StreamProvider.autoDispose<String>((ref) {  //FCM에서 "등록됐다(FID)" 신호가 올 때
  return FirebaseMessaging.instance.onRegistered;
});

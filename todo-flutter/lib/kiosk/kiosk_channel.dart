import 'package:flutter/services.dart';

const _channel = MethodChannel('kiosk');

Future<void> startKiosk() async {
  await _channel.invokeMethod('start'); //MainActivity의 MethodChannel('kiosk')로 보냄, MainActivity의 result를 응답 받음(Future)
}

Future<void> stopKiosk() async {
  await _channel.invokeMethod('stop');
}

Future<bool> isKioskOn() async {
  final on = await _channel.invokeMethod<bool>('isOn');
  return on ?? false;
}

Future<bool> isKioskDevice() async {
  final kioskDevice = await _channel.invokeMethod<bool>('isKioskDevice');
  return kioskDevice ?? false;
}

Future<bool> isKioskSetting() async {
  final kioskSetting = await _channel.invokeMethod<bool>('isKioskSetting');
  return kioskSetting ?? false;
}

Future<void> setNavBarVisible(bool visible) async {
  await _channel.invokeMethod('setNavBarVisible', visible);
}

Future<bool> isNavBarVisible() async {
  final visible = await _channel.invokeMethod<bool>('isNavBarVisible');
  return visible ?? true;
}

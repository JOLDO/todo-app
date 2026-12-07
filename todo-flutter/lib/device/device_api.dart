import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../network/dio_provider.dart';

class DeviceApi {
  final Dio _dio;

  DeviceApi(this._dio);

  Future<void> register(String token) async {
    await _dio.post('api/devices', data: {'token': token});
  }

  Future<void> unregister(String token) async {
    await _dio.delete('api/devices', data: {'token': token});
  }
}

final deviceApiProvider = Provider((ref) => DeviceApi(ref.watch(dioProvider)));

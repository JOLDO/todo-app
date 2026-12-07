import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../network/dio_provider.dart';

class TokenResponse {
  final String accessToken;
  final String tokenType;
  final int expiresIn;

  TokenResponse({
    required this.accessToken,
    required this.tokenType,
    required this.expiresIn,
  });

  factory TokenResponse.fromJson(Map<String, dynamic> json) => TokenResponse(
    accessToken: json['accessToken'] as String,
    tokenType: json['tokenType'] as String,
    expiresIn: json['expiresIn'] as int,
  );
}

class AuthApi {
  final Dio _dio;

  AuthApi(this._dio);

  Future<TokenResponse> login(String email, String password) async {
    final response = await _dio.post(
      'api/auth/login',
      data: {'email': email, 'password': password},
    );
    return TokenResponse.fromJson(response.data);
  }

  Future<void> signup(String email, String password, String nickname) async {
    await _dio.post(
      'api/auth/signup',
      data: {'email': email, 'password': password, 'nickname': nickname},
    );
  }

  Future<TokenResponse> refresh() async {
    final response = await _dio.post('api/auth/refresh');
    return TokenResponse.fromJson(response.data);
  }

  Future<void> logout() async {
    await _dio.post('api/auth/logout');
  }
}

final authApiProvider = Provider((ref) => AuthApi(ref.watch(dioProvider)));

import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../network/dio_provider.dart';

class UserResponse {
  final int id;
  final String email;
  final String nickname;
  final String createdAt;

  UserResponse({
    required this.id,
    required this.email,
    required this.nickname,
    required this.createdAt,
  });

  factory UserResponse.fromJson(Map<String, dynamic> json) => UserResponse(
    id: json['id'] as int,
    email: json['email'] as String,
    nickname: json['nickname'] as String,
    createdAt: json['createdAt'] as String,
  );
}

class UserApi {
  final Dio _dio;

  UserApi(this._dio);

  Future<UserResponse> getMe() async {
    final response = await _dio.get('api/users/me');
    return UserResponse.fromJson(response.data);
  }

  Future<UserResponse> updateNickname(String nickname) async {
    final response = await _dio.patch(
      'api/users/me',
      data: {'nickname': nickname},
    );
    return UserResponse.fromJson(response.data);
  }

  Future<void> changePassword(String currentPassword, String newPassword) async {
    await _dio.patch(
      'api/users/me/password',
      data: {'currentPassword': currentPassword, 'newPassword': newPassword},
    );
  }

  Future<void> withdraw(String password) async {
    await _dio.delete('api/users/me', data: {'password': password});
  }
}

final userApiProvider = Provider((ref) => UserApi(ref.watch(dioProvider)));

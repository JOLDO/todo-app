import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../network/dio_provider.dart';

class NotificationResponse {
  final int id;
  final int? todoId;
  final String title;
  final String message;
  final String remindAt;
  final bool read;
  final String sentAt;

  NotificationResponse({
    required this.id,
    this.todoId,
    required this.title,
    required this.message,
    required this.remindAt,
    required this.read,
    required this.sentAt,
  });

  factory NotificationResponse.fromJson(Map<String, dynamic> json) =>
      NotificationResponse(
        id: json['id'] as int,
        todoId: json['todoId'] as int?,
        title: json['title'] as String,
        message: json['message'] as String,
        remindAt: json['remindAt'] as String,
        read: json['read'] as bool,
        sentAt: json['sentAt'] as String,
      );

  NotificationResponse copyWith({bool? read}) {
    return NotificationResponse(
      id: id,
      todoId: todoId,
      title: title,
      message: message,
      remindAt: remindAt,
      read: read ?? this.read,
      sentAt: sentAt,
    );
  }
}

class NotificationApi {
  final Dio _dio;

  NotificationApi(this._dio);

  Future<List<NotificationResponse>> getNotifications() async {
    final response = await _dio.get(
      'api/notifications',
      queryParameters: {'size': 100},
    );
    return (response.data as List)
        .map((json) => NotificationResponse.fromJson(json))
        .toList();
  }

  Future<int> getUnreadCount() async {
    final response = await _dio.get('api/notifications/unread-count');
    return response.data['count'] as int;
  }

  Future<NotificationResponse> markRead(int id) async {
    final response = await _dio.patch('api/notifications/$id/read');
    return NotificationResponse.fromJson(response.data);
  }

  Future<void> markAllRead() async {
    await _dio.patch('api/notifications/read-all');
  }

  Future<void> delete(int id) async {
    await _dio.delete('api/notifications/$id');
  }
}

final notificationApiProvider = Provider(
  (ref) => NotificationApi(ref.watch(dioProvider)),
);

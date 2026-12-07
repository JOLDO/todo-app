import 'package:flutter_riverpod/flutter_riverpod.dart';

import 'notification_api.dart';

class NotificationRepository {
  final NotificationApi _notificationApi;

  NotificationRepository(this._notificationApi);

  Future<List<NotificationResponse>> getNotifications() async {
    return await _notificationApi.getNotifications();
  }

  Future<int> getUnreadCount() async {
    return await _notificationApi.getUnreadCount();
  }

  Future<NotificationResponse> markRead(int id) async {
    return await _notificationApi.markRead(id);
  }

  Future<void> markAllRead() async {
    await _notificationApi.markAllRead();
  }

  Future<void> delete(int id) async {
    await _notificationApi.delete(id);
  }
}

final notificationRepositoryProvider = Provider(
  (ref) => NotificationRepository(ref.watch(notificationApiProvider)),
);

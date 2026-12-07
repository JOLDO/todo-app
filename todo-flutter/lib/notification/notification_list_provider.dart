import 'package:flutter_riverpod/flutter_riverpod.dart';

import 'notification_api.dart';
import 'notification_repository.dart';
import 'unread_count_provider.dart';

class NotificationListNotifier
    extends AsyncNotifier<List<NotificationResponse>> {
  @override
  Future<List<NotificationResponse>> build() async {
    return await ref.watch(notificationRepositoryProvider).getNotifications();
  }

  Future<void> markRead(NotificationResponse notification) async {
    final list = state.value;
    if (list == null) return;

    state = const AsyncLoading();
    try {
      final updated = await ref
          .read(notificationRepositoryProvider)
          .markRead(notification.id);
      state = AsyncData(
        list.map((n) => n.id == updated.id ? updated : n).toList(),
      );
      ref.invalidate(unreadCountProvider);
    } catch (e) {
      state = AsyncData(list);
      rethrow;
    }
  }

  Future<void> markAllRead() async {
    final list = state.value;
    if (list == null) return;

    state = const AsyncLoading();
    try {
      await ref.read(notificationRepositoryProvider).markAllRead();
      state = AsyncData(list.map((n) => n.copyWith(read: true)).toList());
      ref.invalidate(unreadCountProvider);
    } catch (e) {
      state = AsyncData(list);
      rethrow;
    }
  }

  Future<void> delete(NotificationResponse notification) async {
    final list = state.value;
    if (list == null) return;

    state = const AsyncLoading();
    try {
      await ref.read(notificationRepositoryProvider).delete(notification.id);
      state = AsyncData(list.where((n) => n.id != notification.id).toList());
      ref.invalidate(unreadCountProvider);
    } catch (e) {
      state = AsyncData(list);
      rethrow;
    }
  }
}

final notificationListProvider =
    AsyncNotifierProvider.autoDispose<
      NotificationListNotifier,
      List<NotificationResponse>
    >(NotificationListNotifier.new);

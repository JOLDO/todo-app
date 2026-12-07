import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import '../auth/logout_button.dart';
import '../base/date_time_format.dart';
import '../network/error_response.dart';
import 'notification_api.dart';
import 'notification_list_provider.dart';

class NotificationScreen extends ConsumerWidget {
  const NotificationScreen({super.key});

  void _showError(BuildContext context, Object e) {
    ScaffoldMessenger.of(
      context,
    ).showSnackBar(SnackBar(content: Text(e.toErrorMessage())));
  }

  Future<void> _markAllRead(BuildContext context, WidgetRef ref) async {
    try {
      await ref.read(notificationListProvider.notifier).markAllRead();
    } catch (e) {
      if (context.mounted) _showError(context, e);
    }
  }

  Future<void> _delete(
    BuildContext context,
    WidgetRef ref,
    NotificationResponse notification,
  ) async {
    try {
      await ref.read(notificationListProvider.notifier).delete(notification);
    } catch (e) {
      if (context.mounted) _showError(context, e);
    }
  }

  Future<void> _open(
    BuildContext context,
    WidgetRef ref,
    NotificationResponse notification,
  ) async {
    if (!notification.read) {
      try {
        await ref.read(notificationListProvider.notifier).markRead(notification);
      } catch (e) {
        if (context.mounted) _showError(context, e);
      }
    }
    if (notification.todoId != null && context.mounted) {
      context.push('/notifications/todos/${notification.todoId}');
    }
  }

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final state = ref.watch(notificationListProvider);

    return Scaffold(
      appBar: AppBar(
        title: const Text('알림'),
        actions: [
          TextButton(
            onPressed: state.isLoading
                ? null
                : () => _markAllRead(context, ref),
            child: const Text('모두 읽음'),
          ),
          const LogoutButton(),
        ],
      ),
      body: state.when(
        skipLoadingOnReload: true,
        loading: () => const Center(child: CircularProgressIndicator()),
        error: (error, stackTrace) =>
            Center(child: Text(error.toErrorMessage())),
        data: (notifications) {
          if (notifications.isEmpty) {
            return const Center(child: Text('알림이 없습니다.'));
          }
          return ListView.builder(
            itemCount: notifications.length,
            itemBuilder: (context, index) {
              final notification = notifications[index];
              return Opacity(
                opacity: notification.read ? 0.6 : 1,
                child: ListTile(
                  title: Text(
                    notification.title,
                    style: TextStyle(
                      fontWeight: notification.read
                          ? FontWeight.normal
                          : FontWeight.bold,
                    ),
                  ),
                  subtitle: Text(
                    '${notification.message}\n${formatDateTime(notification.sentAt)}',
                  ),
                  trailing: TextButton(
                    onPressed: state.isReloading  //로딩이면 비활성화, 로딩이 아니면 삭제 활성화
                        ? null
                        : () => _delete(context, ref, notification),
                    child: const Text('삭제'),
                  ),
                  onTap: state.isReloading
                      ? null
                      : () => _open(context, ref, notification),
                ),
              );
            },
          );
        },
      ),
    );
  }
}

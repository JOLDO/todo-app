import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import '../base/date_time_format.dart';
import '../network/error_response.dart';
import 'conversation_list_provider.dart';

class ConversationListScreen extends ConsumerWidget {
  const ConversationListScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final state = ref.watch(conversationListProvider);

    return Scaffold(
      appBar: AppBar(title: const Text('대화 목록')),
      body: state.when(
        skipLoadingOnReload: true,
        loading: () => const Center(child: CircularProgressIndicator()),
        error: (error, stackTrace) =>
            Center(child: Text(error.toErrorMessage())),
        data: (conversations) {
          if (conversations.isEmpty) {
            return const Center(child: Text('대화가 없습니다.'));
          }
          return ListView.builder(
            itemCount: conversations.length,
            itemBuilder: (context, index) {
              final conversation = conversations[index];
              return ListTile(
                title: Text(conversation.title),
                subtitle: Text(formatDateTime(conversation.updatedAt)),
                trailing: TextButton(
                  onPressed: state.isReloading
                      ? null
                      : () async {
                          try {
                            await ref
                                .read(conversationListProvider.notifier)
                                .delete(conversation);
                          } catch (e) {
                            if (context.mounted) {
                              ScaffoldMessenger.of(context).showSnackBar(
                                SnackBar(content: Text(e.toErrorMessage())),
                              );
                            }
                          }
                        },
                  child: const Text('삭제'),
                ),
                onTap: () => context.pop(conversation.id),
              );
            },
          );
        },
      ),
    );
  }
}

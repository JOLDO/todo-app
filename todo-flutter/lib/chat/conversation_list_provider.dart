import 'package:flutter_riverpod/flutter_riverpod.dart';

import 'chat_api.dart';
import 'chat_repository.dart';

class ConversationListNotifier
    extends AsyncNotifier<List<ConversationResponse>> {
  @override
  Future<List<ConversationResponse>> build() async {
    return await ref.watch(chatRepositoryProvider).getConversations();
  }

  Future<void> delete(ConversationResponse conversation) async {
    final list = state.value;
    if (list == null) return;

    state = const AsyncLoading();
    try {
      await ref.read(chatRepositoryProvider).deleteConversation(conversation.id);
      state = AsyncData(list.where((c) => c.id != conversation.id).toList());
    } catch (e) {
      state = AsyncData(list);
      rethrow;
    }
  }
}

final conversationListProvider =
    AsyncNotifierProvider.autoDispose<ConversationListNotifier, List<ConversationResponse>>(ConversationListNotifier.new);

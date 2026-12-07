import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../network/error_response.dart';
import '../todo/todo_list_provider.dart';
import 'chat_api.dart';
import 'chat_event.dart';
import 'chat_message.dart';
import 'chat_repository.dart';

class ChatState {
  final List<ChatMessage> messages;
  final bool sending;

  ChatState({this.messages = const [], this.sending = false});
}

class ChatNotifier extends Notifier<ChatState> {
  String? _conversationId;
  int _nextId = 0;

  @override
  ChatState build() => ChatState();

  Future<void> send(String text) async {
    if (text.trim().isEmpty || state.sending) return;

    final myMessage = ChatMessage(id: _nextId++, isMine: true, text: text);
    var bot = ChatMessage(id: _nextId++, isMine: false, text: '');
    state = ChatState(
      messages: [...state.messages, myMessage, bot],
      sending: true,
    );

    try {
      final events = ref
          .read(chatRepositoryProvider)
          .stream(_conversationId, text);
      await for (final event in events) {
        if (event is ChatStartEvent) {
          _conversationId = event.conversationId;
        } else if (event is ChatToolEvent) {
          bot = bot.copyWith(toolLabel: event.label); //툴로 뭘하는지 위에 적고
          _update(bot);
        } else if (event is ChatDeltaEvent) {
          bot = bot.copyWith(text: bot.text + event.text);  //메시지에 텍스틀 아래 적는다.
          _update(bot);
        } else if (event is ChatDoneEvent) {
          bot = bot.copyWith(
            text: event.reply.reply,  //delta만 모은 값
            clearToolLabel: true,
            pendingActions: event.reply.pendingActions,
          );
          _update(bot);
          if (event.reply.changedTodos.isNotEmpty ||  //추가, 변경
              event.reply.deletedTodoIds.isNotEmpty) {  //삭제
            ref.invalidate(todoListProvider); //할일을 추가, 변경, 삭제한게 있다면 목록 화면에 새롭게 갱신해준다.
          }
        } else if (event is ChatErrorEvent) {
          bot = bot.copyWith(text: event.message, clearToolLabel: true);
          _update(bot);
        }
      }
    } catch (e) {
      bot = bot.copyWith(text: e.toErrorMessage(), clearToolLabel: true);
      _update(bot);
    } finally {
      state = ChatState(messages: state.messages, sending: false);  //보낸는 중이 아님(응답도 다 받았으니깐)
    }
  }

  Future<void> open(String conversationId) async {
    if (state.sending) return;

    final history = await ref
        .read(chatRepositoryProvider)
        .getMessages(conversationId);
    _conversationId = conversationId;
    state = ChatState(
      messages: history
          .map(
            (m) => ChatMessage(
              id: _nextId++,
              isMine: m.role == 'USER',
              text: m.text,
            ),
          )
          .toList(),
    );
  }

  void newConversation() {
    if (state.sending) return;

    _conversationId = null;
    state = ChatState();
  }

  Future<void> confirm(ChatMessage message, PendingActionResponse action) async {
    await ref.read(chatRepositoryProvider).confirm(action.id);

    final remainingActions = message.pendingActions
        .where((a) => a.id != action.id)
        .toList();
    _update(message.copyWith(pendingActions: remainingActions));

    final doneMessage = ChatMessage(
      id: _nextId++,
      isMine: false,
      text: '${action.summary} 완료',
    );
    state = ChatState(
      messages: [...state.messages, doneMessage],
      sending: state.sending,
    );

    ref.invalidate(todoListProvider);
  }

  void _update(ChatMessage bot) { //봇메시지의 id와 리스트의 메시지 id가 같은 거의 메시지를 바꾼다.
    state = ChatState(
      messages: state.messages.map((m) => m.id == bot.id ? bot : m).toList(),
      sending: state.sending,
    );
  }
}

final chatProvider = NotifierProvider.autoDispose<ChatNotifier, ChatState>(
  ChatNotifier.new,
);

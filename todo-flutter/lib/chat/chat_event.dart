import 'chat_api.dart';

sealed class ChatEvent {}

class ChatStartEvent extends ChatEvent {
  final String conversationId;
  final int remaining;

  ChatStartEvent({required this.conversationId, required this.remaining});
}

class ChatToolEvent extends ChatEvent {
  final String name;
  final String label;

  ChatToolEvent({required this.name, required this.label});
}

class ChatDeltaEvent extends ChatEvent {
  final String text;

  ChatDeltaEvent({required this.text});
}

class ChatDoneEvent extends ChatEvent {
  final ChatReply reply;

  ChatDoneEvent({required this.reply});
}

class ChatErrorEvent extends ChatEvent {
  final String code;
  final String message;

  ChatErrorEvent({required this.code, required this.message});
}

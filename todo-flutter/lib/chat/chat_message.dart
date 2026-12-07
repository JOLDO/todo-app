import 'chat_api.dart';

class ChatMessage {
  final int id;
  final bool isMine;
  final String text;
  final String? toolLabel;
  final List<PendingActionResponse> pendingActions;

  ChatMessage({
    required this.id,
    required this.isMine,
    required this.text,
    this.toolLabel,
    this.pendingActions = const [],
  });

  ChatMessage copyWith({  //kotlin의 copy처럼 일부만 바꿔줄때 사용
    String? text,
    String? toolLabel,
    bool clearToolLabel = false,
    List<PendingActionResponse>? pendingActions,
  }) {
    return ChatMessage(
      id: id,
      isMine: isMine,
      text: text ?? this.text,
      toolLabel: clearToolLabel ? null : (toolLabel ?? this.toolLabel),
      pendingActions: pendingActions ?? this.pendingActions,
    );
  }
}

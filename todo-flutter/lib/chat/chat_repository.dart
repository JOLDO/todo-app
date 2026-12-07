import 'dart:convert';

import 'package:flutter_riverpod/flutter_riverpod.dart';

import 'chat_api.dart';
import 'chat_event.dart';

class ChatRepository {
  final ChatApi _chatApi;

  ChatRepository(this._chatApi);

  Stream<ChatEvent> stream(String? conversationId, String message) async* { //async*(flow{})는 값을 여러번 나눠서 내보내는 비동기함수(stream이라 같이 여러개), return 대신 yeild(emit)를 여러번 쓴다.
    final bytes = await _chatApi.stream(conversationId, message); //한번 요청

    //순차적으로 들어온 바이트들을 글자로 바꾸고 줄바꿈 문자를 기준으로 나눔"event:delta", "data:{\"text\":\"안녕\"}", "", ...
    //스트림으로 계속 들어오는 바이트를 글자로 바꾸면서(utf8.decoder.bind(bytes)) 가지고 있다가 줄바꿈 문자가 들어오면 한줄 끈어서(transform(const LineSplitter())) 담는 통로를 만들어줌
    final lines = utf8.decoder.bind(bytes).transform(const LineSplitter());

    var eventName = '';
    //그 통로를 수집을 해줌, 마지막에 done이 온 후 마지막을 구분할수 있는 http응답을 받게되고 그렇게 되면 dio가 stream을 닫는다.(함수 종료)
    await for (final line in lines) { //await for(collect)
      if (line.startsWith('event:')) {
        eventName = line.substring('event:'.length).trim();
      } else if (line.startsWith('data:')) {
        final event = _toEvent(eventName, line.substring('data:'.length));
        if (event != null) yield event; //이벤트를 event이름으로 분기해서 데이터를 채워서이름에 맞는 객체를 반환고 yield라서 함수를 나가지 않고 다시 반복문 처음으로 진행(이걸 stream이 line에 값이 더 안들어오게될때까지)
      }
    }
  }

  Future<void> confirm(String actionId) async {
    await _chatApi.confirm(actionId);
  }

  Future<List<ConversationResponse>> getConversations() async {
    return await _chatApi.getConversations();
  }

  Future<List<ChatMessageResponse>> getMessages(String conversationId) async {
    return await _chatApi.getMessages(conversationId);
  }

  Future<void> deleteConversation(String conversationId) async {
    await _chatApi.deleteConversation(conversationId);
  }

  ChatEvent? _toEvent(String eventName, String data) {
    final json = jsonDecode(data) as Map<String, dynamic>;
    switch (eventName) {
      case 'start':
        return ChatStartEvent(
          conversationId: json['conversationId'] as String,
          remaining: json['remaining'] as int,
        );
      case 'tool':
        return ChatToolEvent(
          name: json['name'] as String,
          label: json['label'] as String,
        );
      case 'delta':
        return ChatDeltaEvent(text: json['text'] as String);
      case 'done':
        return ChatDoneEvent(reply: ChatReply.fromJson(json));
      case 'error':
        return ChatErrorEvent(
          code: json['code'] as String,
          message: json['message'] as String,
        );
      default:
        return null;
    }
  }
}

final chatRepositoryProvider = Provider(
  (ref) => ChatRepository(ref.watch(chatApiProvider)),
);

import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../network/dio_provider.dart';
import '../todo/todo_api.dart';

class PendingActionResponse {
  final String id;
  final String type;
  final int targetId;
  final String summary;
  final String expiresAt;

  PendingActionResponse({
    required this.id,
    required this.type,
    required this.targetId,
    required this.summary,
    required this.expiresAt,
  });

  factory PendingActionResponse.fromJson(Map<String, dynamic> json) =>
      PendingActionResponse(
        id: json['id'] as String,
        type: json['type'] as String,
        targetId: json['targetId'] as int,
        summary: json['summary'] as String,
        expiresAt: json['expiresAt'] as String,
      );
}

class ChatReply {
  final String conversationId;
  final String reply;
  final List<TodoResponse> changedTodos;
  final List<int> deletedTodoIds;
  final List<PendingActionResponse> pendingActions;
  final int remaining;

  ChatReply({
    required this.conversationId,
    required this.reply,
    required this.changedTodos,
    required this.deletedTodoIds,
    required this.pendingActions,
    required this.remaining,
  });

  factory ChatReply.fromJson(Map<String, dynamic> json) => ChatReply(
    conversationId: json['conversationId'] as String,
    reply: json['reply'] as String,
    changedTodos: (json['changedTodos'] as List)
        .map((todo) => TodoResponse.fromJson(todo))
        .toList(),
    deletedTodoIds: (json['deletedTodoIds'] as List).cast<int>(),
    pendingActions: (json['pendingActions'] as List)
        .map((action) => PendingActionResponse.fromJson(action))
        .toList(),
    remaining: json['remaining'] as int,
  );
}

class ConversationResponse {
  final String id;
  final String title;
  final String createdAt;
  final String updatedAt;

  ConversationResponse({
    required this.id,
    required this.title,
    required this.createdAt,
    required this.updatedAt,
  });

  factory ConversationResponse.fromJson(Map<String, dynamic> json) =>
      ConversationResponse(
        id: json['id'] as String,
        title: json['title'] as String,
        createdAt: json['createdAt'] as String,
        updatedAt: json['updatedAt'] as String,
      );
}

class ChatMessageResponse {
  final String role;
  final String text;

  ChatMessageResponse({required this.role, required this.text});

  factory ChatMessageResponse.fromJson(Map<String, dynamic> json) =>
      ChatMessageResponse(
        role: json['role'] as String,
        text: json['text'] as String,
      );
}

class ChatApi {
  final Dio _dio;

  ChatApi(this._dio);

  Future<Stream<List<int>>> stream(String? conversationId, String message) async {  //하나씩 계속 흐름으로 도착하는 바이트의 리스트로 받음
    final response = await _dio.post<ResponseBody>(
      'api/chat/stream',
      data: {'conversationId': conversationId, 'message': message},
      options: Options(responseType: ResponseType.stream),  //Flux형태는 stream으로 받음
    );
    return response.data!.stream;
  }

  Future<void> confirm(String actionId) async {
    await _dio.post('api/chat/actions/$actionId/confirm');
  }

  Future<List<ConversationResponse>> getConversations() async {
    final response = await _dio.get('api/chat/conversations');
    return (response.data as List)
        .map((json) => ConversationResponse.fromJson(json))
        .toList();
  }

  Future<List<ChatMessageResponse>> getMessages(String conversationId) async {
    final response = await _dio.get('api/chat/conversations/$conversationId');
    return (response.data as List)
        .map((json) => ChatMessageResponse.fromJson(json))
        .toList();
  }

  Future<void> deleteConversation(String conversationId) async {
    await _dio.delete('api/chat/conversations/$conversationId');
  }
}

final chatApiProvider = Provider((ref) => ChatApi(ref.watch(dioProvider)));

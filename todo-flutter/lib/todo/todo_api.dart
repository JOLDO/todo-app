import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../network/dio_provider.dart';

class TodoResponse {
  final int id;
  final String title;
  final String? content;
  final String startAt;
  final String endAt;
  final int priority;
  final int? remindMinutesBefore;
  final String? remindAt;
  final bool completed;
  final String source;
  final String createdAt;
  final String updatedAt;

  TodoResponse({
    required this.id,
    required this.title,
    this.content,
    required this.startAt,
    required this.endAt,
    required this.priority,
    this.remindMinutesBefore,
    this.remindAt,
    required this.completed,
    required this.source,
    required this.createdAt,
    required this.updatedAt,
  });

  factory TodoResponse.fromJson(Map<String, dynamic> json) => TodoResponse(
    id: json['id'] as int,
    title: json['title'] as String,
    content: json['content'] as String?,
    startAt: json['startAt'] as String,
    endAt: json['endAt'] as String,
    priority: json['priority'] as int,
    remindMinutesBefore: json['remindMinutesBefore'] as int?,
    remindAt: json['remindAt'] as String?,
    completed: json['completed'] as bool,
    source: json['source'] as String,
    createdAt: json['createdAt'] as String,
    updatedAt: json['updatedAt'] as String,
  );
}

class TodoRequest {
  final String title;
  final String? content;
  final String startAt;
  final String endAt;
  final int priority;
  final int? remindMinutesBefore;

  TodoRequest({
    required this.title,
    this.content,
    required this.startAt,
    required this.endAt,
    required this.priority,
    this.remindMinutesBefore,
  });

  Map<String, dynamic> toJson() => {
    'title': title,
    'content': content,
    'startAt': startAt,
    'endAt': endAt,
    'priority': priority,
    'remindMinutesBefore': remindMinutesBefore,
  };
}

class PriorityCount {
  final int priority;
  final int total;
  final int completed;

  PriorityCount({
    required this.priority,
    required this.total,
    required this.completed,
  });

  factory PriorityCount.fromJson(Map<String, dynamic> json) => PriorityCount(
    priority: json['priority'] as int,
    total: json['total'] as int,
    completed: json['completed'] as int,
  );
}

class TodoStatsResponse {
  final int total;
  final int completed;
  final double completionRate;
  final List<PriorityCount> byPriority;

  TodoStatsResponse({
    required this.total,
    required this.completed,
    required this.completionRate,
    required this.byPriority,
  });

  factory TodoStatsResponse.fromJson(Map<String, dynamic> json) =>
      TodoStatsResponse(
        total: json['total'] as int,
        completed: json['completed'] as int,
        completionRate: (json['completionRate'] as num).toDouble(),
        byPriority: (json['byPriority'] as List)
            .map((item) => PriorityCount.fromJson(item))
            .toList(),
      );
}

class TodoApi {
  final Dio _dio;

  TodoApi(this._dio);

  Future<List<TodoResponse>> getTodos() async {
    final response = await _dio.get('api/todos');
    return (response.data as List)
        .map((json) => TodoResponse.fromJson(json))
        .toList();
  }

  Future<TodoResponse> getTodo(int id) async {
    final response = await _dio.get('api/todos/$id');
    return TodoResponse.fromJson(response.data);
  }

  Future<TodoResponse> create(TodoRequest request) async {
    final response = await _dio.post('api/todos', data: request.toJson());
    return TodoResponse.fromJson(response.data);
  }

  Future<TodoResponse> update(int id, TodoRequest request) async {
    final response = await _dio.put('api/todos/$id', data: request.toJson());
    return TodoResponse.fromJson(response.data);
  }

  Future<void> delete(int id) async {
    await _dio.delete('api/todos/$id');
  }

  Future<TodoResponse> complete(int id) async {
    final response = await _dio.patch('api/todos/$id/complete');
    return TodoResponse.fromJson(response.data);
  }

  Future<TodoResponse> incomplete(int id) async {
    final response = await _dio.patch('api/todos/$id/incomplete');
    return TodoResponse.fromJson(response.data);
  }

  Future<TodoStatsResponse> getStats() async {
    final response = await _dio.get('api/todos/stats');
    return TodoStatsResponse.fromJson(response.data);
  }
}

final todoApiProvider = Provider((ref) => TodoApi(ref.watch(dioProvider)));

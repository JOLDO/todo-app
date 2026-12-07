import 'package:flutter_riverpod/flutter_riverpod.dart';

import 'todo_api.dart';

class TodoRepository {
  final TodoApi _todoApi;

  TodoRepository(this._todoApi);

  Future<List<TodoResponse>> getTodos() async {
    return await _todoApi.getTodos();
  }

  Future<TodoResponse> getTodo(int id) async {
    return await _todoApi.getTodo(id);
  }

  Future<TodoResponse> create(TodoRequest request) async {
    return await _todoApi.create(request);
  }

  Future<TodoResponse> update(int id, TodoRequest request) async {
    return await _todoApi.update(id, request);
  }

  Future<void> delete(int id) async {
    await _todoApi.delete(id);
  }

  Future<TodoResponse> complete(int id) async {
    return await _todoApi.complete(id);
  }

  Future<TodoResponse> incomplete(int id) async {
    return await _todoApi.incomplete(id);
  }

  Future<TodoStatsResponse> getStats() async {
    return await _todoApi.getStats();
  }
}

final todoRepositoryProvider = Provider(
  (ref) => TodoRepository(ref.watch(todoApiProvider)),
);

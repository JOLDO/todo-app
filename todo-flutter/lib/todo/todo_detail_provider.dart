import 'package:flutter_riverpod/flutter_riverpod.dart';

import 'todo_api.dart';
import 'todo_list_provider.dart';
import 'todo_repository.dart';

class TodoDetailNotifier extends AsyncNotifier<TodoResponse> {
  final int todoId;

  TodoDetailNotifier(this.todoId);

  @override
  Future<TodoResponse> build() async {
    return await ref.watch(todoRepositoryProvider).getTodo(todoId);
  }

  Future<void> delete() async {
    final todo = state.value;
    if (todo == null) return;

    state = const AsyncLoading();
    try {
      await ref.read(todoRepositoryProvider).delete(todoId);
      //삭제되면 리스트가 변경되기때문에 리스트 프로바이더를 버림, 버리면 스텍에 덮혀있는 상세화면있기 때문에
      //TodoListNotifier.build()를 다시 불러서 목록을 읽어와서 지운 일을 뺀 새로운 리스트를 가져온다.
      //즉, 버리면 → build()가 다시 실행돼서 새 값이 들어오고 → watch하던 화면이 다시 그려짐
      ref.invalidate(todoListProvider);
    } catch (e) {
      state = AsyncData(todo);
      rethrow;
    }
  }
}

//autoDispose : state를 상세화면이 스택에서 없어지면 지움
//family<TodoDetailNotifier, TodoResponse, int> : 클래스, state타입, 인자(this.todoId) 타입
//                                              : 인자마다 따로 만듦
//TodoDetailNotifier.new : (id) => TodoDetailNotifier(id)와 같음 그냥 인자 받아서 객체 생성(인자마다 상태가 따로 만들어짐)
final todoDetailProvider = AsyncNotifierProvider.autoDispose
    .family<TodoDetailNotifier, TodoResponse, int>(TodoDetailNotifier.new);

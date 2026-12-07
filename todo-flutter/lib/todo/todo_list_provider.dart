import 'package:flutter_riverpod/flutter_riverpod.dart';

import 'todo_api.dart';
import 'todo_repository.dart';

class TodoListNotifier extends AsyncNotifier<List<TodoResponse>> {
  @override
  Future<List<TodoResponse>> build() async {  //AsyncNotifier는 api를 받아오는 경우라면 로딩과, 데이터 에러를 알아서 state에 담아줌
    return await ref.watch(todoRepositoryProvider).getTodos();
  } //빌드 안이라서 watch

  Future<void> setCompleted(TodoResponse todo, bool completed) async {
    final list = state.value;
    if (list == null) return;

    state = const AsyncLoading();
    try {
      final todoRepository = ref.read(todoRepositoryProvider);
      final updated = completed
          ? await todoRepository.complete(todo.id)
          : await todoRepository.incomplete(todo.id);

      state = AsyncData([
        for (final item in list) item.id == updated.id ? updated : item,
      ]);
    } catch (e) {
      state = AsyncData(list);
      rethrow;
    }
  }
}

//autoDispose : state를 할일화면이 스택에서 없어지면 지움
final todoListProvider =
    AsyncNotifierProvider.autoDispose<TodoListNotifier, List<TodoResponse>>(
      TodoListNotifier.new,
    );

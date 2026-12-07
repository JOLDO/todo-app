import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../network/error_response.dart';
import 'todo_api.dart';
import 'todo_detail_provider.dart';
import 'todo_list_provider.dart';
import 'todo_repository.dart';

class TodoFormNotifier extends Notifier<AsyncValue<bool>> {
  @override
  AsyncValue<bool> build() => const AsyncData(false);

  Future<void> save({
    required int? todoId,
    required String title,
    required String content,
    required DateTime? startAt,
    required DateTime? endAt,
    required int priority,
    required String remind,
  }) async {
    if (startAt == null || endAt == null) {
      state = AsyncError('시작 시간과 끝 시간을 선택하세요.', StackTrace.current);  //StackTrace.current : 거쳐온 함수(에러기록)
      return;
    }

    final request = TodoRequest(
      title: title,
      content: content.isEmpty ? null : content,
      startAt: startAt.toIso8601String().substring(0, 19),
      endAt: endAt.toIso8601String().substring(0, 19),
      priority: priority,
      remindMinutesBefore: int.tryParse(remind),  //인트로 변경 실패 하면 null넣음
    );

    state = const AsyncLoading();
    try {
      final todoRepository = ref.read(todoRepositoryProvider);
      if (todoId == null) {
        await todoRepository.create(request);
      } else {
        await todoRepository.update(todoId, request);
        ref.invalidate(todoDetailProvider(todoId));
      }
      ref.invalidate(todoListProvider);
      state = const AsyncData(true);
    } catch (e, stackTrace) {
      state = AsyncError(e.toErrorMessage(), stackTrace);
    }
  }
}

final todoFormProvider =
    NotifierProvider.autoDispose<TodoFormNotifier, AsyncValue<bool>>(
      TodoFormNotifier.new,
    );

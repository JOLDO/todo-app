import 'package:flutter_riverpod/flutter_riverpod.dart';

import 'todo_api.dart';
import 'todo_repository.dart';

final todoStatsProvider = FutureProvider.autoDispose<TodoStatsResponse>((
  ref,
) async {
  return await ref.watch(todoRepositoryProvider).getStats();
});

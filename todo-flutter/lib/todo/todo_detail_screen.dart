import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import '../base/date_time_format.dart';
import '../network/error_response.dart';
import 'todo_detail_provider.dart';

class TodoDetailScreen extends ConsumerWidget {
  final int todoId;

  const TodoDetailScreen({super.key, required this.todoId});  //경로 변수인 할일id(router.dart에서 보내줌)

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final state = ref.watch(todoDetailProvider(todoId));

    return Scaffold(
      appBar: AppBar(title: const Text('할일 상세')),
      body: state.when(
        skipLoadingOnReload: true,
        loading: () => const Center(child: CircularProgressIndicator()),
        error: (error, stackTrace) =>
            Center(child: Text(error.toErrorMessage())),
        data: (todo) => SingleChildScrollView(
          padding: const EdgeInsets.all(24),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              Text(todo.title, style: Theme.of(context).textTheme.titleLarge),
              const SizedBox(height: 16),
              Text(
                '${formatDateTime(todo.startAt)} ~ ${formatDateTime(todo.endAt)}',
              ),
              const SizedBox(height: 8),
              Text('중요도 ${todo.priority}'),
              const SizedBox(height: 8),
              Text(
                todo.remindMinutesBefore == null
                    ? '알람 없음'
                    : '${todo.remindMinutesBefore}분 전 알람',
              ),
              const SizedBox(height: 8),
              Text(todo.completed ? '완료' : '미완료'),
              const SizedBox(height: 8),
              Text(todo.source == 'AI' ? '챗봇이 작성' : '직접 작성'),
              const SizedBox(height: 16),
              Text(todo.content ?? '내용 없음'),
              const SizedBox(height: 24),
              FilledButton(
                onPressed: state.isReloading
                    ? null
                    : () => context.push('${GoRouterState.of(context).uri.path}/edit'), //GoRouterState.of(context).uri.path는 현재 열린 경로 문자열
                child: const Text('수정'),
              ),
              const SizedBox(height: 8),
              OutlinedButton( //삭제버튼
                onPressed: state.isReloading  //TodoDetailNotifier.delete()에서 로딩을 집어 넣기 때문에
                    ? null
                    : () async {  //눌렀을때 받는 인자가 없어서 빈칸
                        try {
                          await ref
                              .read(todoDetailProvider(todoId).notifier)
                              .delete();
                          if (context.mounted) {
                            ScaffoldMessenger.of(context).showSnackBar(
                              const SnackBar(content: Text('삭제했습니다.')),
                            );
                            context.pop();
                          }
                        } catch (e) {
                          if (context.mounted) {
                            ScaffoldMessenger.of(context).showSnackBar(
                              SnackBar(content: Text(e.toErrorMessage())),
                            );
                          }
                        }
                      },
                child: const Text('삭제'),
              ),
            ],
          ),
        ),
      ),
    );
  }
}

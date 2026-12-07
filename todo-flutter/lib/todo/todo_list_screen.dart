import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import '../auth/logout_button.dart';
import '../base/date_time_format.dart';
import '../network/error_response.dart';
import 'todo_list_provider.dart';

//initstate나 dispose가 필요한 상황, 화면이 데이터를 가지고 있을때
//(근데 프로바이더를 쓰면 화면이 데이터를 가지고 있을필요 없음)에만 stateful로 만듦
class TodoListScreen extends ConsumerWidget {
  const TodoListScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final state = ref.watch(todoListProvider);

    return Scaffold(
      appBar: AppBar(title: const Text('할일'), actions: const [LogoutButton()]),
      floatingActionButton: FloatingActionButton(
        onPressed: () => context.push('/todos/new'),
        child: const Icon(Icons.add),
      ),
      body: state.when(
        skipLoadingOnReload: true,  //데이터를 이미 가지고 있을때 다시 데이터를 로드 하면 로딩은 상태는 무시하고 다음에 올 데이터나 에러를 바로 받음
        loading: () => const Center(child: CircularProgressIndicator()),
        error: (error, stackTrace) =>
            Center(child: Text(error.toErrorMessage())),
        data: (todos) {
          if (todos.isEmpty) {
            return const Center(child: Text('할일이 없습니다.'));
          }
          return Column(
            children: [
              if (state.isReloading) const LinearProgressIndicator(), //리로딩이면 가로 프로그레스바
              Expanded( //남은 공간을모두 차지(컬럼이므로 세로공간)
                child: ListView.builder(
                  itemCount: todos.length,
                  itemBuilder: (context, index) {
                    final todo = todos[index];
                    return ListTile(
                      //[leading][title   ][tailing]
                      //         [subtitle][tailing]
                      leading: Checkbox(
                        value: todo.completed,
                        onChanged: state.isReloading
                            ? null
                            : (checked) async { //체크가 변경되었을때 체크 여부를 가져오는데 nullable인 bool?이다.
                                try {
                                  await ref
                                      .read(todoListProvider.notifier)
                                      .setCompleted(todo, checked!);  //그래서 checked!로 받아줌, kotlin의 checked!!랑 같음
                                } catch (e) {
                                  if (context.mounted) {  //await으로 인해 기다리다가 화면이 사라졌을 수 있기 때문에 있는지 확인
                                    ScaffoldMessenger.of(context).showSnackBar(
                                      SnackBar(
                                        content: Text(e.toErrorMessage()),
                                      ),
                                    );
                                  }
                                }
                              },
                      ),
                      title: Text(todo.title),
                      subtitle: Text(
                        '${formatDateTime(todo.startAt)} ~ ${formatDateTime(todo.endAt)}',
                      ),
                      trailing: Text('중요도 ${todo.priority}'),
                      onTap: () => context.push('/todos/${todo.id}'), //리스트 타일 선택하면 화면 이동
                    );
                  },
                ),
              ),
            ],
          );
        },
      ),
    );
  }
}

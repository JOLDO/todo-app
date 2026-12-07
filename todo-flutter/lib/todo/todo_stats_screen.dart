import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:material_ui/material_ui.dart';

import '../network/error_response.dart';
import 'todo_stats_provider.dart';

class TodoStatsScreen extends ConsumerWidget {
  const TodoStatsScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final state = ref.watch(todoStatsProvider);

    return Scaffold(
      appBar: AppBar(title: const Text('통계')),
      body: state.when(
        loading: () => const Center(child: CircularProgressIndicator()),
        error: (error, stackTrace) =>
            Center(child: Text(error.toErrorMessage())),
        data: (stats) {
          final lines = <String>[];

          for (final priority in [5, 4, 3, 2, 1]) {
            var completed = 0;
            var total = 0;

            for (final count in stats.byPriority) {
              if (count.priority == priority) {
                completed = count.completed;
                total = count.total;
              }
            }

            lines.add('중요도 $priority: 완료 $completed / 전체 $total');
          }

          return SingleChildScrollView(
            padding: const EdgeInsets.all(24),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                Text('전체 ${stats.total}개 · 완료 ${stats.completed}개'),
                const SizedBox(height: 16),
                Text('완료율 ${stats.completionRate}%'),
                const SizedBox(height: 8),
                LinearProgressIndicator(value: stats.completionRate / 100),
                const SizedBox(height: 24),
                Text('중요도별', style: Theme.of(context).textTheme.titleMedium),
                const SizedBox(height: 8),
                for (final line in lines) Text(line),
              ],
            ),
          );
        },
      ),
    );
  }
}

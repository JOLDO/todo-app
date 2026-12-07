import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import '../base/date_time_format.dart';
import '../network/error_response.dart';
import 'todo_api.dart';
import 'todo_detail_provider.dart';
import 'todo_form_provider.dart';

class TodoFormScreen extends ConsumerStatefulWidget {
  final int? todoId;

  const TodoFormScreen({super.key, this.todoId});

  @override
  ConsumerState<TodoFormScreen> createState() => _TodoFormScreenState();
}

class _TodoFormScreenState extends ConsumerState<TodoFormScreen> {
  final _titleController = TextEditingController();
  final _contentController = TextEditingController();
  final _remindController = TextEditingController();
  DateTime? _startAt;
  DateTime? _endAt;
  double _priority = 3;
  bool _filled = false;

  bool get _isEdit => widget.todoId != null;  //화면 생성시 화면 라우트 하며 넣어줬던 값이라 위젯에서 빼냄

  void _fill(TodoResponse todo) {
    _titleController.text = todo.title;
    _contentController.text = todo.content ?? '';
    _remindController.text = todo.remindMinutesBefore?.toString() ?? '';
    _startAt = DateTime.parse(todo.startAt);
    _endAt = DateTime.parse(todo.endAt);
    _priority = todo.priority.toDouble();
    _filled = true;
  }

  @override
  void dispose() {
    _titleController.dispose();
    _contentController.dispose();
    _remindController.dispose();
    super.dispose();
  }

  Future<DateTime?> _pickDateTime(DateTime? initial) async {
    final base = initial ?? DateTime.now();
    final date = await showDatePicker(
      context: context,
      initialDate: base,
      firstDate: DateTime(2000),  //달력 2000년 1월 1일부터
      lastDate: DateTime(2100), //2100년 1월 1일까지
    );
    if (date == null || !mounted) return null;

    final time = await showTimePicker(
      context: context,
      initialTime: TimeOfDay.fromDateTime(base),  //지금 시간
    );
    if (time == null) return null;

    return DateTime(date.year, date.month, date.day, time.hour, time.minute); //년월일분초
  }

  String _dateTimeText(String label, DateTime? dateTime) {
    if (dateTime == null) return '$label 시간 선택';
    return '$label: ${formatDateTime(dateTime.toIso8601String())}';
  }

  @override
  Widget build(BuildContext context) {
    ref.listen(todoFormProvider, (previous, next) {
      if (next.value == true) {
        ScaffoldMessenger.of(
          context,
        ).showSnackBar(const SnackBar(content: Text('저장했습니다.')));
        context.pop();
      }
    });

    return Scaffold(
      appBar: AppBar(title: Text(_isEdit ? '할일 수정' : '할일 작성')),
      body: _isEdit && !_filled ? _buildLoading() : _buildForm(),
    );
  }

  Widget _buildLoading() {
    final state = ref.watch(todoDetailProvider(widget.todoId!));
    if (state.hasValue) { //data가 들어왔는지
      _fill(state.value!); //데이터를 넣음
      return _buildForm();  //화면을 채워서 그림
    }
    if (state.hasError) { //에러라면
      return Center(child: Text(state.error!.toErrorMessage()));
    }
    return const Center(child: CircularProgressIndicator());
  }

  Widget _buildForm() {
    final saveState = ref.watch(todoFormProvider);

    return SingleChildScrollView( //스크롤 뷰
      padding: const EdgeInsets.all(24),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          TextField(
            controller: _titleController,
            decoration: const InputDecoration(labelText: '제목'),
          ),
          const SizedBox(height: 12),
          TextField(
            controller: _contentController,
            maxLines: 3,
            decoration: const InputDecoration(labelText: '내용 (선택)'),
          ),
          const SizedBox(height: 16),
          OutlinedButton(
            onPressed: () async {
              final picked = await _pickDateTime(_startAt);
              if (picked != null) setState(() => _startAt = picked);
            },
            child: Text(_dateTimeText('시작', _startAt)),
          ),
          const SizedBox(height: 8),
          OutlinedButton(
            onPressed: () async {
              final picked = await _pickDateTime(_endAt ?? _startAt); //끝시간이 없으면 시작시간을 초기화 ㅈ날짜 시간으로 넣음
              if (picked != null) setState(() => _endAt = picked);
            },
            child: Text(_dateTimeText('끝', _endAt)),
          ),
          const SizedBox(height: 16),
          Text('중요도 (1~5): ${_priority.toInt()}'),
          Slider(
            value: _priority,
            min: 1,
            max: 5,
            divisions: 4,
            label: '${_priority.toInt()}',
            onChanged: (value) => setState(() => _priority = value),
          ),
          TextField(
            controller: _remindController,
            keyboardType: TextInputType.number,
            decoration: const InputDecoration(
              labelText: '알람 (시작 몇 분 전, 비우면 없음)',
            ),
          ),
          const SizedBox(height: 24),
          if (saveState.hasError)
            Text(
              saveState.error as String,
              style: TextStyle(color: Theme.of(context).colorScheme.error),
            ),
          const SizedBox(height: 8),
          FilledButton(
            onPressed: saveState.isLoading
                ? null
                : () async {
                    await ref
                        .read(todoFormProvider.notifier)
                        .save(
                          todoId: widget.todoId,
                          title: _titleController.text,
                          content: _contentController.text,
                          startAt: _startAt,
                          endAt: _endAt,
                          priority: _priority.toInt(),
                          remind: _remindController.text,
                        );
                  },
            child: saveState.isLoading
                ? const SizedBox(
                    width: 20,
                    height: 20,
                    child: CircularProgressIndicator(strokeWidth: 2),
                  )
                : const Text('저장'),
          ),
        ],
      ),
    );
  }
}

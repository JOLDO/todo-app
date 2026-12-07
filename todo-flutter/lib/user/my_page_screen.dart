import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import '../auth/logout_button.dart';
import '../base/date_time_format.dart';
import '../network/error_response.dart';
import 'my_page_provider.dart';
import 'user_api.dart';

class MyPageScreen extends ConsumerStatefulWidget {
  const MyPageScreen({super.key});

  @override
  ConsumerState<MyPageScreen> createState() => _MyPageScreenState();
}

class _MyPageScreenState extends ConsumerState<MyPageScreen> {
  final _nicknameController = TextEditingController();
  final _currentPasswordController = TextEditingController();
  final _newPasswordController = TextEditingController();
  bool _filled = false;

  @override
  void dispose() {
    _nicknameController.dispose();
    _currentPasswordController.dispose();
    _newPasswordController.dispose();
    super.dispose();
  }

  void _showMessage(String message) {
    ScaffoldMessenger.of(
      context,
    ).showSnackBar(SnackBar(content: Text(message)));
  }

  Future<void> _updateNickname() async {
    try {
      await ref
          .read(myPageProvider.notifier)
          .updateNickname(_nicknameController.text);
      if (mounted) _showMessage('닉네임을 변경했습니다.');
    } catch (e) {
      if (mounted) _showMessage(e.toErrorMessage());
    }
  }

  Future<void> _changePassword() async {
    try {
      await ref
          .read(myPageProvider.notifier)
          .changePassword(
            _currentPasswordController.text,
            _newPasswordController.text,
          );
      if (mounted) {
        _showMessage('비밀번호를 변경했습니다. 다시 로그인하세요.');
        context.go('/login');
      }
    } catch (e) {
      if (mounted) _showMessage(e.toErrorMessage());
    }
  }

  Future<void> _withdraw() async {
    String password = '';

    final confirmed = await showDialog<bool>(
      context: context,
      builder: (dialogContext) => AlertDialog(
        title: const Text('회원 탈퇴'),
        content: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            const Text('할일, 대화, 알림이 모두 삭제되고 되돌릴 수 없습니다.\n비밀번호를 입력하세요.'),
            TextField(
              obscureText: true,  //입력을 마스킹 함
              decoration: const InputDecoration(hintText: '비밀번호'),
              onChanged: (value) => password = value,
            ),
          ],
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.of(dialogContext).pop(false),
            child: const Text('취소'),
          ),
          TextButton(
            onPressed: () => Navigator.of(dialogContext).pop(true),
            child: const Text('탈퇴'),
          ),
        ],
      ),
    );
    if (confirmed != true) return;

    try {
      await ref.read(myPageProvider.notifier).withdraw(password);
      if (mounted) {
        _showMessage('탈퇴했습니다.');
        context.go('/login');
      }
    } catch (e) {
      if (mounted) _showMessage(e.toErrorMessage());
    }
  }

  @override
  Widget build(BuildContext context) {
    final state = ref.watch(myPageProvider);

    return Scaffold(
      appBar: AppBar(
        title: const Text('내 정보'),
        actions: const [LogoutButton()],
      ),
      body: state.when(
        skipLoadingOnReload: true,
        loading: () => const Center(child: CircularProgressIndicator()),
        error: (error, stackTrace) =>
            Center(child: Text(error.toErrorMessage())),
        data: (user) => _buildContent(user, state.isReloading),
      ),
    );
  }

  Widget _buildContent(UserResponse user, bool loading) {
    if (!_filled) {
      _nicknameController.text = user.nickname;
      _filled = true;
    }

    return SingleChildScrollView(
      padding: const EdgeInsets.all(24),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          Text(user.email, style: Theme.of(context).textTheme.titleMedium),
          Text('가입일 ${formatDateTime(user.createdAt)}'),
          const SizedBox(height: 8),
          OutlinedButton(
            onPressed: () => context.push('/mypage/stats'),
            child: const Text('통계 보기'),
          ),
          const SizedBox(height: 16),
          TextField(
            controller: _nicknameController,
            decoration: const InputDecoration(labelText: '닉네임'),
          ),
          const SizedBox(height: 8),
          FilledButton(
            onPressed: loading ? null : () => _updateNickname(),
            child: const Text('닉네임 저장'),
          ),
          const SizedBox(height: 24),
          TextField(
            controller: _currentPasswordController,
            obscureText: true,
            decoration: const InputDecoration(labelText: '현재 비밀번호'),
          ),
          TextField(
            controller: _newPasswordController,
            obscureText: true,
            decoration: const InputDecoration(labelText: '새 비밀번호 (8~64자)'),
          ),
          const SizedBox(height: 8),
          FilledButton(
            onPressed: loading ? null : () => _changePassword(),
            child: const Text('비밀번호 변경'),
          ),
          const SizedBox(height: 24),
          OutlinedButton(
            onPressed: loading ? null : () => _withdraw(),
            child: const Text('회원 탈퇴'),
          ),
        ],
      ),
    );
  }
}

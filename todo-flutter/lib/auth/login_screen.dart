import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import 'login_provider.dart';

class LoginScreen extends ConsumerStatefulWidget {  //프로바이더를 붙이기위해 컨슈머가 붙은 스테이트 위젯을 사용(ref)
  const LoginScreen({super.key});

  @override
  ConsumerState<LoginScreen> createState() => _LoginScreenState();
}

class _LoginScreenState extends ConsumerState<LoginScreen> {
  final _emailController = TextEditingController();
  final _passwordController = TextEditingController();

  @override
  void dispose() {
    _emailController.dispose();
    _passwordController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final state = ref.watch(loginProvider);

    ref.listen(loginProvider, (previous, next) {  //값이 바뀔대의 리스너
      if (next.value == true) {
        context.go('/todos');
      }
    });

    return Scaffold(
      body: SafeArea(
        child: Padding(
          padding: const EdgeInsets.all(24), //전체  //EdgeInsets.only(top: 8, left: 16)위 왼쪽만 //EdgeInsets.symmetric(horizontal: 24, vertical: 12)
          child: Column(  //vertical
            mainAxisAlignment: MainAxisAlignment.center,  //주방향은 세로
            crossAxisAlignment: CrossAxisAlignment.stretch, //부방향은 가로(stretch는 꽉차게)
            children: [
              TextField(
                controller: _emailController,
                keyboardType: TextInputType.emailAddress,
                decoration: const InputDecoration(labelText: '이메일'),
              ),
              const SizedBox(height: 12),
              TextField(
                controller: _passwordController,
                obscureText: true,
                decoration: const InputDecoration(labelText: '비밀번호'),
              ),
              const SizedBox(height: 16),
              if (state.hasError)
                Text(
                  state.error as String,
                  style: TextStyle(color: Theme.of(context).colorScheme.error),
                ),
              const SizedBox(height: 8),
              FilledButton(
                onPressed: state.isLoading
                    ? null
                    : () async {
                        await ref
                            .read(loginProvider.notifier) //loginProvider의 notifier 객체를 가져옴
                            .login(
                              _emailController.text,
                              _passwordController.text,
                            );
                      },
                child: state.isLoading
                    ? const SizedBox(
                        width: 20,
                        height: 20,
                        child: CircularProgressIndicator(strokeWidth: 2),
                      )
                    : const Text('로그인'),
              ),
              TextButton(
                onPressed: () => context.push('/signup'),
                child: const Text('회원가입'),
              ),
            ],
          ),
        ),
      ),
    );
  }
}

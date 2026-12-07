import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import 'auth_repository.dart';

class SplashScreen extends ConsumerStatefulWidget { //앱을 켜면 가장먼저 뜨는 화면
  const SplashScreen({super.key});

  @override
  ConsumerState<SplashScreen> createState() => _SplashScreenState();
}

class _SplashScreenState extends ConsumerState<SplashScreen> {
  @override
  void initState() {
    super.initState();
    _tryAutoLogin();
  }

  Future<void> _tryAutoLogin() async {
    try {
      await ref.read(authRepositoryProvider).refresh(); //앱 시작시 처음 들어가는 화면에서 리프레시 실행
      if (mounted) context.go('/todos');  //성공하면 할일 목록화면으로 감
    } catch (e) {
      if (mounted) context.go('/login');  //실패하면 로그인 화면으로 감
    }
  }

  @override
  Widget build(BuildContext context) {
    return const Scaffold(body: Center(child: CircularProgressIndicator()));
  }
}

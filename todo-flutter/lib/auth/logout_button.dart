import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import '../device/device_repository.dart';
import 'auth_repository.dart';

class LogoutButton extends ConsumerWidget { //버튼을 돌려쓰기 위해 위젯으로 했고 ref를 사용하므로 컨슈머
  const LogoutButton({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    return IconButton(
      icon: const Icon(Icons.logout),
      onPressed: () async { //watch로 상태를 안보고 있기 때문에 기다렸다가 진행해야 함 만약 상태를 보고 있는 화면이었다면 api상태가 변경되면 화면이 갱신 될거라 기다릴 필요가 없었음
        try {
          await ref.read(deviceRepositoryProvider).unregister();  //서버에서 이 기기(FID) 삭제 → 로그아웃 후 알림 안 옴
        } catch (_) {}
        try {
          await ref.read(authRepositoryProvider).logout();
        } catch (_) {}
        if (context.mounted) context.go('/login');
      },
    );
  }
}

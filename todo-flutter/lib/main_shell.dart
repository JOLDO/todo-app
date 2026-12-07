import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import 'device/device_repository.dart';
import 'network/token_store.dart';
import 'notification/local_notification.dart';
import 'notification/notification_list_provider.dart';
import 'notification/notification_repository.dart';
import 'notification/unread_count_provider.dart';

class MainShell extends ConsumerWidget { //탭(껍대기, 쉘이라고 한 이유는 탭은 그대로 있고 안쪽에 화면만 바뀌어서), stateless인 이유는 탭 상태(선택여부)를 아래의 StatefulNavigationShell가 가지고 있음
  final StatefulNavigationShell navigationShell;  //탭상태 + 화면를 가지고 있고 go_router가 넣어줌

  const MainShell({super.key, required this.navigationShell});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    //MediaQuery : 지금 화면 정보
    //시스템ui가 화면을 가리는 영역
    //bottom : 아래쪽에서 가린 높이가 0보다 크면, 가렸다면
    final keyboardOpen = MediaQuery.of(context).viewInsets.bottom > 0;
    final unreadCount = ref.watch(unreadCountProvider).value ?? 0;

    ref.listen(sessionExpiredProvider, (previous, next) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('로그인이 만료되었습니다. 다시 로그인하세요.')),
      );
      context.go('/login');
    });

    ref.listen(fidRegisteredProvider, (previous, next) async {  //FCM이 FID를 새로 등록하면 불림
      final fid = next.value; //프로바이더로 들어온후의 값
      if (fid == null) return;
      try {
        await ref.read(deviceRepositoryProvider).registerFid(fid);  //fid를 서버에 보냄
      } catch (_) {}
    });

    ref.listen(messageReceivedProvider, (previous, next) async {  //FCM메시지가 오면 불림(앱이 켜져있는 경우)
      final message = next.value;
      if (message == null) return;
      await showNotification(message);  //알림 내용으로 알림 띄움(서버에서 FCM으로 알림 보내기전에 DB에 저장)
      ref.invalidate(unreadCountProvider);  //안 읽은 알림 갯수 다시 계산
      ref.invalidate(notificationListProvider); //알림 목록 다시 로드
    });

    // pubspec.yaml에 firebase_messaging을 넣으면 자동으로 백그라운드나 꺼져있을때 fcm 받는 서비스 등록되고,
    // firebase가 알림을 등록해준다. 그리고 켜져있을때 프로바이더(messageReceivedProvider)직접 앱이 알림을 띄우는 것도 해서,
    // 등록된 알림을 탭 하면 받을수 있게 main_shell.dart(notificationTapProvider)에 한번에 엮어서 쓴다
    ref.listen(notificationTapProvider, (previous, next) async {  // 알림을 누른 신호가 오면 불림 (켜짐/백그라운드/종료 세 경우 다)
      final data = next.value;  //받아온  메시지{"todoId": "5", "notificationId": "12"}
      if (data == null) return;

      final todoId = int.tryParse(data['todoId'] ?? '');
      final notificationId = int.tryParse(data['notificationId'] ?? '');

      if (todoId != null) {
        context.go('/todos/$todoId'); //할일 상세로 이동
      }
      if (notificationId != null) {
        try {
          await ref.read(notificationRepositoryProvider).markRead(notificationId);  //해당 알림을 읽음 처리
        } catch (_) {}
        ref.invalidate(unreadCountProvider);  //안 읽은 알림 갯수 다시 계산
        ref.invalidate(notificationListProvider); //알림 목록 다시 로드
      }
    });

    return Scaffold(  //화면 뼈대
      body: navigationShell,  //탭의 상태와 화면을 들고 있음, 그래서 화면을 띄움
      bottomNavigationBar: keyboardOpen ? null : NavigationBar( //아래 탭바
        selectedIndex: navigationShell.currentIndex,  //선택된 탭 번호
        onDestinationSelected: (index) {
          ref.invalidate(unreadCountProvider);  //하단탭 누를때마다 안읽은 수 다시 계산
          if (index == 2) {
            ref.invalidate(notificationListProvider); //알림탭 누르면 알림 목록 다시 불러옴
          }
          navigationShell.goBranch( //탭을 선택하면 그 인덱스 번호로 탭번호 이동
            index,
            initialLocation: index == navigationShell.currentIndex, //탭을 눌러 다른 탭으로 이동하면 false가 되어 그 탭의 마지막 화면이 나오게 하고, 눌러진 탭을 누르면 true가 되어 그 탭의 첫화면으로 가게함
          );
        },
        destinations: [ //탭 버튼 router.dart의 순서와 동일하게 맞춰야 함
          const NavigationDestination(icon: Icon(Icons.checklist), label: '할일'),
          const NavigationDestination(
            icon: Icon(Icons.chat_bubble_outline),
            label: '챗봇',
          ),
          NavigationDestination(
            icon: Badge(
              isLabelVisible: unreadCount > 0,
              label: Text('$unreadCount'),
              child: const Icon(Icons.notifications_none),
            ),
            label: '알림',
          ),
          const NavigationDestination(icon: Icon(Icons.person_outline), label: '내 정보'),
        ],
      ),
    );
  }
}

import 'package:flutter_riverpod/flutter_riverpod.dart';

import 'user_api.dart';
import 'user_repository.dart';

class MyPageNotifier extends AsyncNotifier<UserResponse> {
  @override
  Future<UserResponse> build() async {
    return await ref.watch(userRepositoryProvider).getMe();
  }

  Future<void> updateNickname(String nickname) async {
    final user = state.value;
    if (user == null) return;

    state = const AsyncLoading();
    try {
      final updated = await ref
          .read(userRepositoryProvider)
          .updateNickname(nickname);
      state = AsyncData(updated);
    } catch (e) {
      state = AsyncData(user);
      rethrow;
    }
  }

  Future<void> changePassword(String currentPassword, String newPassword) async {
    final user = state.value;
    if (user == null) return;

    state = const AsyncLoading();
    try {
      await ref
          .read(userRepositoryProvider)
          .changePassword(currentPassword, newPassword);
    } catch (e) {
      state = AsyncData(user);
      rethrow;
    }
  }

  Future<void> withdraw(String password) async {
    final user = state.value;
    if (user == null) return;

    state = const AsyncLoading();
    try {
      await ref.read(userRepositoryProvider).withdraw(password);
    } catch (e) {
      state = AsyncData(user);  //실패 했으니깐 다시 원복 함
      rethrow;  //그리고 예외를 함수 부른곳에서 던짐(함수 부른곳에서 catch를 탐)
    }
  }
}

final myPageProvider =
    AsyncNotifierProvider.autoDispose<MyPageNotifier, UserResponse>(
      MyPageNotifier.new,
    );

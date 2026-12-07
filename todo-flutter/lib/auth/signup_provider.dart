import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../network/error_response.dart';
import 'auth_repository.dart';

class SignupNotifier extends Notifier<AsyncValue<bool>> {
  @override
  AsyncValue<bool> build() => const AsyncData(false);

  Future<void> signup(String email, String password, String nickname) async {
    state = const AsyncLoading();
    try {
      await ref.read(authRepositoryProvider).signup(email, password, nickname);
      state = const AsyncData(true);
    } catch (e, stackTrace) {
      state = AsyncError(e.toErrorMessage(), stackTrace);
    }
  }
}

final signupProvider =
    NotifierProvider.autoDispose<SignupNotifier, AsyncValue<bool>>(
      SignupNotifier.new,
    );

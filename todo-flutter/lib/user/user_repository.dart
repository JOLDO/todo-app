import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../network/token_store.dart';
import 'user_api.dart';

class UserRepository {
  final UserApi _userApi;
  final TokenStore _tokenStore;

  UserRepository(this._userApi, this._tokenStore);

  Future<UserResponse> getMe() async {
    return await _userApi.getMe();
  }

  Future<UserResponse> updateNickname(String nickname) async {
    return await _userApi.updateNickname(nickname);
  }

  Future<void> changePassword(String currentPassword, String newPassword) async {
    await _userApi.changePassword(currentPassword, newPassword);
    _tokenStore.accessToken = null;
  }

  Future<void> withdraw(String password) async {
    await _userApi.withdraw(password);
    _tokenStore.accessToken = null;
  }
}

final userRepositoryProvider = Provider(
  (ref) => UserRepository(
    ref.watch(userApiProvider),
    ref.watch(tokenStoreProvider),
  ),
);

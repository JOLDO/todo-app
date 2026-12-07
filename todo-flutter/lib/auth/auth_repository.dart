import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../network/token_store.dart';
import 'auth_api.dart';

class AuthRepository {
  final AuthApi _authApi;
  final TokenStore _tokenStore;

  AuthRepository(this._authApi, this._tokenStore);

  Future<void> login(String email, String password) async {
    final response = await _authApi.login(email, password);
    _tokenStore.accessToken = response.accessToken;
  }

  Future<void> refresh() async {
    final response = await _authApi.refresh();
    _tokenStore.accessToken = response.accessToken;
  }

  //이렇게 뒤에 더 하는게 없으면 async와 await을 제거 해도 상관없음
  Future<void> signup(String email, String password, String nickname) async {
    await _authApi.signup(email, password, nickname);
  }
  // Future<void> signup(String email, String password, String nickname) => _authApi.signup(email, password, nickname);

  Future<void> logout() async {
    try {
      await _authApi.logout();
    } finally {
      _tokenStore.accessToken = null;
    }
  }
}

final authRepositoryProvider = Provider(
  (ref) => AuthRepository(
    ref.watch(authApiProvider),
    ref.watch(tokenStoreProvider),
  ),
);

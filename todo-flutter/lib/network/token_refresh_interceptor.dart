import 'package:dio/dio.dart';

import 'token_store.dart';

class TokenRefreshInterceptor extends Interceptor {
  final Dio _dio; //일반 dio
  final Dio _refreshDio;  //쿠키만 붙은 refresh 요청 전용
  final TokenStore _tokenStore; //지금 토큰
  Future<String?>? _refreshing;

  TokenRefreshInterceptor(this._dio, this._refreshDio, this._tokenStore);

  @override
  Future<void> onError( //요청이 에러가 나면 부름
    DioException err,
    ErrorInterceptorHandler handler,
  ) async {
    final request = err.requestOptions; //실패한 원래 요청 전체

    if (err.response?.statusCode != 401 ||  //401에러가 났거나
        request.path.startsWith('api/auth/') || //요청이 auth이거나
        request.extra['retried'] == true) { //요청에 retired가 맞거나
      handler.next(err);  //요청 보낸 곳에서 에러를 그대로 던짐
      return;
    }

    final sentToken = request.headers['Authorization']; //요청에 acc token 담긴 곳에서 토큰 뺌
    final currentToken = _tokenStore.accessToken; //메모리에 담아놓은 현재 토큰

    if (currentToken == null || sentToken == 'Bearer $currentToken') {  //메모리의 토큰이 없거나 현재 메모리에 있는 토큰과 실제 요청으로 보낸 토큰이 같으면
      _refreshing ??= _refresh(); //refreshing이 null이면 리프레시 요청해서 엑세스토큰을 넣음
      final newToken = await _refreshing;
      _refreshing = null;

      if (newToken == null) {
        if (_tokenStore.accessToken != null) {
          _tokenStore.accessToken = null;
          _tokenStore.expired.add(null);
        }
        handler.next(err);  //요청 보낸 곳에서 에러를 던짐
        return;
      }
      _tokenStore.accessToken = newToken; //엑세스 토큰을 메모리에 담음
    }

    request.extra['retried'] = true;  //요청에 retired라고 넣기
    try {
      final response = await _dio.fetch(request); //다시 재요청하고
      handler.resolve(response);  //성공으로 응답 보냄
    } on DioException catch (e) { //DioException 만 catch함
      handler.next(e);  //요청 보낸 곳에서 DioException에러를 던짐
    }
  }

  Future<String?> _refresh() async {
    try {
      final response = await _refreshDio.post('api/auth/refresh');
      return response.data['accessToken'] as String;
    } catch (e) {
      return null;
    }
  }
}

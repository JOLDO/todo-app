import 'package:cookie_jar/cookie_jar.dart';
import 'package:flutter_secure_storage/flutter_secure_storage.dart';

//쿠키 보관소(PersistCookieJar)가 쿠키를 저장할 곳
//원래 쓰던 FileStorage(파일 저장) 대신 암호화 저장소에 저장하는 버전
class SecureCookieStorage implements Storage {
  final _storage = const FlutterSecureStorage();  //Keystore 열쇠로 암호화해서 앱 내부 저장소에 저장하는 객체

  //쿠키 보관소가 처음 쓸 때 한 번 부름, FileStorage는 여기서 폴더를 만들지만 준비할 게 없어서 비워둠
  @override
  Future<void> init(bool persistSession, bool ignoreExpires) async {}

  //key: "172.30.1.50"(쿠키 준 서버 주소) → "cookie_172.30.1.50" 키로 꺼냄, 없으면 null
  //앱을 켠 뒤 첫 요청(시작 화면의 refresh)을 보내기 직전에 불림, 한 번 읽으면 메모리에 올려둬서 다시 안 불림
  @override
  Future<String?> read(String key) async {
    return await _storage.read(key: 'cookie_$key');
  }

  //value: '{"/api/auth":{"refreshToken":"refreshToken=eyJ...; Path=/api/auth; HttpOnly"}}'
  //로그인·토큰 갱신·로그아웃처럼 응답에 쿠키가 올 때마다 불림, 암호화해서 저장
  @override
  Future<void> write(String key, String value) async {
    await _storage.write(key: 'cookie_$key', value: value);
  }

  //키 하나 삭제, 저장된 쿠키 값이 깨져서 읽지 못할 때 쿠키 보관소가 부름
  @override
  Future<void> delete(String key) async {
    await _storage.delete(key: 'cookie_$key');
  }

  //쿠키 보관소가 넘겨준 키 목록을 하나씩 돌면서 전부 삭제, cookieJar.deleteAll()을 부를 때만 불림(지금 앱에선 안 부름)
  @override
  Future<void> deleteAll(List<String> keys) async {
    for (final key in keys) {
      await _storage.delete(key: 'cookie_$key');
    }
  }
}

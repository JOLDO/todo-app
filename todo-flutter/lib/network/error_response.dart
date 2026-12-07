import 'package:dio/dio.dart';

class ErrorResponse {
  final String code;
  final String message;
  final Map<String, String>? fieldErrors;
  final int? remainingAttempts;

  ErrorResponse({ //이렇게 생성자에 ({중괄호를 넣으면 생성할때 이름표를 붙여야 함
    required this.code,
    required this.message,
    this.fieldErrors,
    this.remainingAttempts,
  });

  factory ErrorResponse.fromJson(Map<String, dynamic> json) => ErrorResponse(
    code: json['code'] as String, //이름표를 붙여줘야 함 생성자 필드를 중괄호로 감쌌기 때문에
    message: json['message'] as String,
    fieldErrors: (json['fieldErrors'] as Map<String, dynamic>?)?.map(
      (key, value) => MapEntry(key, value as String),
    ),
    remainingAttempts: json['remainingAttempts'] as int?,
  );
}

ErrorResponse? _parse(Object? data) {
  try {
    return ErrorResponse.fromJson(data as Map<String, dynamic>);
  } catch (_) {
    return null;
  }
}

extension ErrorMessage on Object {  //null이 아닌 모든 객체(Object)에 사용가능
  String toErrorMessage() {
    final e = this;
    if (e is! DioException) return '오류가 발생했습니다.';

    final response = e.response;
    if (response == null) return '서버에 연결할 수 없습니다.';

    final error = _parse(response.data);
    if (error == null) return '서버 오류가 발생했습니다. (${response.statusCode})';

    final fieldErrors = error.fieldErrors;
    if (fieldErrors != null && fieldErrors.isNotEmpty) {
      return fieldErrors.values.join('\n');
    }
    if (error.remainingAttempts != null) {
      return '${error.message}\n남은 시도: ${error.remainingAttempts}회';
    }
    return error.message;
  }
}

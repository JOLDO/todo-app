package com.todo.todo_xml.base


sealed interface UiState<out T> {
    // T를 넣게 되면 아무 타입을 넣을 순 있지만, 같은 타입으로만 넣을 수 있어서
    // Nothing(모든 타입의 자식, 값이 없는 타입(Unit은 모든 타입의 자식이 아니고 의미 없는 하나의 값(Unit)을 반환하는 타입이라 못 씀))같이 자식이라도 사용할수 없음
    // 그렇기때문에 out T로 자식을 넣을 수 있게 함.

    // Idle, Loading은 뭔가 데이터가 들어가거나 나오는게 아니라 정해진 형태이므로 object로 생성
    // Success, Error는 값을 받아야 하기때문에 object로 사용할 수 없음

    // data class는 equals 등을 자동으로 만들어줘서
    // 같은 값을 넣은 객체끼리 ==가 true가 되므로 data class로 사용한다.
    // UiState는 StateFlow로 받을 건데, StateFlow는 같은 값이면 중복으로 보내지 않는다.

    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T> //성공하면
    data class Error(val message: String) : UiState<Nothing>
}

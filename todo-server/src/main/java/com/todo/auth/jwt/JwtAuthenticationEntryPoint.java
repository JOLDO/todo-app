package com.todo.auth.jwt;

import com.todo.common.ErrorCode;
import com.todo.common.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

// 인증 실패 시 Security 기본 응답 대신 공통 ErrorResponse(JSON)로 401
@Component
@RequiredArgsConstructor
//AuthenticationEntryPoint는 인증이 안 된 사용자를 어떻게 응대할지
public class JwtAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final JsonMapper jsonMapper;

    @Override
    //로그인이 필요한 api에 인증 정보 없이 들어왔을때(인증실패시)
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        ErrorCode errorCode = request.getAttribute(JwtAuthenticationFilter.ERROR_ATTRIBUTE) instanceof ErrorCode code   //jwt.error의 값 ErrorCode타입이면 code에 담음
                ? code  //request.getAttribute(JwtAuthenticationFilter.ERROR_ATTRIBUTE) instanceof ErrorCode == true 일때,
                : ErrorCode.UNAUTHORIZED;   //false이거나 null일때

        response.setStatus(errorCode.getStatus().value());  //jwt.error에 ErrorCode형식으로 status, code, message가 있음
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);  //응답본문은 json형식
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        //writeValueAsString : 객체를 json으로
        //response.getWriter().write : 응답 본문에 씀
        response.getWriter().write(jsonMapper.writeValueAsString(ErrorResponse.of(errorCode)));
    }
}

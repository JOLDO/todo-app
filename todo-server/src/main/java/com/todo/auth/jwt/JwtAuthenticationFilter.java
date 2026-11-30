package com.todo.auth.jwt;

import com.todo.common.ErrorCode;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

// Authorization: Bearer <token> 검증 → principal에 userId(Long) 저장 (@AuthenticationPrincipal Long userId로 꺼냄)
// 토큰이 잘못돼도 여기서 바로 막지 않고 이유만 남김 → 인증이 필요한 경로면 EntryPoint가 그 이유로 401 응답
//OncePerRequestFilter 요청 하나당 딱 한 번만 실행되는 필터
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    public static final String ERROR_ATTRIBUTE = "jwt.error";
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtProvider jwtProvider;
    private final TokenBlacklist tokenBlacklist;

    @Override
    //api 요청이 들어올때마다 한번씩 실
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String token = resolveToken(request);   //access token값
        if (token != null) {
            try {
                Claims claims = jwtProvider.parse(token);
                Long userId = Long.valueOf(claims.getSubject());    //유저의 primary key
                // 로그아웃한 토큰(jti) 또는 비밀번호 변경/탈퇴로 이 사용자의 이전 토큰 전부 무효화된 경우
                if (tokenBlacklist.contains(claims.getId()) //토큰의 primary key
                        || tokenBlacklist.isRevokedForUser(userId, claims.getIssuedAt())){  //isRevokedForUser(유저pk, 토큰 발급시각) 토큰 무효화 여부
                    request.setAttribute(ERROR_ATTRIBUTE, ErrorCode.TOKEN_REVOKED); //토큰이 무효화 되었다고 적어줌
                } else {
                    var authentication = new UsernamePasswordAuthenticationToken(
                            userId, null, AuthorityUtils.createAuthorityList("ROLE_USER")); //유저pk(principal), 비밀번호(토큰확인했으니 필요 없어서 null), 권한(일반 사용쟈)
                    SecurityContextHolder.getContext().setAuthentication(authentication);   //요청의 로그인 정보로 저장(권한 검사통과 시키고, @AuthenticationPrincipal Long userId로 받을수 있음)
                }
            } catch (ExpiredJwtException e) {
                request.setAttribute(ERROR_ATTRIBUTE, ErrorCode.TOKEN_EXPIRED);
            } catch (JwtException | IllegalArgumentException e) {
                request.setAttribute(ERROR_ATTRIBUTE, ErrorCode.INVALID_TOKEN);
            }
        }
        chain.doFilter(request, response);
    }

    public static String resolveToken(HttpServletRequest request) { //access token값만 반환
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);   //요청의 헤더에서 해당 설정을 읽어옴
        if (header != null && header.startsWith(BEARER_PREFIX)) {
            return header.substring(BEARER_PREFIX.length()).trim();
        }
        return null;
    }
}

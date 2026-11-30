package com.todo.config;

import com.todo.auth.jwt.JwtAuthenticationEntryPoint;
import com.todo.auth.jwt.JwtAuthenticationFilter;
import com.todo.auth.jwt.JwtProperties;
import com.todo.auth.login.LoginAttemptProperties;
import jakarta.servlet.DispatcherType;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.time.Duration;
import java.util.List;

//  - @Component, @Service: 객체를 만들고(생성자 실행) → 그 객체를 등록
//  - @Configuration + @Bean: 함수를 실행하고 → 반환된 객체를 등록
@Configuration
@EnableWebSecurity  //securityFilterChain에 만든 보안규칙 적용
@EnableConfigurationProperties({JwtProperties.class, LoginAttemptProperties.class}) //해당 클래스에 적힌 방식으로 여러개의 poroterties에 모아놓은 값들을 읽어옴
@RequiredArgsConstructor
public class SecurityConfig {

    private static final String[] PUBLIC_PATHS = {
            "/api/auth/**",
            "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**",
            "/error"
    };

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;

    @Value("${cors.allowed-origins}")
    private List<String> allowedOrigins;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                // access token은 헤더로 보내므로 CSRF 불필요. refresh 쿠키는 SameSite=Strict + /api/auth 경로로 보호
                .csrf(AbstractHttpConfigurer::disable)  //로그인된 상태를 이용해서 사용자의 요청을 몰래 보내는 공격(헤더에 토큰 실어야 하니깐 불필요)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))  //다른 출처의 웹이 서버의 응답을 읽어도 되는지 설정
                .formLogin(AbstractHttpConfigurer::disable) //로그인 페이지 자동으로 만들어줄지
                .httpBasic(AbstractHttpConfigurer::disable) //Basic 인증(매 요청시 헤더에 아이디:비번) 끔 → Bearer 토큰 사용
                .logout(AbstractHttpConfigurer::disable)   //로그아웃기능을 자동으로 만들어줄지, AuthController에서 직접 처리
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))   // 세션 안 씀: 서버가 로그인 상태를 저장하지 않고 요청마다 JWT로 인증
                .authorizeHttpRequests(auth -> auth
                        // SSE는 비동기 응답: 연결이 끝날 때(타임아웃 등) ASYNC/ERROR로 한 번 더 디스패치되는데,
                        // STATELESS라 그때는 인증 정보가 없음 → 막으면 "응답이 이미 커밋됨" 에러. 최초 요청에서 이미 인증함
                        .dispatcherTypeMatchers(DispatcherType.ASYNC, DispatcherType.ERROR).permitAll() //api 호출(request) 후 비동기작업(async)혹은 예외 상황(error)로 진행되어 dispatchertype이 바뀌더라도 접근 권한 검사 통과되도록
                        .requestMatchers(PUBLIC_PATHS).permitAll()  //허용할 경로
                        .anyRequest().authenticated())  //나머진 권한 검사
                .exceptionHandling(e -> e.authenticationEntryPoint(jwtAuthenticationEntryPoint))    //인증 필요시, 인증이 안되어있는 상태일때 401 응답 설정
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)   //JWT 필터를 Security 필터 체인에 추가 (UsernamePasswordAuthenticationFilter앞에)
                .build();
    }

    // @Component가 붙은 필터(JwtAuthenticationFilter)는 Boot가 서블릿 필터로도 자동 등록함
    // → Security 체인 안에서만 돌도록 자동 등록 끔
    @Bean
    public FilterRegistrationBean<JwtAuthenticationFilter> jwtFilterRegistration(JwtAuthenticationFilter filter) {
        FilterRegistrationBean<JwtAuthenticationFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false); //addFilterBefore로만 등록되도록 자동등록되지 않게 설정
        return registration;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // 프론트가 다른 포트(3000/5173)라 refresh 쿠키를 주고받으려면 allowCredentials 필요
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {  //다른 출처의 웹이 서버의 응답을 읽어도 되는지 설정
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(allowedOrigins);   //허용 출처(프로토콜 + 도메인 + 포트)
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));  //허용 방식, 본 요청 전에 options로 preflight라는 사전요청을 미리 보내서 허락받는 용도
        config.setAllowedHeaders(List.of(HttpHeaders.AUTHORIZATION, HttpHeaders.CONTENT_TYPE, "Last-Event-ID"));    //헤더에 붙일수 있는 요청
        config.setAllowCredentials(true);   //쿠키 주고받는 것을 허용(true면 setAllowedOrigins에 전부 허용* 할수 없어서 출처 지정)
        config.setMaxAge(Duration.ofHours(1));  //사전요청을 기억하는 시간

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource(); //경로별 cors설정 저장소
        source.registerCorsConfiguration("/**", config);    //설정할 경로 /**는 모든 경로 이고, 예를 들어 /api/**는 /api가 붙은 경로만
        return source;
    }
}

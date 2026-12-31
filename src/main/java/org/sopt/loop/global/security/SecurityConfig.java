package org.sopt.loop.global.security;

import static org.springframework.security.authorization.AuthorityAuthorizationManager.hasRole;
import static org.springframework.security.authorization.AuthorizationManagers.allOf;

import java.util.List;
import java.util.Objects;
import org.sopt.loop.global.logging.RequestLogFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.firewall.RequestRejectedHandler;
import org.springframework.security.web.firewall.StrictHttpFirewall;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.servlet.HandlerExceptionResolver;

@Configuration
class SecurityConfig {
    /** 로그인 없이 여는 주소와 운영자 주소만 적는다. 적지 않은 주소는 없는 주소까지 모두 401이다. */
    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http, LoginTokens tokens, JdbcClient db, HandlerExceptionResolver handlerExceptionResolver) {
        return http.cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable) // 위조 요청은 SameSite=Lax 쿠키와 CORS가 막는다
                .logout(AbstractHttpConfigurer::disable) // 끄지 않으면 Spring의 /logout이 비회원에게 열린다
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a ->
                        a.requestMatchers("/actuator/health", "/actuator/health/liveness")
                                .permitAll()
                                .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html")
                                .permitAll()
                                .requestMatchers(
                                        HttpMethod.GET,
                                        "/lessons",
                                        "/lessons/{lessonId:[0-9]+}", // "/lessons/*"로 열면 새로 만든 /lessons/xxx까지 열린다
                                        "/lessons/checked-at",
                                        "/genres",
                                        "/banners")
                                .permitAll()
                                .requestMatchers(
                                        HttpMethod.POST,
                                        "/auth/kakao",
                                        "/auth/signup",
                                        "/auth/logout",
                                        "/auth/local/**") // 로컬에만 있는 API
                                .permitAll()
                                .requestMatchers("/admin/**")
                                .access(
                                        allOf(
                                                hasRole(LoginRole.ADMIN.name()),
                                                (login, _) -> new AuthorizationDecision(isAdminNow(db, login.get()))))
                                .anyRequest()
                                .authenticated())
                .addFilterBefore(new LoginTokenFilter(tokens), UsernamePasswordAuthenticationFilter.class)
                // 401과 403도 GlobalExceptionHandler가 만들게 넘긴다
                .exceptionHandling(e ->
                        e.authenticationEntryPoint(
                                        (req, res, ex) -> handlerExceptionResolver.resolveException(req, res, null, ex))
                                .accessDeniedHandler((req, res, ex) ->
                                        handlerExceptionResolver.resolveException(req, res, null, ex)))
                .build();
    }

    /** 쿠키의 역할은 발급할 때의 것이라 권한을 빼도 남아 있다. 운영자 요청은 적으므로 매번 DB에서 확인한다. */
    private static boolean isAdminNow(JdbcClient db, Authentication login) {
        return db.sql("select exists (select from members where id = ? and role = 'ADMIN')")
                .param(((LoginMember) Objects.requireNonNull(login.getPrincipal())).memberId())
                .query(Boolean.class)
                .single();
    }

    /** 검색어에 \0(%00)이 있으면 PostgreSQL이 받지 못해 500이 된다. 어느 API에서나 400으로 거절한다. */
    @Bean
    StrictHttpFirewall httpFirewall() {
        var firewall = new StrictHttpFirewall();
        firewall.setAllowedParameterValues(value -> !value.contains("\0"));
        return firewall;
    }

    /** //나 ;가 든 주소처럼 Security가 거절한 요청. 이 빈이 없으면 400이 401로 바뀌어 나간다. */
    @Bean
    RequestRejectedHandler requestRejectedHandler(HandlerExceptionResolver handlerExceptionResolver) {
        return (req, res, ex) -> handlerExceptionResolver.resolveException(req, res, null, ex);
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(WebProperties web) {
        var cors = new CorsConfiguration();
        cors.setAllowedOrigins(web.origins());
        cors.setAllowCredentials(true); // 없으면 브라우저가 쿠키를 주고받지 않는다
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE"));
        cors.setAllowedHeaders(List.of("*"));
        cors.setExposedHeaders(List.of(RequestLogFilter.REQUEST_ID_HEADER));
        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cors);
        return source;
    }
}

package ru.mirea.relogo.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import ru.mirea.relogo.error.ApiError;
import ru.mirea.relogo.security.JwtFilter;
import ru.mirea.relogo.service.AuthService;

@Configuration
@RequiredArgsConstructor
public class SecurityConfig {
  private final ObjectMapper json;

  @Bean
  SecurityFilterChain security(HttpSecurity http, AuthService service) throws Exception {
    return http.cors(Customizer.withDefaults())
        .csrf(csrf -> csrf.disable())
        .logout(logout -> logout.disable())
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(auth -> auth
            .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/refresh", "/api/auth/logout").permitAll()
            .requestMatchers(HttpMethod.GET, "/actuator/health", "/v3/api-docs/**",
                "/swagger-ui.html", "/swagger-ui/**").permitAll()
            .requestMatchers("/api/auth/me", "/api/auth/change-password").authenticated()
            .requestMatchers("/api/admin/**", "/api/orders/*/permanent").hasRole("ADMIN")
            .requestMatchers(HttpMethod.GET, "/api/**").hasAnyRole("VIEWER", "EDITOR", "ADMIN")
            .requestMatchers("/api/clients/**", "/api/employees/**").hasRole("ADMIN")
            .requestMatchers("/api/orders/**").hasAnyRole("EDITOR", "ADMIN")
            .anyRequest().denyAll())
        .exceptionHandling(errors -> errors
            .authenticationEntryPoint((req, res, ex) -> {
              res.setHeader("WWW-Authenticate", "Bearer");
              error(res, 401, "Требуется действующий токен");
            })
            .accessDeniedHandler((req, res, ex) -> error(res, 403, "Недостаточно прав или требуется смена пароля")))
        .addFilterBefore(new JwtFilter(service), UsernamePasswordAuthenticationFilter.class)
        .build();
  }

  private void error(HttpServletResponse res, int code, String message) throws IOException {
    res.setStatus(code);
    res.setContentType("application/json");
    json.writeValue(res.getOutputStream(), new ApiError(Instant.now(), code, message,
        MDC.get("correlationId"), Map.of()));
  }
}

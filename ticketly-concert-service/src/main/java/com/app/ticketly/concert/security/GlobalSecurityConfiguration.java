package com.app.ticketly.concert.security;

import com.app.ticketly.concert.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class GlobalSecurityConfiguration {

    private final KeycloakJwtTokenConverter keycloakJwtTokenConverter;
    private final JsonMapper jsonMapper;

    public GlobalSecurityConfiguration(KeycloakJwtTokenConverter keycloakJwtTokenConverter, JsonMapper jsonMapper) {
        this.keycloakJwtTokenConverter = keycloakJwtTokenConverter;
        this.jsonMapper = jsonMapper;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        // 401 and 403 answer with the same JSON as the controllers: {"status", "error", "message"}
        AuthenticationEntryPoint unauthorized = (req, res, e) -> writeError(res, HttpStatus.UNAUTHORIZED, "Missing or invalid token");
        AccessDeniedHandler forbidden = (req, res, e) -> writeError(res, HttpStatus.FORBIDDEN, "You are not allowed to do this");
        return http
                // JWT authentication: no HTTP session
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(csrf -> csrf.disable())
                // Swagger and actuator are public, every API needs a valid JWT
                .authorizeHttpRequests(ar -> ar
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**", "/actuator/**").permitAll()
                        .anyRequest().authenticated())
                // the JWT is checked with the public key of the Keycloak realm (issuer-uri)
                .oauth2ResourceServer(o -> o
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(keycloakJwtTokenConverter))
                        .authenticationEntryPoint(unauthorized)
                        .accessDeniedHandler(forbidden))
                // same answers when @PreAuthorize refuses the role
                .exceptionHandling(ex -> ex.authenticationEntryPoint(unauthorized).accessDeniedHandler(forbidden))
                .build();
    }

    private void writeError(HttpServletResponse response, HttpStatus status, String message) throws IOException {
        response.setStatus(status.value());
        response.setContentType("application/json;charset=UTF-8");
        jsonMapper.writeValue(response.getWriter(), new ErrorResponse(status, message));
    }
}

package com.conectavalle.backend.security;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.conectavalle.backend.security.handler.SecurityErrorHandler;

import jakarta.servlet.DispatcherType;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http, SecurityErrorHandler securityErrorHandler) throws Exception {

        return http

                .cors(Customizer.withDefaults())

                .csrf(csrf -> csrf.spa())

                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(securityErrorHandler)
                        .accessDeniedHandler(securityErrorHandler))

                .sessionManagement(session -> session
                        .sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS))

                .authorizeHttpRequests(auth -> auth

                        .dispatcherTypeMatchers(
                                DispatcherType.ERROR)
                        .permitAll()

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/categories",
                                "/actuator/health",
                                "/api/v1/auth/csrf")
                        .permitAll()

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/municipalities")
                        .permitAll()

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/auth/register",
                                "/api/v1/auth/login",
                                "/api/v1/auth/refresh",
                                "/api/v1/auth/logout")
                        .permitAll()

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/auth/logout-all")
                        .hasAnyRole("USER", "ADMIN")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/users/me")
                        .hasAnyRole("USER", "ADMIN")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/admin/access")
                        .hasRole("ADMIN")

                        // Private publication endpoints
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/publications/mine",
                                "/api/v1/publications/mine/*")
                        .hasAnyRole("USER", "ADMIN")

                        // Public publication endpoints
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/publications",
                                "/api/v1/publications/*")
                        .permitAll()

                        // Create publications
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/publications")
                        .hasAnyRole("USER", "ADMIN")

                        // Update publications
                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/v1/publications/*")
                        .hasAnyRole("USER", "ADMIN")

                        // Change publication status
                        .requestMatchers(
                                HttpMethod.PATCH,
                                "/api/v1/publications/*/status")
                        .hasAnyRole("USER", "ADMIN")

                        // Archive publications
                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/v1/publications/*")
                        .hasAnyRole("USER", "ADMIN")

                        // Private publication images
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/publications/mine/*/images",
                                "/api/v1/publications/mine/*/images/*")
                        .hasAnyRole("USER", "ADMIN")

                        // Public publication images
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/publications/*/images",
                                "/api/v1/publications/*/images/*")
                        .permitAll()

                        // Upload publication images
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/publications/*/images")
                        .hasAnyRole("USER", "ADMIN")

                        // Delete publication images
                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/v1/publications/*/images/*")
                        .hasAnyRole("USER", "ADMIN")

                        .anyRequest().denyAll())

                .oauth2ResourceServer(oauth2 -> oauth2
                        .authenticationEntryPoint(securityErrorHandler)
                        .accessDeniedHandler(securityErrorHandler)
                        .jwt(jwt -> jwt
                                .jwtAuthenticationConverter(
                                        jwtAuthenticationConverter())))

                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                .logout(logout -> logout.disable())

                .build();
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {

        JwtGrantedAuthoritiesConverter authoritiesConverter = new JwtGrantedAuthoritiesConverter();

        authoritiesConverter.setAuthoritiesClaimName("roles");
        authoritiesConverter.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(
                authoritiesConverter);

        return converter;
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {

        CorsConfiguration configuration = new CorsConfiguration();

        configuration.setAllowedOrigins(
                List.of("http://localhost:4200"));

        configuration.setAllowedMethods(
                List.of(
                        "GET",
                        "POST",
                        "PUT",
                        "PATCH",
                        "DELETE",
                        "OPTIONS"));

        configuration.setAllowedHeaders(
                List.of(
                        "Authorization",
                        "Content-Type",
                        "Accept",
                        "X-XSRF-TOKEN"));

        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration(
                "/api/**",
                configuration);

        return source;
    }
}

package com.TaskManagement.TaskManager.Config;

import com.TaskManagement.TaskManager.Service.CustomUserDetailsService;
import com.TaskManagement.TaskManager.Exceptions.CustomAuthenticationEntryPoint;
import com.TaskManagement.TaskManager.Exceptions.CustomAccessDeniedHandler;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final CustomAuthenticationEntryPoint authenticationEntryPoint;

    private final CustomAccessDeniedHandler accessDeniedHandler;

    public SecurityConfig(
            CustomAuthenticationEntryPoint authenticationEntryPoint,
            CustomAccessDeniedHandler accessDeniedHandler
    ) {

        this.authenticationEntryPoint = authenticationEntryPoint;
        this.accessDeniedHandler = accessDeniedHandler;
    }

    @Bean
    public AuthenticationManager authenticationManager(
            CustomUserDetailsService userDetailsService,
            PasswordEncoder passwordEncoder
    ) {

        DaoAuthenticationProvider provider =
                new DaoAuthenticationProvider(userDetailsService);

        provider.setPasswordEncoder(passwordEncoder);

        return new ProviderManager(provider);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http
    ) throws Exception {

        http
                .csrf(AbstractHttpConfigurer::disable) // Disable CSRF protection for stateless REST APIs

                .formLogin(AbstractHttpConfigurer::disable) // Disable form-based login since we are using JWT for authentication

                .httpBasic(AbstractHttpConfigurer::disable) // Disable HTTP Basic authentication since we are using JWT for authentication

                .requestCache(AbstractHttpConfigurer::disable) // Disable request caching since we are using JWT for authentication

                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .authorizeHttpRequests(auth -> auth

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/auth/login"
                        ).permitAll() // Allow login endpoint without authentication

                        .requestMatchers(
                                "/actuator/health"
                        ).permitAll() // Allow health endpoint without authentication

                        .requestMatchers(
                                "/mock/email"
                        ).permitAll()

                        .requestMatchers(
                                "/api/tasks",
                                "/api/tasks/**"
                        ).
                        authenticated() // Require authentication for task-related endpoints

                        .requestMatchers(
                                "/api/admin/jobs",
                                "/api/admin/jobs/**"
                        ).authenticated()
                        .anyRequest().denyAll()
                )

                .exceptionHandling(exception -> exception

                        .authenticationEntryPoint(
                                authenticationEntryPoint
                        )

                        .accessDeniedHandler(
                                accessDeniedHandler
                        )
                )

                .oauth2ResourceServer(oauth -> oauth

                        .jwt(jwt -> {}) // Enable JWT-based authentication for OAuth2 resource server

                        .authenticationEntryPoint(
                                authenticationEntryPoint
                        )

                        .accessDeniedHandler(
                                accessDeniedHandler
                        )
                );

        return http.build();
    }
}
package com.zubair.ecommerce.config;

import com.zubair.ecommerce.filter.JwtAuthenticationFilter;
import com.zubair.ecommerce.handler.SecurityErrorWriter;
import com.zubair.ecommerce.repository.AccessTokenRepository;
import com.zubair.ecommerce.service.impl.CustomUserDetailsServiceImpl;
import com.zubair.ecommerce.util.JwtUtil;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(
            UserDetailsService userDetailsService,
            PasswordEncoder passwordEncoder) {

        DaoAuthenticationProvider provider =
                new DaoAuthenticationProvider(userDetailsService);

        provider.setPasswordEncoder(passwordEncoder);

        return new ProviderManager(provider);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtUtil jwtUtil,
            CustomUserDetailsServiceImpl userDetailsService,
            AccessTokenRepository accessTokenRepository,
            SecurityErrorWriter securityErrorWriter)
            throws Exception {

        JwtAuthenticationFilter jwtFilter =
                new JwtAuthenticationFilter(
                        jwtUtil, userDetailsService, accessTokenRepository, securityErrorWriter
                );

        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((request, response, exception) ->
                                securityErrorWriter.write(
                                        request, response, "auth.required",
                                        HttpServletResponse.SC_UNAUTHORIZED
                                ))
                        .accessDeniedHandler((request, response, exception) ->
                                securityErrorWriter.write(
                                        request, response, "auth.access-denied",
                                        HttpServletResponse.SC_FORBIDDEN
                                ))
                )
                .authorizeHttpRequests(authorize -> authorize
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/auth/register/customer",
                                "/api/auth/register/seller",
                                "/api/auth/resend-activation",
                                "/api/auth/login",
                                "/api/auth/refresh",
                                "/api/auth/forgot-password"
                        ).permitAll()
                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/auth/activate",
                                "/api/auth/reset-password"
                        ).permitAll()
                        .requestMatchers(
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/v3/api-docs/**"
                        ).permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/customer/**").hasRole("CUSTOMER")
                        .requestMatchers("/api/seller/**").hasRole("SELLER")
                        .anyRequest().authenticated()
                )
                .addFilterBefore(
                        jwtFilter,
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }
}
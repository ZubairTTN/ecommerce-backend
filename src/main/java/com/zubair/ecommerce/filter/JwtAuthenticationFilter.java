package com.zubair.ecommerce.filter;

import com.zubair.ecommerce.service.impl.CustomUserDetails;
import com.zubair.ecommerce.service.impl.CustomUserDetailsServiceImpl;
import com.zubair.ecommerce.util.JwtUtil;
import com.zubair.ecommerce.handler.SecurityErrorWriter;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AccountStatusUserDetailsChecker;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;
import com.zubair.ecommerce.repository.AccessTokenRepository;
import java.time.Instant;
import java.io.IOException;

@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final CustomUserDetailsServiceImpl userDetailsService;
    private final AccessTokenRepository accessTokenRepository;
    private final SecurityErrorWriter securityErrorWriter;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String header = request.getHeader("Authorization");

        if (header == null || !header.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = header.substring(7);

        try {
            Claims claims = jwtUtil.parseAccessToken(token);
            String email = claims.getSubject();

            if (email == null || email.isBlank()) {
                throw new BadCredentialsException("Token identity is missing");
            }

            CustomUserDetails userDetails =
                    (CustomUserDetails) userDetailsService
                            .loadUserByUsername(email);

            String tokenUserId = claims.get("userId", String.class);

            if (!userDetails.getUserId().toString().equals(tokenUserId)) {
                throw new BadCredentialsException("Token identity mismatch");
            }

            new AccountStatusUserDetailsChecker().check(userDetails);

            String jti = claims.getId();

            if (jti == null || jti.isBlank()) {
                throw new BadCredentialsException("Token identifier is missing");
            }

            boolean tokenIsActive =
                    accessTokenRepository.existsByJtiAndUser_IdAndExpiresAtAfter(
                            jti,
                            userDetails.getUserId(),
                            Instant.now()
                    );

            if (!tokenIsActive) {
                throw new BadCredentialsException("Access token is revoked or expired");
            }

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(
                            userDetails,
                            null,
                            userDetails.getAuthorities()
                    );

            authentication.setDetails(
                    new WebAuthenticationDetailsSource()
                            .buildDetails(request)
            );

            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(authentication);
            SecurityContextHolder.setContext(context);

        } catch (JwtException
                 | AuthenticationException
                 | IllegalArgumentException exception) {

            SecurityContextHolder.clearContext();

            securityErrorWriter.write(
                    request,
                    response,
                    "auth.access-token-invalid",
                    HttpServletResponse.SC_UNAUTHORIZED
            );
            return;
        }

        filterChain.doFilter(request, response);
    }
}
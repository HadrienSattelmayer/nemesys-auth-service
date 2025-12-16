package com.nemesys.auth.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class InternalAuthFilter extends OncePerRequestFilter {

    private static final String INTERNAL_AUTH_HEADER = "X-Internal-Auth";
    private final String internalAuthToken;

    public InternalAuthFilter(@Value("${auth.internal.token}") String internalAuthToken) {
        this.internalAuthToken = internalAuthToken;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        
        String path = request.getRequestURI();
        
        if ("/auth/introspect".equals(path)) {
            String authHeader = request.getHeader(INTERNAL_AUTH_HEADER);
            
            if (authHeader == null || !authHeader.equals(internalAuthToken)) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.setContentType("application/json");
                response.getWriter().write("{\"error\":\"Unauthorized\",\"message\":\"Invalid or missing X-Internal-Auth header\"}");
                return;
            }
        }
        
        filterChain.doFilter(request, response);
    }
}

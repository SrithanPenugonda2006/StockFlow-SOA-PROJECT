package com.omnistock.inventory_service.security;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.*;

@Component
public class JwtSecurityFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtSecurityFilter.class);

    private final JwtTokenValidator jwtValidator;

    public JwtSecurityFilter(JwtTokenValidator jwtValidator) {
        this.jwtValidator = jwtValidator;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }

        String uri = request.getRequestURI();
        String method = request.getMethod();
        boolean isPublic = isPublicEndpoint(uri, method);

        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);

        // Reject unauthenticated access to protected endpoints
        if (!isPublic && (authHeader == null || !authHeader.startsWith("Bearer "))) {
            sendJsonError(response, HttpStatus.UNAUTHORIZED, "UNAUTHORIZED",
                    "Missing or invalid authorization header", uri);
            return;
        }

        HeaderMapRequestWrapper requestWrapper = new HeaderMapRequestWrapper(request);

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            try {
                jwtValidator.validateToken(token);
                Claims claims = jwtValidator.getClaims(token);

                String subject = claims.getSubject();
                String role = claims.get("role", String.class);

                requestWrapper.addHeader("X-Auth-User-Id", subject);
                requestWrapper.addHeader("X-Auth-User-Role", role);
            } catch (Exception e) {
                if (!isPublic) {
                    log.error("JWT validation error on {}: {}", uri, e.getMessage());
                    sendJsonError(response, HttpStatus.UNAUTHORIZED, "UNAUTHORIZED",
                            "JWT Token Validation Failed: " + e.getMessage(), uri);
                    return;
                }
            }
        }

        filterChain.doFilter(requestWrapper, response);
    }

    private boolean isPublicEndpoint(String uri, String method) {
        if (uri.startsWith("/actuator") || uri.startsWith("/v3/api-docs") ||
                uri.startsWith("/swagger-ui") || uri.equals("/swagger-ui.html") ||
                uri.startsWith("/webjars") || uri.equals("/error")) {
            return true;
        }
        // Public inventory lookups: product stock and warehouse locations (GET only)
        if ("GET".equalsIgnoreCase(method)) {
            if (uri.startsWith("/api/inventory/product") ||
                uri.equals("/api/inventory/warehouses") ||
                uri.matches("^/api/inventory/warehouses/\\d+$")) {
                return true;
            }
        }
        return false;
    }

    private void sendJsonError(HttpServletResponse response, HttpStatus status, String error, String message, String path)
            throws IOException {
        response.setStatus(status.value());
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        String json = String.format(
                "{\"timestamp\":\"%s\",\"status\":%d,\"error\":\"%s\",\"message\":\"%s\",\"path\":\"%s\"}",
                LocalDateTime.now(),
                status.value(),
                error,
                message.replace("\"", "\\\""),
                path
        );
        response.getWriter().write(json);
    }

    public static class HeaderMapRequestWrapper extends HttpServletRequestWrapper {
        private final Map<String, String> headerMap = new HashMap<>();

        public HeaderMapRequestWrapper(HttpServletRequest request) {
            super(request);
        }

        public void addHeader(String name, String value) {
            if (value != null) {
                headerMap.put(name.toLowerCase(), value);
            }
        }

        @Override
        public String getHeader(String name) {
            if ("X-Auth-User-Id".equalsIgnoreCase(name) || "X-Auth-User-Role".equalsIgnoreCase(name)) {
                return headerMap.get(name.toLowerCase());
            }
            if (headerMap.containsKey(name.toLowerCase())) {
                return headerMap.get(name.toLowerCase());
            }
            return super.getHeader(name);
        }

        @Override
        public Enumeration<String> getHeaders(String name) {
            if ("X-Auth-User-Id".equalsIgnoreCase(name) || "X-Auth-User-Role".equalsIgnoreCase(name)) {
                String val = headerMap.get(name.toLowerCase());
                return val != null ? Collections.enumeration(Collections.singletonList(val)) : Collections.emptyEnumeration();
            }
            if (headerMap.containsKey(name.toLowerCase())) {
                return Collections.enumeration(Collections.singletonList(headerMap.get(name.toLowerCase())));
            }
            return super.getHeaders(name);
        }

        @Override
        public Enumeration<String> getHeaderNames() {
            List<String> names = new ArrayList<>(Collections.list(super.getHeaderNames()));
            names.removeIf(n -> "X-Auth-User-Id".equalsIgnoreCase(n) || "X-Auth-User-Role".equalsIgnoreCase(n));
            for (String key : headerMap.keySet()) {
                names.add(key);
            }
            return Collections.enumeration(names);
        }
    }
}

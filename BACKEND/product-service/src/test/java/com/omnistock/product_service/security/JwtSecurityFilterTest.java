package com.omnistock.product_service.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JwtSecurityFilterTest {

    @Mock
    private JwtTokenValidator jwtValidator;

    @InjectMocks
    private JwtSecurityFilter jwtSecurityFilter;

    @Mock
    private FilterChain filterChain;

    @Test
    void doFilterInternal_OptionsRequest_PassesThrough() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("OPTIONS", "/api/products");
        MockHttpServletResponse response = new MockHttpServletResponse();

        jwtSecurityFilter.doFilterInternal(request, response, filterChain);

        verify(filterChain, times(1)).doFilter(request, response);
    }

    @Test
    void doFilterInternal_PublicGet_NoToken_StripsForgedRole() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/products");
        request.addHeader("X-Auth-User-Role", "ADMIN");
        request.addHeader("X-Auth-User-Id", "attacker");
        MockHttpServletResponse response = new MockHttpServletResponse();

        jwtSecurityFilter.doFilterInternal(request, response, filterChain);

        verify(filterChain, times(1)).doFilter(argThat(req -> {
            JwtSecurityFilter.HeaderMapRequestWrapper wrapper = (JwtSecurityFilter.HeaderMapRequestWrapper) req;
            return wrapper.getHeader("X-Auth-User-Role") == null &&
                   wrapper.getHeader("X-Auth-User-Id") == null;
        }), eq(response));
    }

    @Test
    void doFilterInternal_ProtectedPost_NoToken_Returns401Json() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/products");
        request.addHeader("X-Auth-User-Role", "ADMIN"); // Forged header without token!
        MockHttpServletResponse response = new MockHttpServletResponse();

        jwtSecurityFilter.doFilterInternal(request, response, filterChain);

        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_UNAUTHORIZED);
        assertThat(response.getContentType()).contains("application/json");
        assertThat(response.getContentAsString()).contains("UNAUTHORIZED");
        assertThat(response.getContentAsString()).contains("Missing or invalid authorization header");
        verify(filterChain, never()).doFilter(any(), any());
    }

    @Test
    void doFilterInternal_ProtectedPost_InvalidToken_Returns401Json() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/products");
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer invalid.token");
        MockHttpServletResponse response = new MockHttpServletResponse();

        doThrow(new JwtException("Signature mismatch")).when(jwtValidator).validateToken("invalid.token");

        jwtSecurityFilter.doFilterInternal(request, response, filterChain);

        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_UNAUTHORIZED);
        assertThat(response.getContentAsString()).contains("JWT Token Validation Failed");
        verify(filterChain, never()).doFilter(any(), any());
    }

    @Test
    void doFilterInternal_ProtectedPost_ValidToken_InjectsVerifiedClaims() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/products");
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer valid.admin.token");
        MockHttpServletResponse response = new MockHttpServletResponse();

        Claims claims = Jwts.claims().subject("admin_user").add("role", "ADMIN").build();
        doNothing().when(jwtValidator).validateToken("valid.admin.token");
        when(jwtValidator.getClaims("valid.admin.token")).thenReturn(claims);

        jwtSecurityFilter.doFilterInternal(request, response, filterChain);

        verify(filterChain, times(1)).doFilter(argThat(req -> {
            JwtSecurityFilter.HeaderMapRequestWrapper wrapper = (JwtSecurityFilter.HeaderMapRequestWrapper) req;
            return "admin_user".equals(wrapper.getHeader("X-Auth-User-Id")) &&
                   "ADMIN".equals(wrapper.getHeader("X-Auth-User-Role"));
        }), eq(response));
    }

    @Test
    void doFilterInternal_ClientForgedAdmin_WithCustomerToken_OverridesToCustomer() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/products");
        request.addHeader("X-Auth-User-Role", "ADMIN"); // Forged!
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer cust.token");
        MockHttpServletResponse response = new MockHttpServletResponse();

        Claims claims = Jwts.claims().subject("cust_42").add("role", "CUSTOMER").build();
        doNothing().when(jwtValidator).validateToken("cust.token");
        when(jwtValidator.getClaims("cust.token")).thenReturn(claims);

        jwtSecurityFilter.doFilterInternal(request, response, filterChain);

        verify(filterChain, times(1)).doFilter(argThat(req -> {
            JwtSecurityFilter.HeaderMapRequestWrapper wrapper = (JwtSecurityFilter.HeaderMapRequestWrapper) req;
            return "cust_42".equals(wrapper.getHeader("X-Auth-User-Id")) &&
                   "CUSTOMER".equals(wrapper.getHeader("X-Auth-User-Role")); // Overridden to verified role!
        }), eq(response));
    }
}

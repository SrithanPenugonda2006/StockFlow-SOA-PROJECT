package com.omnistock.api_gateway.filter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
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
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthenticationFilterTest {

    @Mock
    private RouteValidator validator;

    @Mock
    private JwtUtil jwtUtil;

    @InjectMocks
    private AuthenticationFilter authenticationFilter;

    @Mock
    private FilterChain filterChain;

    @Test
    void doFilterInternal_OptionsRequest_PassesThroughImmediately() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("OPTIONS", "/api/orders");
        MockHttpServletResponse response = new MockHttpServletResponse();

        authenticationFilter.doFilterInternal(request, response, filterChain);

        verify(filterChain, times(1)).doFilter(request, response);
    }

    @Test
    void doFilterInternal_SecuredRoute_NoAuthHeader_Returns401Json() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/orders");
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(validator.isSecured(request)).thenReturn(true);

        authenticationFilter.doFilterInternal(request, response, filterChain);

        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_UNAUTHORIZED);
        assertThat(response.getContentType()).contains("application/json");
        assertThat(response.getContentAsString()).contains("UNAUTHORIZED");
        assertThat(response.getContentAsString()).contains("Missing or invalid authorization header");
        verify(filterChain, never()).doFilter(any(), any());
    }

    @Test
    void doFilterInternal_SecuredRoute_InvalidToken_Returns401Json() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/orders");
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer invalid.token.value");
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(validator.isSecured(request)).thenReturn(true);
        doThrow(new JwtException("Signature verification failed")).when(jwtUtil).validateToken("invalid.token.value");

        authenticationFilter.doFilterInternal(request, response, filterChain);

        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_UNAUTHORIZED);
        assertThat(response.getContentAsString()).contains("JWT Token Validation Failed");
        verify(filterChain, never()).doFilter(any(), any());
    }

    @Test
    void doFilterInternal_SecuredRoute_ValidToken_AttachesHeadersAndContinuesChain() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/orders");
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer valid.jwt.token");
        MockHttpServletResponse response = new MockHttpServletResponse();

        Claims claims = Jwts.claims().subject("admin_user").add("role", "ADMIN").build();

        doNothing().when(jwtUtil).validateToken("valid.jwt.token");
        when(jwtUtil.getClaims("valid.jwt.token")).thenReturn(claims);

        authenticationFilter.doFilterInternal(request, response, filterChain);

        verify(filterChain, times(1)).doFilter(argThat(req -> {
            AuthenticationFilter.HeaderMapRequestWrapper wrapper = (AuthenticationFilter.HeaderMapRequestWrapper) req;
            return "admin_user".equals(wrapper.getHeader("X-Auth-User-Id")) &&
                   "ADMIN".equals(wrapper.getHeader("X-Auth-User-Role"));
        }), eq(response));
    }

    @Test
    void doFilterInternal_ClientForgedHeaders_OnPublicRoute_StripsForgedRole() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/products");
        request.addHeader("X-Auth-User-Role", "ADMIN");
        request.addHeader("X-Auth-User-Id", "attacker_root");
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(validator.isSecured(request)).thenReturn(false);

        authenticationFilter.doFilterInternal(request, response, filterChain);

        verify(filterChain, times(1)).doFilter(argThat(req -> {
            AuthenticationFilter.HeaderMapRequestWrapper wrapper = (AuthenticationFilter.HeaderMapRequestWrapper) req;
            return wrapper.getHeader("X-Auth-User-Role") == null &&
                   wrapper.getHeader("X-Auth-User-Id") == null;
        }), eq(response));
    }

    @Test
    void doFilterInternal_ClientForgedAdminHeader_WithCustomerToken_OverridesToCustomer() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/orders");
        request.addHeader("X-Auth-User-Role", "ADMIN");
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer cust.token");
        MockHttpServletResponse response = new MockHttpServletResponse();

        Claims claims = Jwts.claims().subject("cust_123").add("role", "CUSTOMER").build();
        doNothing().when(jwtUtil).validateToken("cust.token");
        when(jwtUtil.getClaims("cust.token")).thenReturn(claims);

        authenticationFilter.doFilterInternal(request, response, filterChain);

        verify(filterChain, times(1)).doFilter(argThat(req -> {
            AuthenticationFilter.HeaderMapRequestWrapper wrapper = (AuthenticationFilter.HeaderMapRequestWrapper) req;
            return "cust_123".equals(wrapper.getHeader("X-Auth-User-Id")) &&
                   "CUSTOMER".equals(wrapper.getHeader("X-Auth-User-Role"));
        }), eq(response));
    }
}

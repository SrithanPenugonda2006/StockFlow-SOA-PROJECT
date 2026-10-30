package com.omnistock.auth_service;

import com.omnistock.auth_service.security.AdminSecurityService;
import com.omnistock.auth_service.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminSecurityServiceTest {

    @Mock
    private JwtUtil jwtUtil;

    @InjectMocks
    private AdminSecurityService adminSecurityService;

    @Test
    void checkAdminAccess_WithAdminHeader_Succeeds() {
        assertThatCode(() -> adminSecurityService.checkAdminAccess("ADMIN", null))
                .doesNotThrowAnyException();
    }

    @Test
    void checkAdminAccess_WithManagerHeader_Throws403Forbidden() {
        assertThatThrownBy(() -> adminSecurityService.checkAdminAccess("MANAGER", null))
                .isInstanceOf(ResponseStatusException.class)
                .matches(e -> ((ResponseStatusException) e).getStatusCode() == HttpStatus.FORBIDDEN);
    }

    @Test
    void checkAdminAccess_WithCustomerHeader_Throws403Forbidden() {
        assertThatThrownBy(() -> adminSecurityService.checkAdminAccess("CUSTOMER", null))
                .isInstanceOf(ResponseStatusException.class)
                .matches(e -> ((ResponseStatusException) e).getStatusCode() == HttpStatus.FORBIDDEN);
    }

    @Test
    void checkAdminAccess_WithNullHeaderAndNoToken_Throws403Forbidden() {
        assertThatThrownBy(() -> adminSecurityService.checkAdminAccess(null, null))
                .isInstanceOf(ResponseStatusException.class)
                .matches(e -> ((ResponseStatusException) e).getStatusCode() == HttpStatus.FORBIDDEN);
    }

    @Test
    void checkAdminAccess_WithTokenAdminRole_Succeeds() {
        when(jwtUtil.extractRole("valid.token")).thenReturn("ADMIN");

        assertThatCode(() -> adminSecurityService.checkAdminAccess(null, "Bearer valid.token"))
                .doesNotThrowAnyException();
    }

    @Test
    void checkAdminAccess_WithTokenCustomerRole_Throws403Forbidden() {
        when(jwtUtil.extractRole("customer.token")).thenReturn("CUSTOMER");

        assertThatThrownBy(() -> adminSecurityService.checkAdminAccess(null, "Bearer customer.token"))
                .isInstanceOf(ResponseStatusException.class)
                .matches(e -> ((ResponseStatusException) e).getStatusCode() == HttpStatus.FORBIDDEN);
    }

    @Test
    void extractActor_PrefersUserHeader() {
        String actor = adminSecurityService.extractActor("custom_admin", "Bearer token");
        assertThat(actor).isEqualTo("custom_admin");
    }

    @Test
    void extractActor_FallsBackToTokenUsername() {
        when(jwtUtil.extractUsername("token")).thenReturn("token_admin");
        String actor = adminSecurityService.extractActor(null, "Bearer token");
        assertThat(actor).isEqualTo("token_admin");
    }

    @Test
    void extractActor_FallsBackToDefault() {
        String actor = adminSecurityService.extractActor(null, null);
        assertThat(actor).isEqualTo("admin");
    }
}

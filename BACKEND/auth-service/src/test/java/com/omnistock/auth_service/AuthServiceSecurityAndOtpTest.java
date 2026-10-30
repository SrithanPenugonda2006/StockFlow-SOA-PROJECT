package com.omnistock.auth_service;

import com.omnistock.auth_service.controller.AuthController;
import com.omnistock.auth_service.dto.*;
import com.omnistock.auth_service.entity.PasswordResetToken;
import com.omnistock.auth_service.entity.User;
import com.omnistock.auth_service.repository.PasswordResetTokenRepository;
import com.omnistock.auth_service.repository.UserRepository;
import com.omnistock.auth_service.security.JwtUtil;
import com.omnistock.auth_service.service.EmailService;
import com.omnistock.auth_service.service.OtpVerificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceSecurityAndOtpTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordResetTokenRepository resetTokenRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private EmailService emailService;

    @Mock
    private OtpVerificationService otpVerificationService;

    @InjectMocks
    private AuthController authController;

    private User sampleUser;

    @BeforeEach
    void setUp() {
        sampleUser = new User();
        sampleUser.setId(1L);
        sampleUser.setUsername("testadmin");
        sampleUser.setEmail("admin@example.com");
        sampleUser.setRole("ADMIN");
        sampleUser.setPasswordHash("encodedPass");
        sampleUser.setMustChangePassword(false);
    }

    @Test
    void login_ValidCredentials_ReturnsJwtToken() {
        AuthRequest request = new AuthRequest();
        request.setUsername("testadmin");
        request.setPassword("password123");

        Authentication auth = mock(Authentication.class);
        when(auth.isAuthenticated()).thenReturn(true);
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(auth);
        when(userRepository.findByUsername("testadmin")).thenReturn(Optional.of(sampleUser));
        when(jwtUtil.generateToken("testadmin", "ADMIN")).thenReturn("mocked.jwt.token");

        ResponseEntity<?> response = authController.login(request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isInstanceOf(AuthResponse.class);
        AuthResponse authResponse = (AuthResponse) response.getBody();
        assertThat(authResponse.getToken()).isEqualTo("mocked.jwt.token");
        assertThat(authResponse.getMustChangePassword()).isFalse();
    }

    @Test
    void login_InvalidCredentials_ThrowsBadCredentialsException() {
        AuthRequest request = new AuthRequest();
        request.setUsername("testadmin");
        request.setPassword("wrongpassword");

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThatThrownBy(() -> authController.login(request))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessageContaining("Bad credentials");
    }

    @Test
    void verifyOtp_ValidOtp_ReturnsSuccess() {
        VerifyOtpRequest request = new VerifyOtpRequest();
        request.setEmail("user@example.com");
        request.setOtp("123456");

        when(otpVerificationService.verifyOtp("user@example.com", "123456"))
                .thenReturn(new OtpVerificationService.OtpResult(true, "OTP verified successfully.", false));

        ResponseEntity<?> response = authController.verifyOtp(request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<?, ?> body = (Map<?, ?>) response.getBody();
        assertThat(body.get("verified")).isEqualTo(true);
    }

    @Test
    void verifyOtp_InvalidOtp_Returns400BadRequest() {
        VerifyOtpRequest request = new VerifyOtpRequest();
        request.setEmail("user@example.com");
        request.setOtp("000000");

        when(otpVerificationService.verifyOtp("user@example.com", "000000"))
                .thenReturn(new OtpVerificationService.OtpResult(false, "Invalid OTP provided.", false));

        ResponseEntity<?> response = authController.verifyOtp(request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        Map<?, ?> body = (Map<?, ?>) response.getBody();
        assertThat(body.get("message")).isEqualTo("Invalid OTP provided.");
    }

    @Test
    void verifyOtp_ExpiredOtp_Returns400BadRequest() {
        VerifyOtpRequest request = new VerifyOtpRequest();
        request.setEmail("user@example.com");
        request.setOtp("999999");

        when(otpVerificationService.verifyOtp("user@example.com", "999999"))
                .thenReturn(new OtpVerificationService.OtpResult(false, "OTP has expired. Please request a new one.", true));

        ResponseEntity<?> response = authController.verifyOtp(request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        Map<?, ?> body = (Map<?, ?>) response.getBody();
        assertThat(body.get("message")).isEqualTo("OTP has expired. Please request a new one.");
    }

    @Test
    void forgotPassword_RegisteredEmail_GeneratesTokenAndReturnsGenericSuccess() {
        when(userRepository.findByEmailIgnoreCase("admin@example.com")).thenReturn(Optional.of(sampleUser));
        when(resetTokenRepository.findByUserIdAndUsedFalse(1L)).thenReturn(List.of());

        ResponseEntity<?> response = authController.forgotPassword(Map.of("email", "admin@example.com"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<?, ?> body = (Map<?, ?>) response.getBody();
        assertThat(body.get("success")).isEqualTo(true);
        verify(resetTokenRepository, times(1)).save(any(PasswordResetToken.class));
        verify(emailService, times(1)).sendPasswordResetEmail(eq("admin@example.com"), anyString(), anyString());
    }

    @Test
    void forgotPassword_UnregisteredEmail_ReturnsGenericSuccessAntiEnumeration() {
        when(userRepository.findByEmailIgnoreCase("unknown@example.com")).thenReturn(Optional.empty());

        ResponseEntity<?> response = authController.forgotPassword(Map.of("email", "unknown@example.com"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<?, ?> body = (Map<?, ?>) response.getBody();
        assertThat(body.get("success")).isEqualTo(true);
        verify(resetTokenRepository, never()).save(any(PasswordResetToken.class));
        verify(emailService, never()).sendPasswordResetEmail(anyString(), anyString(), anyString());
    }

    @Test
    void verifyResetToken_MissingToken_ReturnsInvalid() {
        ResponseEntity<?> response = authController.verifyResetToken("");
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<?, ?> body = (Map<?, ?>) response.getBody();
        assertThat(body.get("valid")).isEqualTo(false);
    }

    @Test
    void resetPassword_ShortPassword_Returns400BadRequest() {
        ResponseEntity<?> response = authController.resetPassword(Map.of("token", "someToken", "newPassword", "123"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        Map<?, ?> body = (Map<?, ?>) response.getBody();
        assertThat(body.get("message")).isEqualTo("Password must be at least 6 characters.");
    }
}

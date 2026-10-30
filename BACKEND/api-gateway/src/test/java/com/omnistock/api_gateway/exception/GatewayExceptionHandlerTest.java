package com.omnistock.api_gateway.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.net.ConnectException;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class GatewayExceptionHandlerTest {

    private GatewayExceptionHandler exceptionHandler;
    private MockHttpServletRequest request;

    @BeforeEach
    void setUp() {
        exceptionHandler = new GatewayExceptionHandler();
        request = new MockHttpServletRequest("GET", "/api/products");
    }

    @Test
    void handleServiceUnavailable_WithConnectException_Returns503Json() {
        ConnectException ex = new ConnectException("Connection refused");

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleServiceUnavailable(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(503);
        assertThat(response.getBody().get("error")).isEqualTo("SERVICE_UNAVAILABLE");
        assertThat(response.getBody().get("path")).isEqualTo("/api/products");
    }

    @Test
    void handleIllegalState_WithNoInstancesAvailable_Returns503Json() {
        IllegalStateException ex = new IllegalStateException("No instances available for PRODUCT-SERVICE");

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleIllegalState(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(503);
        assertThat(response.getBody().get("error")).isEqualTo("SERVICE_UNAVAILABLE");
        assertThat(response.getBody().get("message").toString()).contains("No active instances found");
    }

    @Test
    void handleNotFound_Returns404Json() {
        NoResourceFoundException ex = new NoResourceFoundException(HttpMethod.GET, "/api/unknown-endpoint", "Resource not found");
        request.setRequestURI("/api/unknown-endpoint");

        ResponseEntity<Map<String, Object>> response = exceptionHandler.handleNotFound(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo(404);
        assertThat(response.getBody().get("error")).isEqualTo("NOT_FOUND");
        assertThat(response.getBody().get("path")).isEqualTo("/api/unknown-endpoint");
    }
}

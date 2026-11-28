package com.omnistock.api_gateway.filter;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.assertj.core.api.Assertions.assertThat;

class RouteValidatorTest {

    private RouteValidator validator;

    @BeforeEach
    void setUp() {
        validator = new RouteValidator();
    }

    @Test
    void openApiEndpoints_AreUnsecured() {
        MockHttpServletRequest apiLoginReq = new MockHttpServletRequest("POST", "/api/auth/login");
        assertThat(validator.isSecured(apiLoginReq)).isFalse();

        MockHttpServletRequest directLoginReq = new MockHttpServletRequest("POST", "/auth/login");
        assertThat(validator.isSecured(directLoginReq)).isFalse();

        MockHttpServletRequest registerReq = new MockHttpServletRequest("POST", "/api/auth/register");
        assertThat(validator.isSecured(registerReq)).isFalse();

        MockHttpServletRequest sendOtpReq = new MockHttpServletRequest("POST", "/api/auth/send-otp");
        assertThat(validator.isSecured(sendOtpReq)).isFalse();

        MockHttpServletRequest verifyOtpReq = new MockHttpServletRequest("POST", "/api/auth/verify-otp");
        assertThat(validator.isSecured(verifyOtpReq)).isFalse();

        MockHttpServletRequest forgotPassReq = new MockHttpServletRequest("POST", "/api/auth/forgot-password");
        assertThat(validator.isSecured(forgotPassReq)).isFalse();

        MockHttpServletRequest actuatorReq = new MockHttpServletRequest("GET", "/actuator/health");
        assertThat(validator.isSecured(actuatorReq)).isFalse();
    }

    @Test
    void publicCatalogBrowsing_IsUnsecured() {
        MockHttpServletRequest getProductsReq = new MockHttpServletRequest("GET", "/api/products");
        assertThat(validator.isSecured(getProductsReq)).isFalse();

        MockHttpServletRequest getProductByIdReq = new MockHttpServletRequest("GET", "/api/products/42");
        assertThat(validator.isSecured(getProductByIdReq)).isFalse();

        MockHttpServletRequest getInventoryProductReq = new MockHttpServletRequest("GET", "/api/inventory/product/10");
        assertThat(validator.isSecured(getInventoryProductReq)).isFalse();
    }

    @Test
    void mutatingProductEndpoints_AreSecured() {
        MockHttpServletRequest postProductReq = new MockHttpServletRequest("POST", "/api/products");
        assertThat(validator.isSecured(postProductReq)).isTrue();

        MockHttpServletRequest putProductReq = new MockHttpServletRequest("PUT", "/api/products/1");
        assertThat(validator.isSecured(putProductReq)).isTrue();

        MockHttpServletRequest deleteProductReq = new MockHttpServletRequest("DELETE", "/api/products/1");
        assertThat(validator.isSecured(deleteProductReq)).isTrue();
    }

    @Test
    void ordersEndpoints_AreSecured() {
        MockHttpServletRequest postOrderReq = new MockHttpServletRequest("POST", "/api/orders");
        assertThat(validator.isSecured(postOrderReq)).isTrue();

        MockHttpServletRequest getOrdersReq = new MockHttpServletRequest("GET", "/api/orders");
        assertThat(validator.isSecured(getOrdersReq)).isTrue();
    }

    @Test
    void adminEndpoints_AreSecured() {
        MockHttpServletRequest adminUsersReq = new MockHttpServletRequest("GET", "/api/admin/users");
        assertThat(validator.isSecured(adminUsersReq)).isTrue();
    }
}

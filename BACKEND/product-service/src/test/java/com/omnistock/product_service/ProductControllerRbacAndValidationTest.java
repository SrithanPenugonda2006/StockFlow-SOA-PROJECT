package com.omnistock.product_service;

import com.omnistock.product_service.controller.ProductController;
import com.omnistock.product_service.dto.ProductDTO;
import com.omnistock.product_service.exception.UnauthorizedException;
import com.omnistock.product_service.service.ProductService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductControllerRbacAndValidationTest {

    @Mock
    private ProductService productService;

    @InjectMocks
    private ProductController productController;

    private ProductDTO sampleProductDTO;

    @BeforeEach
    void setUp() {
        sampleProductDTO = new ProductDTO();
        sampleProductDTO.setId(1L);
        sampleProductDTO.setName("Ergonomic Keyboard");
        sampleProductDTO.setSku("KB-001");
        sampleProductDTO.setPrice(new BigDecimal("120.00"));
        sampleProductDTO.setCategory("Peripherals");
    }

    @Test
    void createProduct_WithAdminRole_Returns201Created() {
        when(productService.createProduct(any(ProductDTO.class))).thenReturn(sampleProductDTO);

        ResponseEntity<ProductDTO> response = productController.createProduct(sampleProductDTO, "ADMIN");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getSku()).isEqualTo("KB-001");
    }

    @Test
    void createProduct_WithManagerRole_Returns201Created() {
        when(productService.createProduct(any(ProductDTO.class))).thenReturn(sampleProductDTO);

        ResponseEntity<ProductDTO> response = productController.createProduct(sampleProductDTO, "MANAGER");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void createProduct_WithCustomerRole_Throws403UnauthorizedException() {
        assertThatThrownBy(() -> productController.createProduct(sampleProductDTO, "CUSTOMER"))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("Only ADMIN or MANAGER");
        verify(productService, never()).createProduct(any());
    }

    @Test
    void createProduct_WithNullRole_Throws403UnauthorizedException() {
        assertThatThrownBy(() -> productController.createProduct(sampleProductDTO, null))
                .isInstanceOf(UnauthorizedException.class);
        verify(productService, never()).createProduct(any());
    }

    @Test
    void updateProduct_WithAdminRole_Returns200Ok() {
        when(productService.updateProduct(eq(1L), any(ProductDTO.class))).thenReturn(sampleProductDTO);

        ResponseEntity<ProductDTO> response = productController.updateProduct(1L, sampleProductDTO, "ADMIN");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void updateProduct_WithCustomerRole_Throws403UnauthorizedException() {
        assertThatThrownBy(() -> productController.updateProduct(1L, sampleProductDTO, "CUSTOMER"))
                .isInstanceOf(UnauthorizedException.class);
        verify(productService, never()).updateProduct(anyLong(), any());
    }

    @Test
    void deleteProduct_WithAdminRole_Returns204NoContent() {
        doNothing().when(productService).deleteProduct(1L);

        ResponseEntity<Void> response = productController.deleteProduct(1L, "ADMIN");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        verify(productService, times(1)).deleteProduct(1L);
    }

    @Test
    void deleteProduct_WithManagerRole_Throws403UnauthorizedException() {
        assertThatThrownBy(() -> productController.deleteProduct(1L, "MANAGER"))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("Only ADMIN can delete products");
        verify(productService, never()).deleteProduct(anyLong());
    }

    @Test
    void deleteProduct_WithCustomerRole_Throws403UnauthorizedException() {
        assertThatThrownBy(() -> productController.deleteProduct(1L, "CUSTOMER"))
                .isInstanceOf(UnauthorizedException.class);
        verify(productService, never()).deleteProduct(anyLong());
    }

    @Test
    void getProduct_PublicCatalog_DoesNotRequireRole() {
        when(productService.getProduct(1L)).thenReturn(sampleProductDTO);

        ResponseEntity<ProductDTO> response = productController.getProduct(1L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().getName()).isEqualTo("Ergonomic Keyboard");
    }

    @Test
    void getProductBySku_PublicCatalog_DoesNotRequireRole() {
        when(productService.getProductBySku("KB-001")).thenReturn(sampleProductDTO);

        ResponseEntity<ProductDTO> response = productController.getProductBySku("KB-001");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().getSku()).isEqualTo("KB-001");
    }
}

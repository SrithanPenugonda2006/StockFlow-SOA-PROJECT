package com.omnistock.product_service.controller;

import com.omnistock.product_service.dto.ProductDTO;
import com.omnistock.product_service.exception.UnauthorizedException;
import com.omnistock.product_service.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    @Autowired
    private ProductService productService;

    private void verifyAdminOrManager(String role) {
        if (role == null || (!"ADMIN".equalsIgnoreCase(role) && !"MANAGER".equalsIgnoreCase(role))) {
            throw new UnauthorizedException("Access Denied: Only ADMIN or MANAGER can perform this product operation.");
        }
    }

    private void verifyAdmin(String role) {
        if (role == null || !"ADMIN".equalsIgnoreCase(role)) {
            throw new UnauthorizedException("Access Denied: Only ADMIN can delete products.");
        }
    }

    @PostMapping
    public ResponseEntity<ProductDTO> createProduct(
            @Valid @RequestBody ProductDTO productDTO,
            @RequestHeader(value = "X-Auth-User-Role", required = false) String role) {
        verifyAdminOrManager(role);
        ProductDTO createdProduct = productService.createProduct(productDTO);
        return new ResponseEntity<>(createdProduct, HttpStatus.CREATED);
    }

    @GetMapping
    public ResponseEntity<Page<ProductDTO>> getProducts(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String category,
            Pageable pageable) {
        return ResponseEntity.ok(productService.getProducts(name, category, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductDTO> getProduct(@PathVariable Long id) {
        return ResponseEntity.ok(productService.getProduct(id));
    }
    
    @GetMapping("/sku/{sku}")
    public ResponseEntity<ProductDTO> getProductBySku(@PathVariable String sku) {
        return ResponseEntity.ok(productService.getProductBySku(sku));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProductDTO> updateProduct(
            @PathVariable Long id, 
            @Valid @RequestBody ProductDTO productDTO,
            @RequestHeader(value = "X-Auth-User-Role", required = false) String role) {
        verifyAdminOrManager(role);
        return ResponseEntity.ok(productService.updateProduct(id, productDTO));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProduct(
            @PathVariable Long id,
            @RequestHeader(value = "X-Auth-User-Role", required = false) String role) {
        verifyAdmin(role);
        productService.deleteProduct(id);
        return ResponseEntity.noContent().build();
    }
}

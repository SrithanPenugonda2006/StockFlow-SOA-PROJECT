package com.omnistock.product_service.controller;

import com.omnistock.product_service.dto.BrandDTO;
import com.omnistock.product_service.exception.UnauthorizedException;
import com.omnistock.product_service.service.BrandService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products/brands")
public class BrandController {

    @Autowired
    private BrandService brandService;

    private void verifyAdminOrManager(String role) {
        if (role == null || (!"ADMIN".equalsIgnoreCase(role) && !"MANAGER".equalsIgnoreCase(role))) {
            throw new UnauthorizedException("Access Denied: Only ADMIN or MANAGER can manage brands.");
        }
    }

    private void verifyAdmin(String role) {
        if (role == null || !"ADMIN".equalsIgnoreCase(role)) {
            throw new UnauthorizedException("Access Denied: Only ADMIN can delete brands.");
        }
    }

    @GetMapping
    public ResponseEntity<List<BrandDTO>> getBrands(@RequestParam(required = false) String search) {
        return ResponseEntity.ok(brandService.getAllBrands(search));
    }

    @GetMapping("/{id}")
    public ResponseEntity<BrandDTO> getBrandById(@PathVariable Long id) {
        return ResponseEntity.ok(brandService.getBrandById(id));
    }

    @PostMapping
    public ResponseEntity<BrandDTO> createBrand(
            @Valid @RequestBody BrandDTO brandDTO,
            @RequestHeader(value = "X-Auth-User-Role", required = false) String role) {
        verifyAdminOrManager(role);
        BrandDTO created = brandService.createBrand(brandDTO);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<BrandDTO> updateBrand(
            @PathVariable Long id,
            @Valid @RequestBody BrandDTO brandDTO,
            @RequestHeader(value = "X-Auth-User-Role", required = false) String role) {
        verifyAdminOrManager(role);
        return ResponseEntity.ok(brandService.updateBrand(id, brandDTO));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBrand(
            @PathVariable Long id,
            @RequestHeader(value = "X-Auth-User-Role", required = false) String role) {
        verifyAdmin(role);
        brandService.deleteBrand(id);
        return ResponseEntity.noContent().build();
    }
}

package com.omnistock.product_service.controller;

import com.omnistock.product_service.dto.CategoryDTO;
import com.omnistock.product_service.exception.UnauthorizedException;
import com.omnistock.product_service.service.CategoryService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products/categories")
public class CategoryController {

    @Autowired
    private CategoryService categoryService;

    private void verifyAdminOrManager(String role) {
        if (role == null || (!"ADMIN".equalsIgnoreCase(role) && !"MANAGER".equalsIgnoreCase(role))) {
            throw new UnauthorizedException("Access Denied: Only ADMIN or MANAGER can manage categories.");
        }
    }

    private void verifyAdmin(String role) {
        if (role == null || !"ADMIN".equalsIgnoreCase(role)) {
            throw new UnauthorizedException("Access Denied: Only ADMIN can delete categories.");
        }
    }

    @GetMapping
    public ResponseEntity<List<CategoryDTO>> getCategories(@RequestParam(required = false) String search) {
        return ResponseEntity.ok(categoryService.getAllCategories(search));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CategoryDTO> getCategoryById(@PathVariable Long id) {
        return ResponseEntity.ok(categoryService.getCategoryById(id));
    }

    @PostMapping
    public ResponseEntity<CategoryDTO> createCategory(
            @Valid @RequestBody CategoryDTO categoryDTO,
            @RequestHeader(value = "X-Auth-User-Role", required = false) String role) {
        verifyAdminOrManager(role);
        CategoryDTO created = categoryService.createCategory(categoryDTO);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<CategoryDTO> updateCategory(
            @PathVariable Long id,
            @Valid @RequestBody CategoryDTO categoryDTO,
            @RequestHeader(value = "X-Auth-User-Role", required = false) String role) {
        verifyAdminOrManager(role);
        return ResponseEntity.ok(categoryService.updateCategory(id, categoryDTO));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCategory(
            @PathVariable Long id,
            @RequestHeader(value = "X-Auth-User-Role", required = false) String role) {
        verifyAdmin(role);
        categoryService.deleteCategory(id);
        return ResponseEntity.noContent().build();
    }
}

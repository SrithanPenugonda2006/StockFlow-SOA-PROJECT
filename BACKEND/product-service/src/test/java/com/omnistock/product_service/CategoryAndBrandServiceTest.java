package com.omnistock.product_service;

import com.omnistock.product_service.dto.BrandDTO;
import com.omnistock.product_service.dto.CategoryDTO;
import com.omnistock.product_service.entity.Brand;
import com.omnistock.product_service.entity.Category;
import com.omnistock.product_service.exception.BrandAlreadyExistsException;
import com.omnistock.product_service.exception.BrandInUseException;
import com.omnistock.product_service.exception.CategoryAlreadyExistsException;
import com.omnistock.product_service.exception.CategoryInUseException;
import com.omnistock.product_service.repository.BrandRepository;
import com.omnistock.product_service.repository.CategoryRepository;
import com.omnistock.product_service.repository.ProductRepository;
import com.omnistock.product_service.service.BrandService;
import com.omnistock.product_service.service.CategoryService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CategoryAndBrandServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private BrandRepository brandRepository;

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private CategoryService categoryService;

    @InjectMocks
    private BrandService brandService;

    @Test
    void createCategory_Valid_ReturnsCreated() {
        CategoryDTO dto = new CategoryDTO(null, "Audio Equipment", "Headphones and Speakers", 0L);
        Category saved = new Category("Audio Equipment", "Headphones and Speakers");
        saved.setId(10L);

        when(categoryRepository.existsByNameIgnoreCase("Audio Equipment")).thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenReturn(saved);
        when(productRepository.countByCategoryIgnoreCase("Audio Equipment")).thenReturn(0L);

        CategoryDTO result = categoryService.createCategory(dto);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(10L);
        assertThat(result.getName()).isEqualTo("Audio Equipment");
    }

    @Test
    void createCategory_DuplicateName_ThrowsCategoryAlreadyExistsException() {
        CategoryDTO dto = new CategoryDTO(null, "Audio Equipment", "Desc", 0L);
        when(categoryRepository.existsByNameIgnoreCase("Audio Equipment")).thenReturn(true);

        assertThatThrownBy(() -> categoryService.createCategory(dto))
                .isInstanceOf(CategoryAlreadyExistsException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void deleteCategory_InUseByProducts_ThrowsCategoryInUseException() {
        Category cat = new Category("Electronics", "Desc");
        cat.setId(1L);

        when(categoryRepository.findById(1L)).thenReturn(Optional.of(cat));
        when(productRepository.countByCategoryIgnoreCase("Electronics")).thenReturn(5L);

        assertThatThrownBy(() -> categoryService.deleteCategory(1L))
                .isInstanceOf(CategoryInUseException.class)
                .hasMessageContaining("cannot be deleted because 5 products are assigned");
        verify(categoryRepository, never()).delete(any());
    }

    @Test
    void createBrand_Valid_ReturnsCreated() {
        BrandDTO dto = new BrandDTO(null, "Logitech", "Switzerland", "ACTIVE", "Peripherals manufacturer", 0L);
        Brand saved = new Brand("Logitech", "Switzerland", "ACTIVE");
        saved.setId(5L);

        when(brandRepository.existsByNameIgnoreCase("Logitech")).thenReturn(false);
        when(brandRepository.save(any(Brand.class))).thenReturn(saved);
        when(productRepository.countByBrandIgnoreCase("Logitech")).thenReturn(0L);

        BrandDTO result = brandService.createBrand(dto);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(5L);
        assertThat(result.getName()).isEqualTo("Logitech");
    }

    @Test
    void createBrand_DuplicateName_ThrowsBrandAlreadyExistsException() {
        BrandDTO dto = new BrandDTO(null, "Logitech", "Switzerland", "ACTIVE", "Desc", 0L);
        when(brandRepository.existsByNameIgnoreCase("Logitech")).thenReturn(true);

        assertThatThrownBy(() -> brandService.createBrand(dto))
                .isInstanceOf(BrandAlreadyExistsException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void deleteBrand_InUseByProducts_ThrowsBrandInUseException() {
        Brand brand = new Brand("Sony", "Japan", "ACTIVE");
        brand.setId(2L);

        when(brandRepository.findById(2L)).thenReturn(Optional.of(brand));
        when(productRepository.countByBrandIgnoreCase("Sony")).thenReturn(3L);

        assertThatThrownBy(() -> brandService.deleteBrand(2L))
                .isInstanceOf(BrandInUseException.class)
                .hasMessageContaining("cannot be deleted because 3 products are assigned");
        verify(brandRepository, never()).delete(any());
    }
}

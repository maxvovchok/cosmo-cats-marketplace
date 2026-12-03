package com.cosmocats.marketplace.application.category;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.cosmocats.marketplace.application.exception.CategoryAlreadyExistsException;
import com.cosmocats.marketplace.application.exception.CategoryInUseException;
import com.cosmocats.marketplace.application.exception.CategoryNotFoundException;
import com.cosmocats.marketplace.domain.category.Category;
import com.cosmocats.marketplace.domain.category.CategoryRepository;
import com.cosmocats.marketplace.domain.product.ProductRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CategoryServiceImplTest {

    private static final Category TOYS = Category.builder().id(1L).name("Toys").build();

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private CategoryServiceImpl categoryService;

    @Test
    void listsAndGetsCategories() {
        when(categoryRepository.findAll()).thenReturn(List.of(TOYS));
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(TOYS));

        assertThat(categoryService.getCategories()).containsExactly(TOYS);
        assertThat(categoryService.getCategory(1L)).isEqualTo(TOYS);
    }

    @Test
    void missingCategoryIsNotFound() {
        when(categoryRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.getCategory(9L)).isInstanceOf(CategoryNotFoundException.class);
    }

    @Test
    void createsCategoryWithFreeName() {
        when(categoryRepository.findByNameIgnoreCase("Drinks")).thenReturn(Optional.empty());
        when(categoryRepository.save(any())).thenAnswer(invocation -> ((Category) invocation.getArgument(0)).toBuilder().id(5L).build());

        assertThat(categoryService.createCategory("Drinks").getId()).isEqualTo(5L);
    }

    @Test
    void duplicateNameIsRejected() {
        when(categoryRepository.findByNameIgnoreCase("toys")).thenReturn(Optional.of(TOYS));

        assertThatThrownBy(() -> categoryService.createCategory("toys")).isInstanceOf(CategoryAlreadyExistsException.class);
        verify(categoryRepository, never()).save(any());
    }

    @Test
    void renameKeepsIdAndAllowsOwnName() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(TOYS));
        when(categoryRepository.findByNameIgnoreCase("TOYS")).thenReturn(Optional.of(TOYS));
        when(categoryRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        assertThat(categoryService.renameCategory(1L, "TOYS")).isEqualTo(TOYS.toBuilder().name("TOYS").build());
    }

    @Test
    void renameToAnotherCategoryNameIsRejected() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(TOYS));
        when(categoryRepository.findByNameIgnoreCase("Food")).thenReturn(Optional.of(Category.builder().id(2L).name("Food").build()));

        assertThatThrownBy(() -> categoryService.renameCategory(1L, "Food")).isInstanceOf(CategoryAlreadyExistsException.class);
    }

    @Test
    void deletesEmptyCategory() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(TOYS));
        when(productRepository.existsByCategoryId(1L)).thenReturn(false);

        categoryService.deleteCategory(1L);

        verify(categoryRepository).deleteById(1L);
    }

    @Test
    void categoryWithProductsCannotBeDeleted() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(TOYS));
        when(productRepository.existsByCategoryId(1L)).thenReturn(true);

        assertThatThrownBy(() -> categoryService.deleteCategory(1L)).isInstanceOf(CategoryInUseException.class);
        verify(categoryRepository, never()).deleteById(any());
    }
}

package com.cosmocats.marketplace.application.product;

import static com.cosmocats.marketplace.support.TestProducts.starYarn;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.cosmocats.marketplace.application.exception.CategoryNotFoundException;
import com.cosmocats.marketplace.application.exception.ProductAlreadyExistsException;
import com.cosmocats.marketplace.domain.category.Category;
import com.cosmocats.marketplace.domain.category.CategoryRepository;
import com.cosmocats.marketplace.domain.product.Product;
import com.cosmocats.marketplace.domain.product.ProductRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProductValidationServiceImplTest {

    private static final Category TOYS = Category.builder().id(1L).name("Toys").build();

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private ProductValidationServiceImpl validationService;

    @Test
    void passesForUniqueNameInExistingCategory() {
        Product yarn = starYarn();
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(TOYS));
        when(productRepository.findByCategoryIdAndNameIgnoreCase(1L, "Star Yarn")).thenReturn(Optional.empty());

        assertThatCode(() -> validationService.validateForSave(yarn, null)).doesNotThrowAnyException();
    }

    @Test
    void rejectsUnknownCategoryBeforeLookingForDuplicates() {
        Product yarn = starYarn().toBuilder().categoryId(42L).build();
        when(categoryRepository.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> validationService.validateForSave(yarn, null))
                .isInstanceOf(CategoryNotFoundException.class)
                .hasMessageContaining("42");
        verifyNoInteractions(productRepository);
    }

    @Test
    void rejectsDuplicateNameInSameCategory() {
        Product yarn = starYarn();
        Product other = yarn.toBuilder().id(UUID.randomUUID()).build();
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(TOYS));
        when(productRepository.findByCategoryIdAndNameIgnoreCase(1L, "Star Yarn")).thenReturn(Optional.of(other));

        assertThatThrownBy(() -> validationService.validateForSave(yarn, null))
                .isInstanceOf(ProductAlreadyExistsException.class);
    }

    @Test
    void productMayKeepItsOwnNameOnUpdate() {
        Product yarn = starYarn();
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(TOYS));
        when(productRepository.findByCategoryIdAndNameIgnoreCase(1L, "Star Yarn")).thenReturn(Optional.of(yarn));

        assertThatCode(() -> validationService.validateForSave(yarn, yarn.getId())).doesNotThrowAnyException();
    }
}

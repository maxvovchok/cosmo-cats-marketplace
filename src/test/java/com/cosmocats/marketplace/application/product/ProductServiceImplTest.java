package com.cosmocats.marketplace.application.product;

import static com.cosmocats.marketplace.support.TestProducts.named;
import static com.cosmocats.marketplace.support.TestProducts.starYarn;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.cosmocats.marketplace.application.exception.CategoryNotFoundException;
import com.cosmocats.marketplace.application.exception.ProductAlreadyExistsException;
import com.cosmocats.marketplace.application.exception.ProductNotFoundException;
import com.cosmocats.marketplace.domain.product.Product;
import com.cosmocats.marketplace.domain.product.ProductRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProductServiceImplTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private ProductValidationService productValidationService;

    @InjectMocks
    private ProductServiceImpl productService;

    @Test
    void getProductsSortsByNameAndCutsThePage() {
        when(productRepository.findAll()).thenReturn(List.of(named("comet"), named("Asteroid"), named("Moon"), named("Star")));

        PagedResult<Product> page = productService.getProducts(1, 2);

        assertThat(page.content()).extracting(Product::getName).containsExactly("Moon", "Star");
        assertThat(page.page()).isEqualTo(1);
        assertThat(page.size()).isEqualTo(2);
        assertThat(page.totalElements()).isEqualTo(4);
        assertThat(page.totalPages()).isEqualTo(2);
    }

    @Test
    void getProductsBeyondLastPageIsEmpty() {
        when(productRepository.findAll()).thenReturn(List.of(named("Star")));

        PagedResult<Product> page = productService.getProducts(5, 10);

        assertThat(page.content()).isEmpty();
        assertThat(page.totalElements()).isEqualTo(1);
    }

    @Test
    void getProductReturnsStoredProduct() {
        Product yarn = starYarn();
        when(productRepository.findById(yarn.getId())).thenReturn(Optional.of(yarn));

        assertThat(productService.getProduct(yarn.getId())).isEqualTo(yarn);
    }

    @Test
    void getProductThrowsWhenMissing() {
        UUID id = UUID.randomUUID();
        when(productRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getProduct(id))
                .isInstanceOf(ProductNotFoundException.class)
                .hasMessageContaining(id.toString());
    }

    @Test
    void createProductAssignsNewIdAndSaves() {
        Product request = starYarn().toBuilder().id(null).build();
        when(productRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        Product created = productService.createProduct(request);

        ArgumentCaptor<Product> saved = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).save(saved.capture());
        assertThat(created.getId()).isNotNull();
        assertThat(saved.getValue()).isEqualTo(created);
        assertThat(created.getName()).isEqualTo("Star Yarn");
        verify(productValidationService).validateForSave(eq(request), isNull());
    }

    @Test
    void createProductDoesNotSaveWhenValidationFails() {
        Product request = starYarn();
        doThrow(new ProductAlreadyExistsException("Star Yarn", 1L))
                .when(productValidationService).validateForSave(request, null);

        assertThatThrownBy(() -> productService.createProduct(request)).isInstanceOf(ProductAlreadyExistsException.class);
        verify(productRepository, never()).save(any());
    }

    @Test
    void updateProductKeepsTheIdFromThePath() {
        Product existing = starYarn();
        Product changes = named("Comet Yarn");
        when(productRepository.findById(existing.getId())).thenReturn(Optional.of(existing));
        when(productRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        Product updated = productService.updateProduct(existing.getId(), changes);

        assertThat(updated.getId()).isEqualTo(existing.getId());
        assertThat(updated.getName()).isEqualTo("Comet Yarn");
        verify(productValidationService).validateForSave(changes, existing.getId());
    }

    @Test
    void updateProductThrowsAndDoesNotCreateWhenMissing() {
        UUID id = UUID.randomUUID();
        when(productRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.updateProduct(id, starYarn())).isInstanceOf(ProductNotFoundException.class);
        verify(productRepository, never()).save(any());
    }

    @Test
    void updateProductDoesNotSaveWhenCategoryIsUnknown() {
        Product existing = starYarn();
        Product changes = existing.toBuilder().categoryId(99L).build();
        when(productRepository.findById(existing.getId())).thenReturn(Optional.of(existing));
        doThrow(new CategoryNotFoundException(99L)).when(productValidationService).validateForSave(changes, existing.getId());

        assertThatThrownBy(() -> productService.updateProduct(existing.getId(), changes))
                .isInstanceOf(CategoryNotFoundException.class);
        verify(productRepository, never()).save(any());
    }

    @Test
    void deleteProductRemovesIt() {
        UUID id = UUID.randomUUID();
        when(productRepository.deleteById(id)).thenReturn(true);

        productService.deleteProduct(id);

        verify(productRepository).deleteById(id);
    }

    @Test
    void deleteProductThrowsWhenMissing() {
        UUID id = UUID.randomUUID();
        when(productRepository.deleteById(id)).thenReturn(false);

        assertThatThrownBy(() -> productService.deleteProduct(id)).isInstanceOf(ProductNotFoundException.class);
    }
}

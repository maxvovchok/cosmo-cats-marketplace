package com.cosmocats.marketplace.application.product;

import static com.cosmocats.marketplace.support.TestProducts.named;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.cosmocats.marketplace.domain.category.Category;
import com.cosmocats.marketplace.domain.category.CategoryRepository;
import com.cosmocats.marketplace.domain.product.Product;
import com.cosmocats.marketplace.domain.product.ProductRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class KittyProductServiceImplTest {

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private KittyProductServiceImpl kittyProductService;

    @Test
    void returnsProductsOfTheToysCategory() {
        when(categoryRepository.findByNameIgnoreCase("Toys")).thenReturn(Optional.of(Category.builder().id(51L).name("Toys").build()));
        when(productRepository.findByCategoryId(51L)).thenReturn(List.of(named("Comet Wand"), named("Moon Ball")));

        assertThat(kittyProductService.getKittyProducts()).extracting(Product::getName).containsExactly("Comet Wand", "Moon Ball");
    }

    @Test
    void noToysCategoryMeansNoKittyProducts() {
        when(categoryRepository.findByNameIgnoreCase("Toys")).thenReturn(Optional.empty());

        assertThat(kittyProductService.getKittyProducts()).isEmpty();
        verifyNoInteractions(productRepository);
    }
}

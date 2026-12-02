package com.cosmocats.marketplace.application.product;

import static com.cosmocats.marketplace.support.TestProducts.named;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.cosmocats.marketplace.domain.product.Product;
import com.cosmocats.marketplace.domain.product.ProductRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class KittyProductServiceImplTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private KittyProductServiceImpl kittyProductService;

    @Test
    void returnsOnlyToysSortedByName() {
        Product milk = named("Star Milk").toBuilder().categoryId(2L).build();
        when(productRepository.findAll()).thenReturn(List.of(named("Moon Ball"), milk, named("Comet Wand")));

        assertThat(kittyProductService.getKittyProducts()).extracting(Product::getName).containsExactly("Comet Wand", "Moon Ball");
    }
}

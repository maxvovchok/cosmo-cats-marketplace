package com.cosmocats.marketplace.infrastructure.persistence;

import static com.cosmocats.marketplace.support.TestProducts.starYarn;
import static org.assertj.core.api.Assertions.assertThat;

import com.cosmocats.marketplace.domain.product.Product;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class InMemoryRepositoriesTest {

    private final InMemoryProductRepository products = new InMemoryProductRepository();
    private final InMemoryCategoryRepository categories = new InMemoryCategoryRepository();

    @Test
    void startsWithSeedData() {
        assertThat(products.findAll()).isNotEmpty();
    }

    @Test
    void savesFindsAndDeletes() {
        Product yarn = starYarn();

        products.save(yarn);

        assertThat(products.findById(yarn.getId())).contains(yarn);
        assertThat(products.deleteById(yarn.getId())).isTrue();
        assertThat(products.findById(yarn.getId())).isEmpty();
        assertThat(products.deleteById(yarn.getId())).isFalse();
    }

    @Test
    void findsByNameIgnoringCaseOnlyInsideTheCategory() {
        products.save(starYarn());

        assertThat(products.findByCategoryIdAndNameIgnoreCase(1L, "STAR yarn")).isPresent();
        assertThat(products.findByCategoryIdAndNameIgnoreCase(2L, "Star Yarn")).isEmpty();
    }

    @Test
    void deleteAllEmptiesTheStore() {
        products.deleteAll();

        assertThat(products.findAll()).isEmpty();
        assertThat(products.findById(UUID.randomUUID())).isEmpty();
    }

    @Test
    void categoriesAreSeeded() {
        assertThat(categories.findById(1L)).hasValueSatisfying(c -> assertThat(c.getName()).isEqualTo("Toys"));
        assertThat(categories.findById(404L)).isEmpty();
        assertThat(categories.findById(null)).isEmpty();
    }
}

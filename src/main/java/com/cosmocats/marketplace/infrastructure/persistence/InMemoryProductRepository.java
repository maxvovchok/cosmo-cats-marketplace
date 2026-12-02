package com.cosmocats.marketplace.infrastructure.persistence;

import com.cosmocats.marketplace.domain.product.Product;
import com.cosmocats.marketplace.domain.product.ProductRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

/**
 * Mock storage until the database is connected (lab 3). Seeded with a few cosmic goods.
 */
@Repository
public class InMemoryProductRepository implements ProductRepository {

    private final Map<UUID, Product> products = new ConcurrentHashMap<>();

    public InMemoryProductRepository() {
        seed("Anti-gravity Star Yarn", "A yarn ball that floats in zero gravity", "12.99", 100, 1L);
        seed("Milky Way Cosmic Milk", "Fresh milk straight from the galaxy", "4.50", 50, 2L);
        seed("Comet Tail Feather Wand", "Teaser toy made of a real comet tail", "7.25", 30, 1L);
        seed("Nebula Catnip", "Catnip grown in the Orion nebula", "3.10", 200, 2L);
    }

    private void seed(String name, String description, String price, int stock, Long categoryId) {
        UUID id = UUID.randomUUID();
        products.put(id, Product.builder()
                .id(id)
                .name(name)
                .description(description)
                .price(new BigDecimal(price))
                .stockQuantity(stock)
                .categoryId(categoryId)
                .sellerEmail("seller@cosmo-cats.space")
                .build());
    }

    @Override
    public List<Product> findAll() {
        return List.copyOf(products.values());
    }

    @Override
    public Optional<Product> findById(UUID id) {
        return Optional.ofNullable(products.get(id));
    }

    @Override
    public Optional<Product> findByCategoryIdAndNameIgnoreCase(Long categoryId, String name) {
        return products.values().stream()
                .filter(p -> p.getCategoryId().equals(categoryId) && p.getName().equalsIgnoreCase(name))
                .findFirst();
    }

    @Override
    public Product save(Product product) {
        products.put(product.getId(), product);
        return product;
    }

    @Override
    public boolean deleteById(UUID id) {
        return products.remove(id) != null;
    }

    /** Restores the seed state; used by tests. */
    public void deleteAll() {
        products.clear();
    }
}

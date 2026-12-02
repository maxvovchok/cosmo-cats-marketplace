package com.cosmocats.marketplace.application.product;

import com.cosmocats.marketplace.application.exception.ProductNotFoundException;
import com.cosmocats.marketplace.domain.product.Product;
import com.cosmocats.marketplace.domain.product.ProductRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reads run in read-only transactions, every write is one transaction. The name uniqueness inside a category
 * is checked here for a clear error, and guaranteed by the unique index for concurrent requests.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final ProductValidationService productValidationService;

    @Override
    public PagedResult<Product> getProducts(int page, int size) {
        return new PagedResult<>(productRepository.findPage(page, size), page, size, productRepository.count());
    }

    @Override
    public Product getProduct(UUID id) {
        return productRepository.findById(id).orElseThrow(() -> new ProductNotFoundException(id));
    }

    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public Product createProduct(Product product) {
        productValidationService.validateForSave(product, null);
        Product created = productRepository.save(product.toBuilder().id(UUID.randomUUID()).build());
        log.info("Created product {} '{}'", created.getId(), created.getName());
        return created;
    }

    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public Product updateProduct(UUID id, Product product) {
        getProduct(id);
        productValidationService.validateForSave(product, id);
        Product updated = productRepository.save(product.toBuilder().id(id).build());
        log.info("Updated product {}", id);
        return updated;
    }

    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteProduct(UUID id) {
        if (!productRepository.deleteById(id)) {
            throw new ProductNotFoundException(id);
        }
        log.info("Deleted product {}", id);
    }
}

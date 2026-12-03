package com.cosmocats.marketplace.application.product;

import com.cosmocats.marketplace.application.exception.ProductNotFoundException;
import com.cosmocats.marketplace.domain.product.Product;
import com.cosmocats.marketplace.domain.product.ProductRepository;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.locks.ReentrantLock;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    /** Stable order for paging: by name, then by id for equal names. */
    private static final Comparator<Product> PAGE_ORDER = Comparator
            .comparing(Product::getName, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(Product::getId);

    private final ProductRepository productRepository;
    private final ProductValidationService productValidationService;

    /** Uniqueness check and write must happen together, otherwise two parallel creates both pass the check. */
    private final ReentrantLock writeLock = new ReentrantLock();

    @Override
    public PagedResult<Product> getProducts(int page, int size) {
        List<Product> all = productRepository.findAll().stream().sorted(PAGE_ORDER).toList();
        List<Product> content = all.stream().skip((long) page * size).limit(size).toList();
        return new PagedResult<>(content, page, size, all.size());
    }

    @Override
    public Product getProduct(UUID id) {
        return productRepository.findById(id).orElseThrow(() -> new ProductNotFoundException(id));
    }

    @Override
    public Product createProduct(Product product) {
        writeLock.lock();
        try {
            productValidationService.validateForSave(product, null);
            Product created = productRepository.save(product.toBuilder().id(UUID.randomUUID()).build());
            log.info("Created product {} '{}'", created.getId(), created.getName());
            return created;
        } finally {
            writeLock.unlock();
        }
    }

    @Override
    public Product updateProduct(UUID id, Product product) {
        writeLock.lock();
        try {
            getProduct(id);
            productValidationService.validateForSave(product, id);
            Product updated = productRepository.save(product.toBuilder().id(id).build());
            log.info("Updated product {}", id);
            return updated;
        } finally {
            writeLock.unlock();
        }
    }

    @Override
    public void deleteProduct(UUID id) {
        if (!productRepository.deleteById(id)) {
            throw new ProductNotFoundException(id);
        }
        log.info("Deleted product {}", id);
    }
}

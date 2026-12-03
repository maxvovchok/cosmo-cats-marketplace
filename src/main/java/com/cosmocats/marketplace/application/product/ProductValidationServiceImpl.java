package com.cosmocats.marketplace.application.product;

import com.cosmocats.marketplace.application.exception.CategoryNotFoundException;
import com.cosmocats.marketplace.application.exception.ProductAlreadyExistsException;
import com.cosmocats.marketplace.domain.category.CategoryRepository;
import com.cosmocats.marketplace.domain.product.Product;
import com.cosmocats.marketplace.domain.product.ProductRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ProductValidationServiceImpl implements ProductValidationService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    @Override
    public void validateForSave(Product product, UUID excludedProductId) {
        if (categoryRepository.findById(product.getCategoryId()).isEmpty()) {
            throw new CategoryNotFoundException(product.getCategoryId());
        }
        productRepository.findByCategoryIdAndNameIgnoreCase(product.getCategoryId(), product.getName())
                .filter(existing -> !existing.getId().equals(excludedProductId))
                .ifPresent(existing -> {
                    throw new ProductAlreadyExistsException(product.getName(), product.getCategoryId());
                });
    }
}

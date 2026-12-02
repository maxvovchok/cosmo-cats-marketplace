package com.cosmocats.marketplace.application.product;

import com.cosmocats.marketplace.domain.category.CategoryRepository;
import com.cosmocats.marketplace.domain.product.Product;
import com.cosmocats.marketplace.domain.product.ProductRepository;
import com.cosmocats.marketplace.featuretoggle.Feature;
import com.cosmocats.marketplace.featuretoggle.FeatureToggle;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@FeatureToggle(Feature.KITTY_PRODUCTS)
public class KittyProductServiceImpl implements KittyProductService {

    /** Ids come from a sequence and differ between databases, the name is the stable key. */
    static final String TOYS_CATEGORY = "Toys";

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    @Override
    public List<Product> getKittyProducts() {
        return categoryRepository.findByNameIgnoreCase(TOYS_CATEGORY)
                .map(toys -> productRepository.findByCategoryId(toys.getId()))
                .orElse(List.of());
    }
}

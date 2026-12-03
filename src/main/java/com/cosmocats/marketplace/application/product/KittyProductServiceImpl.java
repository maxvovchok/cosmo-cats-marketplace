package com.cosmocats.marketplace.application.product;

import com.cosmocats.marketplace.domain.product.Product;
import com.cosmocats.marketplace.domain.product.ProductRepository;
import com.cosmocats.marketplace.featuretoggle.Feature;
import com.cosmocats.marketplace.featuretoggle.FeatureToggle;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@FeatureToggle(Feature.KITTY_PRODUCTS)
public class KittyProductServiceImpl implements KittyProductService {

    static final long TOYS_CATEGORY_ID = 1L;

    private final ProductRepository productRepository;

    @Override
    public List<Product> getKittyProducts() {
        return productRepository.findAll().stream()
                .filter(product -> product.getCategoryId() == TOYS_CATEGORY_ID)
                .sorted(Comparator.comparing(Product::getName))
                .toList();
    }
}

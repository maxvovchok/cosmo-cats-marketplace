package com.cosmocats.marketplace.application.product;

import com.cosmocats.marketplace.domain.product.Product;
import java.util.UUID;

/** Business rules that need other data: the category must exist, the name must be unique in it. */
public interface ProductValidationService {

    void validateForSave(Product product, UUID excludedProductId);
}

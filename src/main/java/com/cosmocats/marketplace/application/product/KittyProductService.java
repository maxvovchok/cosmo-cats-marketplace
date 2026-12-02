package com.cosmocats.marketplace.application.product;

import com.cosmocats.marketplace.domain.product.Product;
import java.util.List;

/** Products for kittens: the toys category. */
public interface KittyProductService {

    List<Product> getKittyProducts();
}

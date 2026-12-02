package com.cosmocats.marketplace.application.product;

import com.cosmocats.marketplace.domain.product.Product;
import java.util.UUID;

public interface ProductService {

    PagedResult<Product> getProducts(int page, int size);

    Product getProduct(UUID id);

    Product createProduct(Product product);

    Product updateProduct(UUID id, Product product);

    void deleteProduct(UUID id);
}

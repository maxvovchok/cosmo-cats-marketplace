package com.cosmocats.marketplace.service;

import com.cosmocats.marketplace.model.Product;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class ProductService {

    public static Map<Long, Product> products = new HashMap<>();

    static {
        Product yarn = new Product();
        yarn.setId(1L);
        yarn.setName("Anti-gravity yarn ball");
        yarn.setDescription("Floats in zero gravity");
        yarn.setPrice(12.99);
        yarn.setCategory("toys");
        yarn.setStock(100);
        products.put(1L, yarn);

        Product milk = new Product();
        milk.setId(2L);
        milk.setName("Cosmic milk");
        milk.setDescription("Milk from the Milky Way");
        milk.setPrice(4.5);
        milk.setCategory("food");
        milk.setStock(50);
        products.put(2L, milk);
    }

    public List<Product> getAll() {
        return new ArrayList<>(products.values());
    }

    public Product getById(Long id) {
        return products.get(id);
    }

    public Product create(Product product) {
        Long id = (long) (products.size() + 1);
        product.setId(id);
        products.put(id, product);
        System.out.println("Created product " + product);
        return product;
    }

    public Product update(Long id, Product product) {
        product.setId(id);
        products.put(id, product);
        return product;
    }

    public void delete(Long id) {
        try {
            products.remove(id);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}

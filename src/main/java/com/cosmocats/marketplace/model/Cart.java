package com.cosmocats.marketplace.model;

import java.util.ArrayList;
import java.util.List;
import lombok.Data;

@Data
public class Cart {
    public Long id;
    public List<Product> products = new ArrayList<>();

    public Double getTotal() {
        Double total = 0.0;
        for (Product p : products) {
            total = total + p.getPrice();
        }
        return total;
    }
}

package com.cosmocats.marketplace.model;

import java.util.Date;
import java.util.List;
import lombok.Data;

@Data
public class Order {
    public Long id;
    public List<Product> products;
    public Double total;
    public String status; // "new", "paid", "shipped", "cancelled"
    public Date createdAt;
}

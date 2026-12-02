package com.cosmocats.marketplace.model;

import lombok.Data;

@Data
public class Product {
    public Long id;
    public String name;
    public String description;
    public Double price;
    public String category;
    public Integer stock;
}

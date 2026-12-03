package com.cosmocats.marketplace.web.product;

import com.cosmocats.marketplace.application.pricing.ProductPrice;
import com.cosmocats.marketplace.domain.product.Product;
import com.cosmocats.marketplace.web.product.dto.ProductPriceResponseDto;
import com.cosmocats.marketplace.web.product.dto.ProductRequestDto;
import com.cosmocats.marketplace.web.product.dto.ProductResponseDto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/** Maps between the web DTOs and the domain, at the controller boundary only. */
@Mapper(componentModel = "spring")
public interface ProductMapper {

    @Mapping(target = "id", ignore = true)
    Product toProduct(ProductRequestDto dto);

    ProductResponseDto toProductDto(Product product);

    ProductPriceResponseDto toPriceDto(ProductPrice price);
}

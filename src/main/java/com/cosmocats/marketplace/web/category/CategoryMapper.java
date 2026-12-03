package com.cosmocats.marketplace.web.category;

import com.cosmocats.marketplace.domain.category.Category;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface CategoryMapper {

    CategoryResponseDto toDto(Category category);
}

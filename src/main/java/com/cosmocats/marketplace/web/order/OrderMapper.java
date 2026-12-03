package com.cosmocats.marketplace.web.order;

import com.cosmocats.marketplace.application.order.OrderLine;
import com.cosmocats.marketplace.domain.order.Order;
import com.cosmocats.marketplace.domain.order.OrderItem;
import com.cosmocats.marketplace.web.order.dto.OrderItemRequestDto;
import com.cosmocats.marketplace.web.order.dto.OrderResponseDto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface OrderMapper {

    @Mapping(target = "orderNumber", source = "id")
    @Mapping(target = "total", expression = "java(order.total())")
    OrderResponseDto toDto(Order order);

    OrderResponseDto.OrderItemResponseDto toItemDto(OrderItem item);

    OrderLine toLine(OrderItemRequestDto item);
}

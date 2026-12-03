package com.cosmocats.marketplace.web.order;

import com.cosmocats.marketplace.application.order.OrderService;
import com.cosmocats.marketplace.domain.order.Order;
import com.cosmocats.marketplace.web.common.PageQuery;
import com.cosmocats.marketplace.web.common.PageResponse;
import com.cosmocats.marketplace.web.order.dto.OrderResponseDto;
import com.cosmocats.marketplace.web.order.dto.OrderStatusRequestDto;
import com.cosmocats.marketplace.web.order.dto.PlaceOrderRequestDto;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/** Orders are addressed by their natural id, the order number. */
@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final OrderMapper orderMapper;

    @PostMapping
    public ResponseEntity<OrderResponseDto> placeOrder(@Valid @RequestBody PlaceOrderRequestDto request) {
        Order order = orderService.placeOrder(
                request.customerEmail(), request.items().stream().map(orderMapper::toLine).toList());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{orderNumber}").buildAndExpand(order.getId()).toUri();
        return ResponseEntity.created(location).body(orderMapper.toDto(order));
    }

    @GetMapping
    public PageResponse<OrderResponseDto> getOrders(@Valid @ModelAttribute PageQuery pageQuery) {
        return PageResponse.of(orderService.getOrders(pageQuery.pageOrDefault(), pageQuery.sizeOrDefault()), orderMapper::toDto);
    }

    @GetMapping("/{orderNumber}")
    public OrderResponseDto getOrder(@PathVariable UUID orderNumber) {
        return orderMapper.toDto(orderService.getOrder(orderNumber));
    }

    @PutMapping("/{orderNumber}/status")
    public OrderResponseDto changeStatus(@PathVariable UUID orderNumber, @Valid @RequestBody OrderStatusRequestDto request) {
        return orderMapper.toDto(orderService.changeStatus(orderNumber, request.status()));
    }

    @DeleteMapping("/{orderNumber}")
    public ResponseEntity<Void> deleteOrder(@PathVariable UUID orderNumber) {
        orderService.deleteOrder(orderNumber);
        return ResponseEntity.noContent().build();
    }
}

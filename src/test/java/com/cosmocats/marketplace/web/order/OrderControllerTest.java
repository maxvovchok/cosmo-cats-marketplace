package com.cosmocats.marketplace.web.order;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cosmocats.marketplace.application.exception.InsufficientStockException;
import com.cosmocats.marketplace.application.exception.InvalidOrderStatusTransitionException;
import com.cosmocats.marketplace.application.exception.OrderNotFoundException;
import com.cosmocats.marketplace.application.exception.OrderedProductNotFoundException;
import com.cosmocats.marketplace.application.order.OrderLine;
import com.cosmocats.marketplace.application.order.OrderService;
import com.cosmocats.marketplace.application.product.PagedResult;
import com.cosmocats.marketplace.domain.order.Order;
import com.cosmocats.marketplace.domain.order.OrderItem;
import com.cosmocats.marketplace.domain.order.OrderStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import com.cosmocats.marketplace.support.WebSecurityTestConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(OrderController.class)
@Import({OrderMapperImpl.class, WebSecurityTestConfig.class})
@WithMockUser(roles = "ADMIN")
class OrderControllerTest {

    private static final String ORDERS = "/api/v1/orders";
    private static final UUID PRODUCT = UUID.randomUUID();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OrderService orderService;

    private final Order order = Order.restore(UUID.randomUUID(), "luna@space.io",
            List.of(new OrderItem(PRODUCT, 2, new BigDecimal("12.99"))), Instant.parse("2026-12-01T10:00:00Z"), OrderStatus.CREATED);

    private static String body(String email, String items) {
        return "{\"customerEmail\":\"%s\",\"items\":%s}".formatted(email, items);
    }

    @Test
    void placeOrderReturns201WithOrderNumberLocation() throws Exception {
        when(orderService.placeOrder("luna@space.io", List.of(new OrderLine(PRODUCT, 2)))).thenReturn(order);

        mockMvc.perform(post(ORDERS).contentType(MediaType.APPLICATION_JSON)
                        .content(body("luna@space.io", "[{\"productId\":\"%s\",\"quantity\":2}]".formatted(PRODUCT))))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith(ORDERS + "/" + order.getId())))
                .andExpect(jsonPath("$.orderNumber").value(order.getId().toString()))
                .andExpect(jsonPath("$.total").value(25.98))
                .andExpect(jsonPath("$.items[0].unitPrice").value(12.99));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"customerEmail\":\"bad\",\"items\":[{\"productId\":\"00000000-0000-0000-0000-000000000001\",\"quantity\":1}]}",
            "{\"customerEmail\":\"a@b.io\",\"items\":[]}",
            "{\"customerEmail\":\"a@b.io\",\"items\":[{\"productId\":null,\"quantity\":1}]}",
            "{\"customerEmail\":\"a@b.io\",\"items\":[{\"productId\":\"00000000-0000-0000-0000-000000000001\",\"quantity\":0}]}",
            "{\"customerEmail\":\"a@b.io\",\"items\":[null]}"})
    void invalidOrderIs400(String request) throws Exception {
        mockMvc.perform(post(ORDERS).contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("https://cosmo-cats.market/errors/validation"));
        verifyNoInteractions(orderService);
    }

    @Test
    void businessErrorsOfPlacingAnOrder() throws Exception {
        String request = body("a@b.io", "[{\"productId\":\"%s\",\"quantity\":5}]".formatted(PRODUCT));
        when(orderService.placeOrder(eq("a@b.io"), any()))
                .thenThrow(new InsufficientStockException("Star Yarn", 1, 5))
                .thenThrow(new OrderedProductNotFoundException(PRODUCT));

        mockMvc.perform(post(ORDERS).contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.type").value("https://cosmo-cats.market/errors/insufficient-stock"));
        mockMvc.perform(post(ORDERS).contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void getListAndMissing() throws Exception {
        UUID missing = UUID.randomUUID();
        when(orderService.getOrder(order.getId())).thenReturn(order);
        when(orderService.getOrder(missing)).thenThrow(new OrderNotFoundException(missing));
        when(orderService.getOrders(0, 20)).thenReturn(new PagedResult<>(List.of(order), 0, 20, 1));

        mockMvc.perform(get(ORDERS + "/{n}", order.getId())).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CREATED"));
        mockMvc.perform(get(ORDERS + "/{n}", missing)).andExpect(status().isNotFound());
        mockMvc.perform(get(ORDERS)).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void statusChanges() throws Exception {
        when(orderService.changeStatus(order.getId(), OrderStatus.PAID)).thenReturn(order);
        when(orderService.changeStatus(order.getId(), OrderStatus.DELIVERED)).thenThrow(new InvalidOrderStatusTransitionException("no"));
        when(orderService.changeStatus(order.getId(), OrderStatus.SHIPPED)).thenThrow(new ObjectOptimisticLockingFailureException("Order", 1L));

        mockMvc.perform(put(ORDERS + "/{n}/status", order.getId()).contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"PAID\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(put(ORDERS + "/{n}/status", order.getId()).contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"DELIVERED\"}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.type").value("https://cosmo-cats.market/errors/invalid-status-transition"));
        mockMvc.perform(put(ORDERS + "/{n}/status", order.getId()).contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"SHIPPED\"}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.type").value("https://cosmo-cats.market/errors/concurrent-update"));
        mockMvc.perform(put(ORDERS + "/{n}/status", order.getId()).contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"LOST\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").value("Field 'status' has a value of the wrong type"));
    }

    @Test
    void deleteOrder() throws Exception {
        UUID missing = UUID.randomUUID();
        doThrow(new OrderNotFoundException(missing)).when(orderService).deleteOrder(missing);

        mockMvc.perform(delete(ORDERS + "/{n}", order.getId())).andExpect(status().isNoContent());
        mockMvc.perform(delete(ORDERS + "/{n}", missing)).andExpect(status().isNotFound());
        verify(orderService).deleteOrder(order.getId());
    }
}

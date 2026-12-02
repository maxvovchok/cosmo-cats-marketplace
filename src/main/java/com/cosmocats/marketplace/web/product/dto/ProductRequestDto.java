package com.cosmocats.marketplace.web.product.dto;

import com.cosmocats.marketplace.web.validation.CosmicWordCheck;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** Body of create and update requests. Has no id: the server owns it. */
public record ProductRequestDto(
        @NotBlank @Size(min = 3, max = 100) @CosmicWordCheck String name,
        @Size(max = 500) String description,
        @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal price,
        @NotNull @PositiveOrZero @Max(1_000_000) Integer stockQuantity,
        @NotNull @Positive Long categoryId,
        @NotBlank @Email @Size(max = 254) String sellerEmail) {
}

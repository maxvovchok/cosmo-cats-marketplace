package com.cosmocats.marketplace.application.order;

import java.util.UUID;

/** What the cat wants to buy: a product and how many. */
public record OrderLine(UUID productId, int quantity) {
}

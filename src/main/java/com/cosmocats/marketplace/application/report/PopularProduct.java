package com.cosmocats.marketplace.application.report;

import java.util.UUID;

/** A line of the "what is bought most often" report for the Intergalactic Committee. */
public record PopularProduct(UUID productId, String productName, long totalQuantity, long orderCount) {
}

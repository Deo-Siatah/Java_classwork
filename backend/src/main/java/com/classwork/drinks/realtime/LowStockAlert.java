package com.classwork.drinks.realtime;

import java.time.OffsetDateTime;

/** Payload for {@code /topic/alerts}: a branch stock row fell below its minimum threshold. */
public record LowStockAlert(
        String branchName,
        String drinkName,
        int remainingQuantity,
        int threshold,
        OffsetDateTime alertTimestamp,
        String message) {
}

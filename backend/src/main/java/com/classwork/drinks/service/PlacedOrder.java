package com.classwork.drinks.service;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record PlacedOrder(
        Integer orderId,
        Integer customerId,
        Integer branchId,
        BigDecimal totalAmount,
        OffsetDateTime orderDate) {
}

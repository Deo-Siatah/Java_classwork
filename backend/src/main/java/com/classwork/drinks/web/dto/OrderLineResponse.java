package com.classwork.drinks.web.dto;

import com.classwork.drinks.domain.OrderItem;
import java.math.BigDecimal;

public record OrderLineResponse(
        Integer drinkId,
        String brandName,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal subtotal) {

    public static OrderLineResponse from(OrderItem item) {
        return new OrderLineResponse(
                item.getDrink().getDrinkId(),
                item.getDrink().getBrandName(),
                item.getQuantity(),
                item.getUnitPrice(),
                item.getSubtotal());
    }
}

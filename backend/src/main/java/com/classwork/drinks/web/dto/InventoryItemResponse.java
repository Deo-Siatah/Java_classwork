package com.classwork.drinks.web.dto;

import com.classwork.drinks.domain.Inventory;
import java.math.BigDecimal;

public record InventoryItemResponse(
        Integer drinkId,
        String brandName,
        String category,
        BigDecimal unitPrice,
        int quantity,
        int threshold,
        boolean belowThreshold) {

    public static InventoryItemResponse from(Inventory inventory) {
        return new InventoryItemResponse(
                inventory.getDrink().getDrinkId(),
                inventory.getDrink().getBrandName(),
                inventory.getDrink().getCategory(),
                inventory.getDrink().getUnitPrice(),
                inventory.getQuantity(),
                inventory.getMinThreshold(),
                inventory.isBelowThreshold());
    }
}

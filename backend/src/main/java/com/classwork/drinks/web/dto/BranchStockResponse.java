package com.classwork.drinks.web.dto;

import com.classwork.drinks.domain.Inventory;

/** One stock row seen from HQ: which branch, which drink, how many left. */
public record BranchStockResponse(
        Integer branchId,
        String branchName,
        Integer drinkId,
        String drinkName,
        int quantity,
        int threshold,
        boolean belowThreshold) {

    public static BranchStockResponse from(Inventory inventory) {
        return new BranchStockResponse(
                inventory.getBranch().getBranchId(),
                inventory.getBranch().getBranchName(),
                inventory.getDrink().getDrinkId(),
                inventory.getDrink().getBrandName(),
                inventory.getQuantity(),
                inventory.getMinThreshold(),
                inventory.isBelowThreshold());
    }
}

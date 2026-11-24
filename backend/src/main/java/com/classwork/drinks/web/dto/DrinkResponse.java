package com.classwork.drinks.web.dto;

import com.classwork.drinks.domain.Drink;
import java.math.BigDecimal;

public record DrinkResponse(Integer drinkId, String brandName, String category, BigDecimal unitPrice) {

    public static DrinkResponse from(Drink drink) {
        return new DrinkResponse(
                drink.getDrinkId(), drink.getBrandName(), drink.getCategory(), drink.getUnitPrice());
    }
}

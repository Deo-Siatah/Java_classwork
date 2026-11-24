package com.classwork.drinks.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record PlaceOrderRequest(
        @NotNull Integer customerId,
        @NotNull Integer branchId,
        @NotEmpty List<@Valid Line> items) {

    public record Line(
            @NotNull Integer drinkId,
            @NotNull @Min(1) Integer quantity) {
    }
}

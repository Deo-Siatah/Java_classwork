package com.classwork.drinks.web.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record RestockRequest(
        @NotNull Integer branchId,
        @NotNull Integer drinkId,
        @NotNull @Positive Integer quantity) {
}

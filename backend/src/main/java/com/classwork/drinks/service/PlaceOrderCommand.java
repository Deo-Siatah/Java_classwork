package com.classwork.drinks.service;

import java.util.List;

/**
 * Inbound order command. Deliberately carries no prices or total: the server prices every line from the
 * catalogue so a tampered client cannot change what is charged.
 */
public record PlaceOrderCommand(Integer customerId, Integer branchId, List<Line> items) {

    public record Line(Integer drinkId, Integer quantity) {
    }
}

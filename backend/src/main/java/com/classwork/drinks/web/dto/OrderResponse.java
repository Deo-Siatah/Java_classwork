package com.classwork.drinks.web.dto;

import com.classwork.drinks.domain.Order;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record OrderResponse(
        Integer orderId,
        String customerName,
        String branchName,
        BigDecimal totalAmount,
        OffsetDateTime orderDate,
        List<OrderLineResponse> items) {

    public static OrderResponse from(Order order) {
        return new OrderResponse(
                order.getOrderId(),
                order.getCustomer().getFullName(),
                order.getBranch().getBranchName(),
                order.getTotalAmount(),
                order.getOrderDate(),
                order.getItems().stream().map(OrderLineResponse::from).toList());
    }
}

package com.classwork.drinks.web.dto;

import com.classwork.drinks.domain.Order;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

/** Row for the admin customer-activity table (REQ-1, REQ-2). */
public record CustomerOrderResponse(
        Integer orderId,
        String customerName,
        String phoneNumber,
        String branchName,
        OffsetDateTime orderDate,
        BigDecimal amount) {

    public static CustomerOrderResponse from(Order order) {
        return new CustomerOrderResponse(
                order.getOrderId(),
                order.getCustomer().getFullName(),
                order.getCustomer().getPhoneNumber(),
                order.getBranch().getBranchName(),
                order.getOrderDate(),
                order.getTotalAmount());
    }
}

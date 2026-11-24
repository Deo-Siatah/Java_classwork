package com.classwork.drinks.service;

import com.classwork.drinks.repository.OrderRepository;
import com.classwork.drinks.web.dto.OrderResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reads an order back with its lines so the API can return the receipt it just created. */
@Service
@Transactional(readOnly = true)
public class OrderQueryService {

    private final OrderRepository orders;

    public OrderQueryService(OrderRepository orders) {
        this.orders = orders;
    }

    public OrderResponse findById(Integer orderId) {
        return orders.findWithItemsByOrderId(orderId)
                .map(OrderResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));
    }
}

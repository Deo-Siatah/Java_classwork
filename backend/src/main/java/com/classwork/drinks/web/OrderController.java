package com.classwork.drinks.web;

import com.classwork.drinks.service.OrderQueryService;
import com.classwork.drinks.service.OrderService;
import com.classwork.drinks.service.PlaceOrderCommand;
import com.classwork.drinks.service.PlacedOrder;
import com.classwork.drinks.web.dto.OrderResponse;
import com.classwork.drinks.web.dto.PlaceOrderRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orders;
    private final OrderQueryService orderQuery;

    public OrderController(OrderService orders, OrderQueryService orderQuery) {
        this.orders = orders;
        this.orderQuery = orderQuery;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse place(@Valid @RequestBody PlaceOrderRequest request) {
        PlaceOrderCommand command = new PlaceOrderCommand(
                request.customerId(),
                request.branchId(),
                request.items().stream()
                        .map(line -> new PlaceOrderCommand.Line(line.drinkId(), line.quantity()))
                        .toList());
        PlacedOrder placed = orders.placeOrder(command);
        return orderQuery.findById(placed.orderId());
    }
}

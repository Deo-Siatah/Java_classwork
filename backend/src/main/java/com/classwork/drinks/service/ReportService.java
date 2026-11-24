package com.classwork.drinks.service;

import com.classwork.drinks.repository.OrderRepository;
import com.classwork.drinks.web.dto.CustomerOrderResponse;
import com.classwork.drinks.web.dto.SalesReportResponse;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Admin reporting (REQ-3, REQ-4). */
@Service
@Transactional(readOnly = true)
public class ReportService {

    private final OrderRepository orders;

    public ReportService(OrderRepository orders) {
        this.orders = orders;
    }

    public SalesReportResponse sales() {
        return new SalesReportResponse(orders.salesByBranch(), orders.grandTotal());
    }

    public List<CustomerOrderResponse> customerOrders(Integer customerId) {
        var results = customerId == null
                ? orders.findAllByOrderByOrderDateDesc()
                : orders.findByCustomerCustomerIdOrderByOrderDateDesc(customerId);
        return results.stream().map(CustomerOrderResponse::from).toList();
    }
}

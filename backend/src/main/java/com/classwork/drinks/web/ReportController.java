package com.classwork.drinks.web;

import com.classwork.drinks.service.ReportService;
import com.classwork.drinks.web.dto.CustomerOrderResponse;
import com.classwork.drinks.web.dto.SalesReportResponse;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reports;

    public ReportController(ReportService reports) {
        this.reports = reports;
    }

    @GetMapping("/sales-by-branch")
    public SalesReportResponse salesByBranch() {
        return reports.sales();
    }

    @GetMapping("/grand-total")
    public SalesReportResponse grandTotal() {
        return reports.sales();
    }

    @GetMapping("/customer-orders")
    public List<CustomerOrderResponse> customerOrders(
            @RequestParam(required = false) Integer customerId) {
        return reports.customerOrders(customerId);
    }
}

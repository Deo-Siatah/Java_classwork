package com.classwork.drinks.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.classwork.drinks.domain.Branch;
import com.classwork.drinks.domain.Customer;
import com.classwork.drinks.domain.Drink;
import com.classwork.drinks.domain.Order;
import com.classwork.drinks.repository.BranchRepository;
import com.classwork.drinks.repository.CustomerRepository;
import com.classwork.drinks.repository.DrinkRepository;
import com.classwork.drinks.repository.OrderRepository;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class ReportApiTest extends ApiTestBase {

    @Autowired
    BranchRepository branchRepository;

    @Autowired
    CustomerRepository customerRepository;

    @Autowired
    DrinkRepository drinkRepository;

    @Autowired
    OrderRepository orderRepository;

    private Branch nakuru;
    private Branch mombasa;
    private Customer wanjiku;
    private Customer omar;

    @BeforeEach
    void fixtures() {
        nakuru = branchRepository.findByBranchName("NAKURU").orElseThrow();
        mombasa = branchRepository.findByBranchName("MOMBASA").orElseThrow();
        wanjiku = customerRepository.save(new Customer("Wanjiku Kamau", "0712345678"));
        omar = customerRepository.save(new Customer("Omar Said", "0722000111"));

        order(wanjiku, nakuru, "700.00", OffsetDateTime.now(ZoneOffset.UTC).minusDays(2));
        order(omar, mombasa, "300.00", OffsetDateTime.now(ZoneOffset.UTC).minusDays(1));
    }

    @Test
    void salesByBranchCoversEveryBranch() throws Exception {
        mockMvc.perform(get("/api/reports/sales-by-branch").cookie(adminSession()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.branchSales.length()").value(4))
                .andExpect(jsonPath("$.branchSales[0].branchName").value("NAIROBI"))
                .andExpect(jsonPath("$.branchSales[0].sales").value(0))
                .andExpect(jsonPath("$.branchSales[1].branchName").value("NAKURU"))
                .andExpect(jsonPath("$.branchSales[1].sales").value(700.00))
                .andExpect(jsonPath("$.branchSales[2].sales").value(300.00))
                .andExpect(jsonPath("$.grandTotal").value(1000.00));
    }

    @Test
    void grandTotalSumsAllOrders() throws Exception {
        mockMvc.perform(get("/api/reports/grand-total").cookie(adminSession()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grandTotal").value(1000.00));
    }

    @Test
    void customerOrdersListsNewestFirstAcrossCustomers() throws Exception {
        mockMvc.perform(get("/api/reports/customer-orders").cookie(adminSession()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].customerName").value("Omar Said"))
                .andExpect(jsonPath("$[0].branchName").value("MOMBASA"))
                .andExpect(jsonPath("$[0].amount").value(300.00))
                .andExpect(jsonPath("$[1].customerName").value("Wanjiku Kamau"));
    }

    @Test
    void customerOrdersCanBeFilteredByCustomer() throws Exception {
        mockMvc.perform(get("/api/reports/customer-orders")
                        .param("customerId", String.valueOf(wanjiku.getCustomerId()))
                        .cookie(adminSession()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].customerName").value("Wanjiku Kamau"));
    }

    @Test
    void reportsRequireAdmin() throws Exception {
        mockMvc.perform(get("/api/reports/sales-by-branch")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/reports/customer-orders")).andExpect(status().isUnauthorized());
    }

    private Order order(Customer customer, Branch branch, String total, OffsetDateTime when) {
        Order order = new Order(customer, branch);
        order.setTotalAmount(new BigDecimal(total));
        order.setOrderDate(when);
        return orderRepository.saveAndFlush(order);
    }
}

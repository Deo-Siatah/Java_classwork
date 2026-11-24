package com.classwork.drinks.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.classwork.drinks.domain.Branch;
import com.classwork.drinks.domain.Customer;
import com.classwork.drinks.domain.Drink;
import com.classwork.drinks.domain.Inventory;
import com.classwork.drinks.repository.BranchRepository;
import com.classwork.drinks.repository.CustomerRepository;
import com.classwork.drinks.repository.DrinkRepository;
import com.classwork.drinks.repository.InventoryRepository;
import com.classwork.drinks.repository.OrderRepository;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class OrderApiTest extends ApiTestBase {

    @Autowired
    BranchRepository branchRepository;

    @Autowired
    DrinkRepository drinkRepository;

    @Autowired
    CustomerRepository customerRepository;

    @Autowired
    InventoryRepository inventoryRepository;

    @Autowired
    OrderRepository orderRepository;

    private Branch nakuru;
    private Drink tusker;
    private Customer customer;

    @BeforeEach
    void fixtures() {
        nakuru = branchRepository.findByBranchName("NAKURU").orElseThrow();
        tusker = drinkRepository.findByBrandName("Tusker Lager 500ml").orElseThrow();
        customer = customerRepository.save(new Customer("Wanjiku Kamau", "0712345678"));
    }

    @Test
    void placesAnOrderAndReturnsItsLines() throws Exception {
        inventoryRepository.saveAndFlush(new Inventory(nakuru, tusker, 20, 10));
        BigDecimal expectedTotal = tusker.getUnitPrice().multiply(BigDecimal.valueOf(3));

        mockMvc.perform(post("/api/orders")
                        .contentType(APPLICATION_JSON)
                        .content(payload(3)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderId").isNumber())
                .andExpect(jsonPath("$.branchName").value("NAKURU"))
                .andExpect(jsonPath("$.customerName").value("Wanjiku Kamau"))
                .andExpect(jsonPath("$.totalAmount").value(expectedTotal.doubleValue()))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].brandName").value("Tusker Lager 500ml"))
                .andExpect(jsonPath("$.items[0].quantity").value(3))
                .andExpect(jsonPath("$.orderDate").exists());

        assertThat(orderRepository.count()).isEqualTo(1);
        assertThat(stock()).isEqualTo(17);
    }

    @Test
    void insufficientStockReturns409WithQuantities() throws Exception {
        inventoryRepository.saveAndFlush(new Inventory(nakuru, tusker, 2, 10));

        mockMvc.perform(post("/api/orders")
                        .contentType(APPLICATION_JSON)
                        .content(payload(5)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.details[0]").value("requested 5"))
                .andExpect(jsonPath("$.details[1]").value("available 2"));

        assertThat(orderRepository.count()).isZero();
        assertThat(stock()).isEqualTo(2);
    }

    @Test
    void unstockedDrinkReturns409() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .contentType(APPLICATION_JSON)
                        .content(payload(1)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.details[1]").value("available 0"));
    }

    @Test
    void unknownBranchReturns404() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"customerId":%d,"branchId":9999,"items":[{"drinkId":%d,"quantity":1}]}
                                """.formatted(customer.getCustomerId(), tusker.getDrinkId())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Branch")));
    }

    @Test
    void unknownCustomerReturns404() throws Exception {
        inventoryRepository.saveAndFlush(new Inventory(nakuru, tusker, 20, 10));

        mockMvc.perform(post("/api/orders")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"customerId":9999,"branchId":%d,"items":[{"drinkId":%d,"quantity":1}]}
                                """.formatted(nakuru.getBranchId(), tusker.getDrinkId())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Customer")));
    }

    @Test
    void emptyItemsReturns400() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"customerId":%d,"branchId":%d,"items":[]}
                                """.formatted(customer.getCustomerId(), nakuru.getBranchId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details").isArray());
    }

    @Test
    void zeroQuantityReturns400() throws Exception {
        inventoryRepository.saveAndFlush(new Inventory(nakuru, tusker, 20, 10));

        mockMvc.perform(post("/api/orders")
                        .contentType(APPLICATION_JSON)
                        .content(payload(0)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void malformedJsonReturns400() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .contentType(APPLICATION_JSON)
                        .content("{\"customerId\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    private String payload(int quantity) {
        return """
                {"customerId":%d,"branchId":%d,"items":[{"drinkId":%d,"quantity":%d}]}
                """.formatted(customer.getCustomerId(), nakuru.getBranchId(), tusker.getDrinkId(), quantity);
    }

    private int stock() {
        return inventoryRepository.findByBranchIdAndDrinkId(nakuru.getBranchId(), tusker.getDrinkId())
                .map(Inventory::getQuantity)
                .orElse(0);
    }
}

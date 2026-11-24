package com.classwork.drinks.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.classwork.drinks.domain.Branch;
import com.classwork.drinks.domain.Drink;
import com.classwork.drinks.domain.Inventory;
import com.classwork.drinks.repository.BranchRepository;
import com.classwork.drinks.repository.DrinkRepository;
import com.classwork.drinks.repository.InventoryRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class InventoryAdminApiTest extends ApiTestBase {

    @Autowired
    BranchRepository branchRepository;

    @Autowired
    DrinkRepository drinkRepository;

    @Autowired
    InventoryRepository inventoryRepository;

    private Branch nakuru;
    private Branch mombasa;
    private Drink tusker;

    @BeforeEach
    void fixtures() {
        nakuru = branchRepository.findByBranchName("NAKURU").orElseThrow();
        mombasa = branchRepository.findByBranchName("MOMBASA").orElseThrow();
        tusker = drinkRepository.findByBrandName("Tusker Lager 500ml").orElseThrow();
    }

    @Test
    void allStockRequiresAdmin() throws Exception {
        mockMvc.perform(get("/api/inventory")).andExpect(status().isUnauthorized());
    }

    @Test
    void allStockListsRowsAcrossBranches() throws Exception {
        inventoryRepository.saveAndFlush(new Inventory(nakuru, tusker, 4, 10));
        inventoryRepository.saveAndFlush(new Inventory(mombasa, tusker, 40, 10));

        mockMvc.perform(get("/api/inventory").cookie(adminSession()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].branchName").value("NAKURU"))
                .andExpect(jsonPath("$[0].belowThreshold").value(true))
                .andExpect(jsonPath("$[1].branchName").value("MOMBASA"))
                .andExpect(jsonPath("$[1].quantity").value(40));
    }

    @Test
    void restockRequiresAdmin() throws Exception {
        mockMvc.perform(post("/api/inventory/restock")
                        .with(csrf())
                        .contentType(APPLICATION_JSON)
                        .content(body(10)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void restockAddsStockAndReportsTheNewBalance() throws Exception {
        inventoryRepository.saveAndFlush(new Inventory(nakuru, tusker, 5, 10));

        mockMvc.perform(post("/api/inventory/restock")
                        .cookie(adminSession())
                        .with(csrf())
                        .contentType(APPLICATION_JSON)
                        .content(body(25)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.branchName").value("NAKURU"))
                .andExpect(jsonPath("$.drinkName").value("Tusker Lager 500ml"))
                .andExpect(jsonPath("$.quantity").value(30))
                .andExpect(jsonPath("$.belowThreshold").value(false));

        assertThat(inventoryRepository.findByBranchIdAndDrinkId(
                nakuru.getBranchId(), tusker.getDrinkId()).orElseThrow().getQuantity()).isEqualTo(30);
    }

    @Test
    void restockOnMissingInventoryRowReturns404() throws Exception {
        mockMvc.perform(post("/api/inventory/restock")
                        .cookie(adminSession())
                        .with(csrf())
                        .contentType(APPLICATION_JSON)
                        .content(body(5)))
                .andExpect(status().isNotFound());
    }

    @Test
    void restockWithNonPositiveQuantityReturns400() throws Exception {
        inventoryRepository.saveAndFlush(new Inventory(nakuru, tusker, 5, 10));

        mockMvc.perform(post("/api/inventory/restock")
                        .cookie(adminSession())
                        .with(csrf())
                        .contentType(APPLICATION_JSON)
                        .content(body(0)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details").isArray());
    }

    private String body(int quantity) {
        return """
                {"branchId":%d,"drinkId":%d,"quantity":%d}
                """.formatted(nakuru.getBranchId(), tusker.getDrinkId(), quantity);
    }
}

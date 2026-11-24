package com.classwork.drinks.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.classwork.drinks.domain.Branch;
import com.classwork.drinks.domain.Drink;
import com.classwork.drinks.domain.Inventory;
import com.classwork.drinks.repository.BranchRepository;
import com.classwork.drinks.repository.DrinkRepository;
import com.classwork.drinks.repository.InventoryRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class CatalogApiTest extends ApiTestBase {

    @Autowired
    BranchRepository branchRepository;

    @Autowired
    DrinkRepository drinkRepository;

    @Autowired
    InventoryRepository inventoryRepository;

    @Test
    void listsAllFourBranches() throws Exception {
        mockMvc.perform(get("/api/branches"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[0].branchName").value("NAIROBI"))
                .andExpect(jsonPath("$[0].location").value("Headquarter Server"))
                .andExpect(jsonPath("$[3].branchName").value("KISUMU"));
    }

    @Test
    void listsTheDrinkCatalogueAlphabetically() throws Exception {
        mockMvc.perform(get("/api/drinks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(10))
                .andExpect(jsonPath("$[0].brandName").value("Coca-Cola 500ml"))
                .andExpect(jsonPath("$[0].category").value("Soda"))
                .andExpect(jsonPath("$[0].unitPrice").value(80.00));
    }

    @Test
    void showsBranchInventoryWithStockFlags() throws Exception {
        Branch nakuru = branchRepository.findByBranchName("NAKURU").orElseThrow();
        Drink tusker = drinkRepository.findByBrandName("Tusker Lager 500ml").orElseThrow();
        Drink cola = drinkRepository.findByBrandName("Coca-Cola 500ml").orElseThrow();
        inventoryRepository.saveAndFlush(new Inventory(nakuru, tusker, 4, 10));
        inventoryRepository.saveAndFlush(new Inventory(nakuru, cola, 30, 10));

        mockMvc.perform(get("/api/inventory/{branchId}", nakuru.getBranchId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].brandName").value("Coca-Cola 500ml"))
                .andExpect(jsonPath("$[0].quantity").value(30))
                .andExpect(jsonPath("$[0].unitPrice").value(80.00))
                .andExpect(jsonPath("$[0].belowThreshold").value(false))
                .andExpect(jsonPath("$[1].brandName").value("Tusker Lager 500ml"))
                .andExpect(jsonPath("$[1].quantity").value(4))
                .andExpect(jsonPath("$[1].threshold").value(10))
                .andExpect(jsonPath("$[1].belowThreshold").value(true));
    }

    @Test
    void unknownBranchInventoryReturns404() throws Exception {
        mockMvc.perform(get("/api/inventory/{branchId}", 9999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Branch")));
    }
}

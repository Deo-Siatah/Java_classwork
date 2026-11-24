package com.classwork.drinks.web;

import com.classwork.drinks.service.CatalogService;
import com.classwork.drinks.web.dto.BranchResponse;
import com.classwork.drinks.web.dto.DrinkResponse;
import com.classwork.drinks.web.dto.InventoryItemResponse;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class CatalogController {

    private final CatalogService catalog;

    public CatalogController(CatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/branches")
    public List<BranchResponse> branches() {
        return catalog.branches();
    }

    @GetMapping("/drinks")
    public List<DrinkResponse> drinks() {
        return catalog.drinks();
    }

    @GetMapping("/inventory/{branchId}")
    public List<InventoryItemResponse> branchInventory(@PathVariable int branchId) {
        return catalog.branchInventory(branchId);
    }
}

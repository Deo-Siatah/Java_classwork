package com.classwork.drinks.web;

import com.classwork.drinks.service.InventoryService;
import com.classwork.drinks.web.dto.BranchStockResponse;
import com.classwork.drinks.web.dto.RestockRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/inventory")
public class InventoryAdminController {

    private final InventoryService inventory;

    public InventoryAdminController(InventoryService inventory) {
        this.inventory = inventory;
    }

    @GetMapping
    public List<BranchStockResponse> allStock() {
        return inventory.allStock();
    }

    @PostMapping("/restock")
    public BranchStockResponse restock(@Valid @RequestBody RestockRequest request) {
        return inventory.restock(request);
    }
}

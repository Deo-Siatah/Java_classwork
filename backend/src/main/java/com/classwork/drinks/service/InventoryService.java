package com.classwork.drinks.service;

import com.classwork.drinks.domain.Inventory;
import com.classwork.drinks.repository.InventoryRepository;
import com.classwork.drinks.web.dto.BranchStockResponse;
import com.classwork.drinks.web.dto.RestockRequest;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Admin-facing stock operations: the all-branch view and restocking. */
@Service
@Transactional(readOnly = true)
public class InventoryService {

    private final InventoryRepository inventory;

    public InventoryService(InventoryRepository inventory) {
        this.inventory = inventory;
    }

    public List<BranchStockResponse> allStock() {
        return inventory.findAllWithDetails().stream()
                .map(BranchStockResponse::from)
                .toList();
    }

    @Transactional
    public BranchStockResponse restock(RestockRequest request) {
        int updated = inventory.addStock(
                request.branchId(), request.drinkId(), request.quantity());
        if (updated == 0) {
            throw new ResourceNotFoundException(
                    "Inventory for branch " + request.branchId() + " and drink " + request.drinkId(),
                    "restock");
        }
        Inventory refreshed = inventory.findByBranchIdAndDrinkId(
                        request.branchId(), request.drinkId())
                .orElseThrow();
        return BranchStockResponse.from(refreshed);
    }
}

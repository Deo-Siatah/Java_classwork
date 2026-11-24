package com.classwork.drinks.service;

import com.classwork.drinks.repository.BranchRepository;
import com.classwork.drinks.repository.DrinkRepository;
import com.classwork.drinks.repository.InventoryRepository;
import com.classwork.drinks.web.dto.BranchResponse;
import com.classwork.drinks.web.dto.DrinkResponse;
import com.classwork.drinks.web.dto.InventoryItemResponse;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Read-only catalogue: branches, drinks and a single branch's stock. Open to customers. */
@Service
@Transactional(readOnly = true)
public class CatalogService {

    private final BranchRepository branches;
    private final DrinkRepository drinks;
    private final InventoryRepository inventory;

    public CatalogService(
            BranchRepository branches, DrinkRepository drinks, InventoryRepository inventory) {
        this.branches = branches;
        this.drinks = drinks;
        this.inventory = inventory;
    }

    public List<BranchResponse> branches() {
        return branches.findAllByOrderByBranchIdAsc().stream()
                .map(BranchResponse::from)
                .toList();
    }

    public List<DrinkResponse> drinks() {
        return drinks.findAllByOrderByBrandNameAsc().stream()
                .map(DrinkResponse::from)
                .toList();
    }

    public List<InventoryItemResponse> branchInventory(int branchId) {
        if (!branches.existsById(branchId)) {
            throw new ResourceNotFoundException("Branch", branchId);
        }
        return inventory.findAllForBranch(branchId).stream()
                .map(InventoryItemResponse::from)
                .toList();
    }
}

package com.classwork.drinks.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.classwork.drinks.domain.Branch;
import com.classwork.drinks.domain.Drink;
import com.classwork.drinks.domain.Inventory;
import com.classwork.drinks.support.IntegrationTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class InventoryRepositoryTest extends IntegrationTestBase {

    @Autowired
    InventoryRepository inventoryRepository;

    @Autowired
    BranchRepository branchRepository;

    @Autowired
    DrinkRepository drinkRepository;

    private Branch nakuru;
    private Drink tusker;

    @BeforeEach
    void seedInventory() {
        nakuru = branchRepository.findByBranchName("NAKURU").orElseThrow();
        tusker = drinkRepository.findByBrandName("Tusker Lager 500ml").orElseThrow();
    }

    @Test
    void findsStockForBranchAndDrink() {
        inventoryRepository.saveAndFlush(new Inventory(nakuru, tusker, 40, 10));

        assertThat(inventoryRepository.findByBranchIdAndDrinkId(nakuru.getBranchId(), tusker.getDrinkId()))
                .get()
                .extracting(Inventory::getQuantity)
                .isEqualTo(40);
    }

    @Test
    void deductsStockWhenEnoughIsAvailable() {
        inventoryRepository.saveAndFlush(new Inventory(nakuru, tusker, 5, 10));

        int updated = inventoryRepository.deductStock(nakuru.getBranchId(), tusker.getDrinkId(), 3);

        assertThat(updated).isEqualTo(1);
        assertThat(quantityOf(nakuru, tusker)).isEqualTo(2);
    }

    @Test
    void refusesDeductionThatWouldGoNegative() {
        inventoryRepository.saveAndFlush(new Inventory(nakuru, tusker, 2, 10));

        int updated = inventoryRepository.deductStock(nakuru.getBranchId(), tusker.getDrinkId(), 5);

        assertThat(updated).isZero();
        assertThat(quantityOf(nakuru, tusker)).isEqualTo(2);
    }

    @Test
    void deductsExactlyToZeroWhenOrderingTheLastUnits() {
        inventoryRepository.saveAndFlush(new Inventory(nakuru, tusker, 4, 10));

        assertThat(inventoryRepository.deductStock(nakuru.getBranchId(), tusker.getDrinkId(), 4)).isEqualTo(1);
        assertThat(quantityOf(nakuru, tusker)).isZero();
    }

    @Test
    void restockAddsToTheExistingBalance() {
        inventoryRepository.saveAndFlush(new Inventory(nakuru, tusker, 5, 10));

        int updated = inventoryRepository.addStock(nakuru.getBranchId(), tusker.getDrinkId(), 7);

        assertThat(updated).isEqualTo(1);
        assertThat(quantityOf(nakuru, tusker)).isEqualTo(12);
    }

    @Test
    void reportsWhetherAStockRowIsBelowItsThreshold() {
        Inventory low = inventoryRepository.saveAndFlush(new Inventory(nakuru, tusker, 4, 10));
        assertThat(low.isBelowThreshold()).isTrue();

        low.setQuantity(10);
        assertThat(low.isBelowThreshold()).isFalse();
    }

    @Test
    void listsAllStockForOneBranchWithDrinkDetails() {
        Drink cola = drinkRepository.findByBrandName("Coca-Cola 500ml").orElseThrow();
        inventoryRepository.saveAndFlush(new Inventory(nakuru, tusker, 20, 10));
        inventoryRepository.saveAndFlush(new Inventory(nakuru, cola, 8, 10));

        var stock = inventoryRepository.findAllForBranch(nakuru.getBranchId());

        assertThat(stock).hasSize(2);
        assertThat(stock).extracting(row -> row.getDrink().getBrandName())
                .containsExactly("Coca-Cola 500ml", "Tusker Lager 500ml");
    }

    private int quantityOf(Branch branch, Drink drink) {
        return inventoryRepository.findByBranchIdAndDrinkId(branch.getBranchId(), drink.getDrinkId())
                .orElseThrow()
                .getQuantity();
    }
}

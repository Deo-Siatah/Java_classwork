package com.classwork.drinks.repository;

import com.classwork.drinks.domain.Inventory;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface InventoryRepository extends JpaRepository<Inventory, Integer> {

    @Query("""
            select i from Inventory i
            join fetch i.drink
            join fetch i.branch
            where i.branch.branchId = :branchId and i.drink.drinkId = :drinkId
            """)
    Optional<Inventory> findByBranchIdAndDrinkId(
            @Param("branchId") int branchId, @Param("drinkId") int drinkId);

    @Query("""
            select i from Inventory i
            join fetch i.drink
            join fetch i.branch
            where i.branch.branchId = :branchId
            order by i.drink.brandName
            """)
    List<Inventory> findAllForBranch(@Param("branchId") int branchId);

    @Query("""
            select i from Inventory i
            join fetch i.drink
            join fetch i.branch
            order by i.branch.branchId, i.drink.brandName
            """)
    List<Inventory> findAllWithDetails();

    /**
     * Atomic conditional deduction: the row only changes when the balance covers the order. Returns 0
     * when the branch is out of stock, which the service maps to 409.
     */
    @Modifying
    @Transactional
    @Query("""
            update Inventory i
            set i.quantity = i.quantity - :quantity
            where i.branch.branchId = :branchId
              and i.drink.drinkId = :drinkId
              and i.quantity >= :quantity
            """)
    int deductStock(
            @Param("branchId") int branchId,
            @Param("drinkId") int drinkId,
            @Param("quantity") int quantity);

    @Modifying
    @Transactional
    @Query("""
            update Inventory i
            set i.quantity = i.quantity + :quantity
            where i.branch.branchId = :branchId
              and i.drink.drinkId = :drinkId
            """)
    int addStock(
            @Param("branchId") int branchId,
            @Param("drinkId") int drinkId,
            @Param("quantity") int quantity);
}

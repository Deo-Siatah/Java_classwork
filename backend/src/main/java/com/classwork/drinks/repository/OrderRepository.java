package com.classwork.drinks.repository;

import com.classwork.drinks.domain.Order;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface OrderRepository extends JpaRepository<Order, Integer> {

    @Query("select coalesce(sum(o.totalAmount), 0) from Order o")
    BigDecimal grandTotal();

    @Query("""
            select new com.classwork.drinks.repository.BranchSales(b.branchName, coalesce(sum(o.totalAmount), 0))
            from Branch b
            left join Order o on o.branch = b
            group by b.branchId, b.branchName
            order by b.branchId
            """)
    List<BranchSales> salesByBranch();

    @EntityGraph(attributePaths = {"customer", "branch"})
    List<Order> findByCustomerCustomerIdOrderByOrderDateDesc(int customerId);

    @EntityGraph(attributePaths = {"customer", "branch"})
    List<Order> findAllByOrderByOrderDateDesc();

    @EntityGraph(attributePaths = {"customer", "branch", "items", "items.drink"})
    Optional<Order> findWithItemsByOrderId(Integer orderId);

    @EntityGraph(attributePaths = {"customer", "branch"})
    List<Order> findByBranchBranchIdOrderByOrderDateDesc(int branchId);

    long countByBranchBranchId(int branchId);
}

package com.classwork.drinks.realtime;

import com.classwork.drinks.repository.BranchSales;
import java.math.BigDecimal;
import java.util.List;

/** Published after an order commits; carries everything the realtime listeners need. */
public record OrderPlacedEvent(
        Integer orderId,
        String branchName,
        String customerName,
        BigDecimal orderTotal,
        BigDecimal grandTotal,
        List<BranchSales> branchSales,
        List<LowStockAlert> alerts) {
}

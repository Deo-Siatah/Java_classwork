package com.classwork.drinks.realtime;

import com.classwork.drinks.repository.BranchSales;
import java.math.BigDecimal;
import java.util.List;

/** Payload for {@code /topic/reports}: the running grand total plus the per-branch breakdown. */
public record SalesUpdate(BigDecimal grandTotal, List<BranchSales> branchSales) {
}

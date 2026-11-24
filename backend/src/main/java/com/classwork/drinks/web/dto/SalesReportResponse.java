package com.classwork.drinks.web.dto;

import com.classwork.drinks.repository.BranchSales;
import java.math.BigDecimal;
import java.util.List;

public record SalesReportResponse(List<BranchSales> branchSales, BigDecimal grandTotal) {
}

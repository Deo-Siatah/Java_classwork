package com.classwork.drinks.repository;

/** Projection for branch-level sales aggregation (REQ-3). */
public record BranchSales(String branchName, java.math.BigDecimal sales) {
}

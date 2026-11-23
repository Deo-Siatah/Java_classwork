package com.classwork.drinks.service;

public class InsufficientStockException extends RuntimeException {

    private final String branchName;
    private final String drinkName;
    private final int requested;
    private final int available;

    public InsufficientStockException(String branchName, String drinkName, int requested, int available) {
        super("Insufficient stock for " + drinkName + " at " + branchName
                + ": requested " + requested + ", available " + available);
        this.branchName = branchName;
        this.drinkName = drinkName;
        this.requested = requested;
        this.available = available;
    }

    public String getBranchName() {
        return branchName;
    }

    public String getDrinkName() {
        return drinkName;
    }

    public int getRequested() {
        return requested;
    }

    public int getAvailable() {
        return available;
    }
}

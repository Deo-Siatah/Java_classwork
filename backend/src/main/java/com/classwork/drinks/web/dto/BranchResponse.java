package com.classwork.drinks.web.dto;

import com.classwork.drinks.domain.Branch;

public record BranchResponse(Integer branchId, String branchName, String location) {

    public static BranchResponse from(Branch branch) {
        return new BranchResponse(branch.getBranchId(), branch.getBranchName(), branch.getLocation());
    }
}

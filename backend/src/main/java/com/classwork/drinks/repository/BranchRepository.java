package com.classwork.drinks.repository;

import com.classwork.drinks.domain.Branch;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BranchRepository extends JpaRepository<Branch, Integer> {

    Optional<Branch> findByBranchName(String branchName);

    List<Branch> findAllByOrderByBranchIdAsc();
}

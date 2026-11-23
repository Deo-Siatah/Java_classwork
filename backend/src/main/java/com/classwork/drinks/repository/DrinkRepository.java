package com.classwork.drinks.repository;

import com.classwork.drinks.domain.Drink;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DrinkRepository extends JpaRepository<Drink, Integer> {

    Optional<Drink> findByBrandName(String brandName);

    List<Drink> findAllByOrderByBrandNameAsc();
}

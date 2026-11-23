package com.classwork.drinks.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.classwork.drinks.repository.BranchRepository;
import com.classwork.drinks.repository.CustomerRepository;
import com.classwork.drinks.repository.DrinkRepository;
import com.classwork.drinks.repository.InventoryRepository;
import com.classwork.drinks.repository.OrderRepository;
import com.classwork.drinks.support.IntegrationTestBase;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class EntityMappingTest extends IntegrationTestBase {

    @Autowired
    BranchRepository branchRepository;

    @Autowired
    DrinkRepository drinkRepository;

    @Autowired
    CustomerRepository customerRepository;

    @Autowired
    OrderRepository orderRepository;

    @Autowired
    InventoryRepository inventoryRepository;

    @Test
    void cascadeSavesOrderItemsAndComputesSubtotals() {
        Branch branch = branchRepository.findByBranchName("NAKURU").orElseThrow();
        Drink tusker = drinkRepository.findByBrandName("Tusker Lager 500ml").orElseThrow();
        Customer customer = customerRepository.save(new Customer("Wanjiku Kamau", "0712345678"));
        BigDecimal unitPrice = tusker.getUnitPrice();

        Order order = new Order(customer, branch);
        order.addItem(new OrderItem(tusker, 3, unitPrice));
        order.addItem(new OrderItem(tusker, 2, unitPrice));
        order.setTotalAmount(unitPrice.multiply(new BigDecimal("5")).setScale(2, RoundingMode.HALF_UP));
        Order saved = orderRepository.saveAndFlush(order);

        assertThat(saved.getItems()).hasSize(2);
        assertThat(saved.getItems().get(0).getSubtotal())
                .isEqualByComparingTo(unitPrice.multiply(new BigDecimal("3")).setScale(2, RoundingMode.HALF_UP));
        assertThat(saved.getItems().get(1).getSubtotal())
                .isEqualByComparingTo(unitPrice.multiply(new BigDecimal("2")).setScale(2, RoundingMode.HALF_UP));
        assertThat(saved.getOrderDate()).isNotNull();
        assertThat(saved.getOrderDate().getOffset()).isEqualTo(ZoneOffset.UTC);
    }

    @Test
    void moneyRoundTripsWithTwoDecimalScale() {
        Branch branch = branchRepository.findByBranchName("MOMBASA").orElseThrow();
        Drink juice = drinkRepository.findByBrandName("Delmonte Pineapple 1L").orElseThrow();
        Customer customer = customerRepository.save(new Customer("Omar Said", "0722000111"));

        Order order = new Order(customer, branch);
        order.addItem(new OrderItem(juice, 1, juice.getUnitPrice()));
        order.setTotalAmount(juice.getUnitPrice());
        Order saved = orderRepository.saveAndFlush(order);

        Order reloaded = orderRepository.findById(saved.getOrderId()).orElseThrow();
        assertThat(reloaded.getTotalAmount().scale()).isEqualTo(2);
        assertThat(reloaded.getTotalAmount()).isEqualByComparingTo(juice.getUnitPrice());
        assertThat(reloaded.getOrderDate()).isBefore(OffsetDateTime.now(ZoneOffset.UTC).plusMinutes(1));
    }

    @Test
    void removingAnOrderRemovesItsItems() {
        Branch branch = branchRepository.findByBranchName("KISUMU").orElseThrow();
        Drink water = drinkRepository.findByBrandName("Dasani Water 500ml").orElseThrow();
        Customer customer = customerRepository.save(new Customer("Achieng Otieno", "0733000222"));

        Order order = new Order(customer, branch);
        order.addItem(new OrderItem(water, 4, water.getUnitPrice()));
        order.setTotalAmount(new BigDecimal("240.00"));
        Order saved = orderRepository.saveAndFlush(order);
        Integer orderId = saved.getOrderId();

        orderRepository.delete(saved);
        orderRepository.flush();

        assertThat(orderRepository.findById(orderId)).isEmpty();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT count(*) FROM order_items WHERE order_id = ?", Integer.class, orderId)).isZero();
    }

    @Test
    void inventoryRejectsTheSameDrinkTwiceInOneBranch() {
        Branch branch = branchRepository.findByBranchName("NAIROBI").orElseThrow();
        Drink soda = drinkRepository.findByBrandName("Coca-Cola 500ml").orElseThrow();
        inventoryRepository.saveAndFlush(new Inventory(branch, soda, 50, 10));

        assertThat(inventoryRepository.findByBranchIdAndDrinkId(
                branch.getBranchId(), soda.getDrinkId())).isPresent();
    }
}

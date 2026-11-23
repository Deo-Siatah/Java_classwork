package com.classwork.drinks.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.classwork.drinks.domain.Branch;
import com.classwork.drinks.domain.Customer;
import com.classwork.drinks.domain.Order;
import com.classwork.drinks.support.IntegrationTestBase;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class OrderRepositoryTest extends IntegrationTestBase {

    @Autowired
    OrderRepository orderRepository;

    @Autowired
    BranchRepository branchRepository;

    @Autowired
    CustomerRepository customerRepository;

    private Customer customer;
    private Branch nairobi;
    private Branch nakuru;
    private Branch mombasa;
    private Branch kisumu;

    @BeforeEach
    void lookUpReferenceData() {
        nairobi = branchRepository.findByBranchName("NAIROBI").orElseThrow();
        nakuru = branchRepository.findByBranchName("NAKURU").orElseThrow();
        mombasa = branchRepository.findByBranchName("MOMBASA").orElseThrow();
        kisumu = branchRepository.findByBranchName("KISUMU").orElseThrow();
        customer = customerRepository.save(new Customer("Wanjiku Kamau", "0712345678"));
    }

    @Test
    void salesByBranchReturnsEveryBranchInInstitutionalOrder() {
        order(nakuru, "700.00", OffsetDateTime.now(ZoneOffset.UTC));
        order(mombasa, "300.00", OffsetDateTime.now(ZoneOffset.UTC));
        order(nakuru, "200.00", OffsetDateTime.now(ZoneOffset.UTC));

        List<BranchSales> sales = orderRepository.salesByBranch();

        assertThat(sales).extracting(BranchSales::branchName)
                .containsExactly("NAIROBI", "NAKURU", "MOMBASA", "KISUMU");
        assertThat(salesFor(sales, "NAIROBI")).isEqualByComparingTo("0");
        assertThat(salesFor(sales, "NAKURU")).isEqualByComparingTo("900.00");
        assertThat(salesFor(sales, "MOMBASA")).isEqualByComparingTo("300.00");
        assertThat(salesFor(sales, "KISUMU")).isEqualByComparingTo("0");
    }

    @Test
    void grandTotalSumsEveryOrder() {
        order(nakuru, "700.00", OffsetDateTime.now(ZoneOffset.UTC));
        order(kisumu, "450.50", OffsetDateTime.now(ZoneOffset.UTC));

        assertThat(orderRepository.grandTotal()).isEqualByComparingTo("1150.50");
    }

    @Test
    void grandTotalIsZeroWhenThereAreNoOrders() {
        assertThat(orderRepository.grandTotal()).isEqualByComparingTo("0");
    }

    @Test
    void customerHistoryReturnsOnlyThatCustomersOrdersNewestFirst() {
        OffsetDateTime older = OffsetDateTime.now(ZoneOffset.UTC).minusDays(2);
        OffsetDateTime newer = OffsetDateTime.now(ZoneOffset.UTC).minusHours(1);
        Order first = order(nakuru, "500.00", older);
        Order second = order(mombasa, "750.00", newer);

        Customer other = customerRepository.save(new Customer("Other Buyer", "0799999999"));
        Order foreign = new Order(other, kisumu);
        foreign.setTotalAmount(new BigDecimal("99.00"));
        orderRepository.saveAndFlush(foreign);

        List<Order> history = orderRepository.findByCustomerCustomerIdOrderByOrderDateDesc(
                customer.getCustomerId());

        assertThat(history).extracting(Order::getOrderId)
                .containsExactly(second.getOrderId(), first.getOrderId());
        assertThat(history).extracting(o -> o.getBranch().getBranchName())
                .containsExactly("MOMBASA", "NAKURU");
    }

    @Test
    void countsOrdersPerBranch() {
        order(nakuru, "100.00", OffsetDateTime.now(ZoneOffset.UTC));
        order(nakuru, "100.00", OffsetDateTime.now(ZoneOffset.UTC));
        order(nairobi, "100.00", OffsetDateTime.now(ZoneOffset.UTC));

        assertThat(orderRepository.countByBranchBranchId(nakuru.getBranchId())).isEqualTo(2);
        assertThat(orderRepository.count()).isEqualTo(3);
    }

    private Order order(Branch branch, String total, OffsetDateTime when) {
        Order order = new Order(customer, branch);
        order.setTotalAmount(new BigDecimal(total));
        order.setOrderDate(when);
        return orderRepository.saveAndFlush(order);
    }

    private BigDecimal salesFor(List<BranchSales> sales, String branchName) {
        return sales.stream()
                .filter(row -> row.branchName().equals(branchName))
                .findFirst()
                .orElseThrow()
                .sales();
    }
}

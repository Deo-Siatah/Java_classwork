package com.classwork.drinks.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.classwork.drinks.domain.Branch;
import com.classwork.drinks.domain.Customer;
import com.classwork.drinks.domain.Drink;
import com.classwork.drinks.domain.Inventory;
import com.classwork.drinks.realtime.LowStockAlert;
import com.classwork.drinks.realtime.OrderPlacedEvent;
import com.classwork.drinks.repository.BranchRepository;
import com.classwork.drinks.repository.CustomerRepository;
import com.classwork.drinks.repository.DrinkRepository;
import com.classwork.drinks.repository.InventoryRepository;
import com.classwork.drinks.repository.OrderRepository;
import com.classwork.drinks.support.IntegrationTestBase;
import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;

@RecordApplicationEvents
class OrderServiceTest extends IntegrationTestBase {

    @Autowired
    OrderService orderService;

    @Autowired
    BranchRepository branchRepository;

    @Autowired
    DrinkRepository drinkRepository;

    @Autowired
    CustomerRepository customerRepository;

    @Autowired
    InventoryRepository inventoryRepository;

    @Autowired
    OrderRepository orderRepository;

    private Branch nakuru;
    private Drink tusker;
    private Drink cola;
    private Customer customer;
    private BigDecimal cataloguePrice;

    @BeforeEach
    void setUp() {
        nakuru = branchRepository.findByBranchName("NAKURU").orElseThrow();
        tusker = drinkRepository.findByBrandName("Tusker Lager 500ml").orElseThrow();
        cola = drinkRepository.findByBrandName("Coca-Cola 500ml").orElseThrow();
        customer = customerRepository.save(new Customer("Wanjiku Kamau", "0712345678"));
        cataloguePrice = tusker.getUnitPrice();
    }

    @AfterEach
    void restoreCataloguePrice() {
        // drinks are reference data and survive truncation, so a test that repriced a drink must undo it
        tusker.setUnitPrice(cataloguePrice);
        drinkRepository.saveAndFlush(tusker);
    }

    @Test
    void placesOrderAndComputesTotalsFromDatabasePrices() {
        stock(tusker, 20);
        stock(cola, 20);
        BigDecimal expectedTotal = tusker.getUnitPrice().multiply(BigDecimal.valueOf(3))
                .add(cola.getUnitPrice().multiply(BigDecimal.valueOf(2)));

        PlacedOrder placed = orderService.placeOrder(
                command(line(tusker, 3), line(cola, 2)));

        assertThat(placed.orderId()).isNotNull();
        assertThat(placed.totalAmount()).isEqualByComparingTo(expectedTotal);
        assertThat(placed.orderDate()).isNotNull();
        assertThat(orderRepository.count()).isEqualTo(1);
        assertThat(count("order_items")).isEqualTo(2);
        assertThat(quantityOf(tusker)).isEqualTo(17);
        assertThat(quantityOf(cola)).isEqualTo(18);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT subtotal FROM order_items WHERE drink_id = ?", BigDecimal.class, tusker.getDrinkId()))
                .isEqualByComparingTo(tusker.getUnitPrice().multiply(BigDecimal.valueOf(3)));
    }

    @Test
    void usesTheCurrentCataloguePriceNotAClientValue() {
        tusker.setUnitPrice(new BigDecimal("300.00"));
        drinkRepository.saveAndFlush(tusker);
        stock(tusker, 10);

        PlacedOrder placed = orderService.placeOrder(command(line(tusker, 2)));

        assertThat(placed.totalAmount()).isEqualByComparingTo("600.00");
    }

    @Test
    void mergesDuplicateDrinkLinesBeforeDeductingStock() {
        stock(tusker, 10);

        orderService.placeOrder(command(line(tusker, 2), line(tusker, 3)));

        assertThat(count("order_items")).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT quantity FROM order_items WHERE drink_id = ?", Integer.class, tusker.getDrinkId()))
                .isEqualTo(5);
        assertThat(quantityOf(tusker)).isEqualTo(5);
    }

    @Test
    void rejectsOrderWhenStockIsInsufficient() {
        stock(tusker, 2);

        assertThatThrownBy(() -> orderService.placeOrder(command(line(tusker, 3))))
                .isInstanceOf(InsufficientStockException.class)
                .satisfies(ex -> {
                    InsufficientStockException stockFailure = (InsufficientStockException) ex;
                    assertThat(stockFailure.getRequested()).isEqualTo(3);
                    assertThat(stockFailure.getAvailable()).isEqualTo(2);
                });

        assertThat(orderRepository.count()).isZero();
        assertThat(quantityOf(tusker)).isEqualTo(2);
    }

    @Test
    void rejectsDrinksThatAreNotStockedAtTheBranch() {
        assertThatThrownBy(() -> orderService.placeOrder(command(line(tusker, 1))))
                .isInstanceOf(InsufficientStockException.class)
                .satisfies(ex -> assertThat(((InsufficientStockException) ex).getAvailable()).isZero());
        assertThat(orderRepository.count()).isZero();
    }

    @Test
    void rejectsUnknownBranch() {
        stock(tusker, 10);

        assertThatThrownBy(() -> orderService.placeOrder(new PlaceOrderCommand(
                customer.getCustomerId(), 9999, List.of(line(tusker, 1)))))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Branch");
    }

    @Test
    void rejectsUnknownCustomer() {
        stock(tusker, 10);

        assertThatThrownBy(() -> orderService.placeOrder(new PlaceOrderCommand(
                9999, nakuru.getBranchId(), List.of(line(tusker, 1)))))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Customer");
    }

    @Test
    void rejectsEmptyOrNonPositiveLines() {
        stock(tusker, 10);

        assertThatThrownBy(() -> orderService.placeOrder(
                new PlaceOrderCommand(customer.getCustomerId(), nakuru.getBranchId(), List.of())))
                .isInstanceOf(InvalidOrderException.class);

        assertThatThrownBy(() -> orderService.placeOrder(command(line(tusker, 0))))
                .isInstanceOf(InvalidOrderException.class);

        assertThatThrownBy(() -> orderService.placeOrder(command(line(tusker, -2))))
                .isInstanceOf(InvalidOrderException.class);
    }

    @Test
    void rollsBackEarlierDeductionsWhenALaterLineFails(ApplicationEvents events) {
        stock(tusker, 10);
        stock(cola, 0);

        assertThatThrownBy(() -> orderService.placeOrder(command(line(tusker, 1), line(cola, 1))))
                .isInstanceOf(InsufficientStockException.class);

        assertThat(quantityOf(tusker)).isEqualTo(10);
        assertThat(orderRepository.count()).isZero();
        assertThat(events.stream(OrderPlacedEvent.class)).isEmpty();
    }

    @Test
    void publishesEventWithUpdatedTotalsAndLowStockAlert(ApplicationEvents events) {
        stock(tusker, 12);
        BigDecimal expectedTotal = tusker.getUnitPrice().multiply(BigDecimal.valueOf(3));

        orderService.placeOrder(command(line(tusker, 3)));

        OrderPlacedEvent event = events.stream(OrderPlacedEvent.class).findFirst().orElseThrow();
        assertThat(event.branchName()).isEqualTo("NAKURU");
        assertThat(event.orderTotal()).isEqualByComparingTo(expectedTotal);
        assertThat(event.grandTotal()).isEqualByComparingTo(expectedTotal);
        assertThat(event.branchSales()).hasSize(4);

        assertThat(event.alerts()).singleElement().satisfies(alert -> {
            assertThat(alert.branchName()).isEqualTo("NAKURU");
            assertThat(alert.drinkName()).isEqualTo("Tusker Lager 500ml");
            assertThat(alert.remainingQuantity()).isEqualTo(9);
            assertThat(alert.threshold()).isEqualTo(10);
            assertThat(alert.alertTimestamp()).isNotNull();
            assertThat(alert.message()).contains("CRITICAL");
        });
    }

    @Test
    void doesNotAlertWhenStockStaysAtOrAboveThreshold(ApplicationEvents events) {
        stock(tusker, 50);

        orderService.placeOrder(command(line(tusker, 5)));

        OrderPlacedEvent event = events.stream(OrderPlacedEvent.class).findFirst().orElseThrow();
        assertThat(event.alerts()).isEmpty();
    }

    @Test
    void twoConcurrentOrdersCannotOversellTheLastUnits() throws Exception {
        stock(tusker, 3);

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch startTogether = new CountDownLatch(1);
        try {
            var attempt = (java.util.concurrent.Callable<Boolean>) () -> {
                startTogether.await();
                try {
                    orderService.placeOrder(command(line(tusker, 3)));
                    return true;
                } catch (InsufficientStockException expected) {
                    return false;
                }
            };

            Future<Boolean> first = pool.submit(attempt);
            Future<Boolean> second = pool.submit(attempt);
            startTogether.countDown();

            List<Boolean> outcomes = List.of(
                    first.get(60, TimeUnit.SECONDS),
                    second.get(60, TimeUnit.SECONDS));

            assertThat(outcomes).containsExactlyInAnyOrder(true, false);
        } finally {
            pool.shutdownNow();
        }

        assertThat(quantityOf(tusker)).isZero();
        assertThat(orderRepository.count()).isEqualTo(1);
    }

    private PlaceOrderCommand command(PlaceOrderCommand.Line... lines) {
        return new PlaceOrderCommand(customer.getCustomerId(), nakuru.getBranchId(), List.of(lines));
    }

    private PlaceOrderCommand.Line line(Drink drink, int quantity) {
        return new PlaceOrderCommand.Line(drink.getDrinkId(), quantity);
    }

    private void stock(Drink drink, int quantity) {
        inventoryRepository.saveAndFlush(new Inventory(nakuru, drink, quantity, 10));
    }

    private int quantityOf(Drink drink) {
        return inventoryRepository.findByBranchIdAndDrinkId(nakuru.getBranchId(), drink.getDrinkId())
                .orElseThrow()
                .getQuantity();
    }

    private int count(String table) {
        return jdbcTemplate.queryForObject("SELECT count(*) FROM " + table, Integer.class);
    }
}

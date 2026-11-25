package com.classwork.drinks.realtime;

import static org.assertj.core.api.Assertions.assertThat;

import com.classwork.drinks.domain.Branch;
import com.classwork.drinks.domain.Customer;
import com.classwork.drinks.domain.Drink;
import com.classwork.drinks.domain.Inventory;
import com.classwork.drinks.repository.BranchRepository;
import com.classwork.drinks.repository.CustomerRepository;
import com.classwork.drinks.repository.DrinkRepository;
import com.classwork.drinks.repository.InventoryRepository;
import com.classwork.drinks.service.OrderService;
import com.classwork.drinks.service.PlaceOrderCommand;
import com.jayway.jsonpath.JsonPath;
import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.stomp.StompSession;

class StockRealtimeTopicTest extends RealtimeTestBase {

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

    private Branch nakuru;
    private Drink tusker;
    private Customer customer;

    @BeforeEach
    void fixtures() {
        nakuru = branchRepository.findByBranchName("NAKURU").orElseThrow();
        tusker = drinkRepository.findByBrandName("Tusker Lager 500ml").orElseThrow();
        customer = customerRepository.save(new Customer("Wanjiku Kamau", "0712345678"));
    }

    @Test
    void reportsTopicReceivesGrandTotalAfterAnOrder() throws Exception {
        inventoryRepository.saveAndFlush(new Inventory(nakuru, tusker, 20, 10));
        BigDecimal expectedTotal = tusker.getUnitPrice().multiply(BigDecimal.valueOf(2));

        StompSession session = connect(nativeClient(), "ws");
        BlockingQueue<String> reports = subscribe(session, "/topic/reports");

        orderService.placeOrder(command(2));

        String update = awaitMessage(reports, "$.grandTotal", expectedTotal.doubleValue());
        assertMoney(update, "$.grandTotal", expectedTotal.toPlainString());
        assertMoney(update, "$.branchSales[1].sales", expectedTotal.toPlainString());
        assertThat((String) JsonPath.read(update, "$.branchSales[1].branchName")).isEqualTo("NAKURU");
        session.disconnect();
    }

    @Test
    void alertsTopicReceivesLowStockPayloadOverSockJs() throws Exception {
        // threshold 10, ordering 4 leaves 6 → below the threshold and therefore alertable
        inventoryRepository.saveAndFlush(new Inventory(nakuru, tusker, 10, 10));

        StompSession session = connect(sockJsClient(), "http");
        BlockingQueue<String> alerts = subscribe(session, "/topic/alerts");

        orderService.placeOrder(command(4));

        String alert = awaitMessage(alerts, "$.remainingQuantity", 6);
        assertThat((String) JsonPath.read(alert, "$.branchName")).isEqualTo("NAKURU");
        assertThat((String) JsonPath.read(alert, "$.drinkName")).isEqualTo("Tusker Lager 500ml");
        assertThat((Integer) JsonPath.read(alert, "$.threshold")).isEqualTo(10);
        assertThat((String) JsonPath.read(alert, "$.alertTimestamp")).isNotBlank();
        assertThat((String) JsonPath.read(alert, "$.message"))
                .isEqualTo("CRITICAL: Stock level below minimum threshold!");
        session.disconnect();
    }

    @Test
    void reportsStillFlowWhenNoStockIsLow() throws Exception {
        inventoryRepository.saveAndFlush(new Inventory(nakuru, tusker, 20, 10));

        StompSession session = connect(nativeClient(), "ws");
        BlockingQueue<String> reports = subscribe(session, "/topic/reports");

        orderService.placeOrder(command(1));

        String update = awaitMessage(reports, "$.grandTotal", tusker.getUnitPrice().doubleValue());
        assertThat((Integer) JsonPath.read(update, "$.branchSales.length()")).isEqualTo(4);
        session.disconnect();
    }

    private PlaceOrderCommand command(int quantity) {
        return new PlaceOrderCommand(
                customer.getCustomerId(),
                nakuru.getBranchId(),
                List.of(new PlaceOrderCommand.Line(tusker.getDrinkId(), quantity)));
    }
}

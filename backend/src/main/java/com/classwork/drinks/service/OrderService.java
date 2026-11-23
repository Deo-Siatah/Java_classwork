package com.classwork.drinks.service;

import com.classwork.drinks.domain.Branch;
import com.classwork.drinks.domain.Customer;
import com.classwork.drinks.domain.Drink;
import com.classwork.drinks.domain.Inventory;
import com.classwork.drinks.domain.Order;
import com.classwork.drinks.domain.OrderItem;
import com.classwork.drinks.realtime.LowStockAlert;
import com.classwork.drinks.realtime.OrderPlacedEvent;
import com.classwork.drinks.repository.BranchRepository;
import com.classwork.drinks.repository.BranchSales;
import com.classwork.drinks.repository.CustomerRepository;
import com.classwork.drinks.repository.DrinkRepository;
import com.classwork.drinks.repository.InventoryRepository;
import com.classwork.drinks.repository.OrderRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private static final String ALERT_MESSAGE = "CRITICAL: Stock level below minimum threshold!";

    private final OrderRepository orderRepository;
    private final BranchRepository branchRepository;
    private final CustomerRepository customerRepository;
    private final DrinkRepository drinkRepository;
    private final InventoryRepository inventoryRepository;
    private final ApplicationEventPublisher events;

    public OrderService(
            OrderRepository orderRepository,
            BranchRepository branchRepository,
            CustomerRepository customerRepository,
            DrinkRepository drinkRepository,
            InventoryRepository inventoryRepository,
            ApplicationEventPublisher events) {
        this.orderRepository = orderRepository;
        this.branchRepository = branchRepository;
        this.customerRepository = customerRepository;
        this.drinkRepository = drinkRepository;
        this.inventoryRepository = inventoryRepository;
        this.events = events;
    }

    @Transactional
    public PlacedOrder placeOrder(PlaceOrderCommand command) {
        validate(command);

        Customer customer = customerRepository.findById(command.customerId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer", command.customerId()));
        Branch branch = branchRepository.findById(command.branchId())
                .orElseThrow(() -> new ResourceNotFoundException("Branch", command.branchId()));

        Order order = new Order(customer, branch);

        for (Map.Entry<Integer, Integer> line : mergeLines(command.items()).entrySet()) {
            Drink drink = drinkRepository.findById(line.getKey())
                    .orElseThrow(() -> new ResourceNotFoundException("Drink", line.getKey()));
            int quantity = line.getValue();

            int deducted = inventoryRepository.deductStock(
                    branch.getBranchId(), drink.getDrinkId(), quantity);
            if (deducted == 0) {
                throw new InsufficientStockException(
                        branch.getBranchName(),
                        drink.getBrandName(),
                        quantity,
                        currentQuantity(branch, drink));
            }

            order.addItem(new OrderItem(drink, quantity, drink.getUnitPrice()));
        }

        order.setTotalAmount(totalOf(order.getItems()));
        Order saved = orderRepository.saveAndFlush(order);

        List<LowStockAlert> alerts = collectLowStockAlerts(branch, saved);
        List<BranchSales> branchSales = orderRepository.salesByBranch();
        BigDecimal grandTotal = orderRepository.grandTotal();

        events.publishEvent(new OrderPlacedEvent(
                saved.getOrderId(),
                branch.getBranchName(),
                customer.getFullName(),
                saved.getTotalAmount(),
                grandTotal,
                branchSales,
                alerts));

        return new PlacedOrder(
                saved.getOrderId(),
                customer.getCustomerId(),
                branch.getBranchId(),
                saved.getTotalAmount(),
                saved.getOrderDate());
    }

    private void validate(PlaceOrderCommand command) {
        if (command == null) {
            throw new InvalidOrderException("Order payload is required");
        }
        if (command.customerId() == null) {
            throw new InvalidOrderException("customerId is required");
        }
        if (command.branchId() == null) {
            throw new InvalidOrderException("branchId is required");
        }
        if (command.items() == null || command.items().isEmpty()) {
            throw new InvalidOrderException("An order needs at least one line item");
        }
        for (PlaceOrderCommand.Line line : command.items()) {
            if (line == null || line.drinkId() == null) {
                throw new InvalidOrderException("Every line needs a drinkId");
            }
            if (line.drinkId() <= 0) {
                throw new InvalidOrderException("drinkId must be a positive id");
            }
            if (line.quantity() == null || line.quantity() <= 0) {
                throw new InvalidOrderException("quantity must be greater than zero");
            }
        }
    }

    /** Two lines for the same drink would each pass the stock check, so merge them first. */
    private Map<Integer, Integer> mergeLines(List<PlaceOrderCommand.Line> lines) {
        Map<Integer, Integer> merged = new LinkedHashMap<>();
        for (PlaceOrderCommand.Line line : lines) {
            merged.merge(line.drinkId(), line.quantity(), Integer::sum);
        }
        return merged;
    }

    private BigDecimal totalOf(List<OrderItem> items) {
        return items.stream()
                .map(OrderItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private List<LowStockAlert> collectLowStockAlerts(Branch branch, Order order) {
        return order.getItems().stream()
                .map(item -> inventoryRepository.findByBranchIdAndDrinkId(
                        branch.getBranchId(), item.getDrink().getDrinkId()).orElseThrow())
                .filter(Inventory::isBelowThreshold)
                .map(inventory -> new LowStockAlert(
                        branch.getBranchName(),
                        inventory.getDrink().getBrandName(),
                        inventory.getQuantity(),
                        inventory.getMinThreshold(),
                        OffsetDateTime.now(ZoneOffset.UTC),
                        ALERT_MESSAGE))
                .toList();
    }

    private int currentQuantity(Branch branch, Drink drink) {
        return inventoryRepository.findByBranchIdAndDrinkId(branch.getBranchId(), drink.getDrinkId())
                .map(Inventory::getQuantity)
                .orElse(0);
    }
}

package com.classwork.drinks.realtime;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Bridges committed orders to the STOMP broker. Listening after commit means a rolled-back order never
 * reaches a dashboard that is showing the old totals.
 */
@Component
public class RealtimePublisher {

    static final String REPORTS_TOPIC = "/topic/reports";
    static final String ALERTS_TOPIC = "/topic/alerts";

    private final SimpMessagingTemplate messaging;

    public RealtimePublisher(SimpMessagingTemplate messaging) {
        this.messaging = messaging;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderPlaced(OrderPlacedEvent event) {
        messaging.convertAndSend(REPORTS_TOPIC,
                new SalesUpdate(event.grandTotal(), event.branchSales()));
        event.alerts().forEach(alert -> messaging.convertAndSend(ALERTS_TOPIC, alert));
    }
}

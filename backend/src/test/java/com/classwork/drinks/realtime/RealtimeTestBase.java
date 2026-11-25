package com.classwork.drinks.realtime;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;
import org.springframework.web.socket.sockjs.client.SockJsClient;
import org.springframework.web.socket.sockjs.client.Transport;
import org.springframework.web.socket.sockjs.client.WebSocketTransport;

/**
 * Base for realtime tests: boots the app on a random port so a genuine STOMP client can connect, and
 * truncates the transactional tables between tests exactly like {@code IntegrationTestBase}.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
abstract class RealtimeTestBase {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    @LocalServerPort
    protected int port;

    @DynamicPropertySource
    static void testDatabaseProperties(DynamicPropertyRegistry registry) {
        com.classwork.drinks.support.TestDatabase.migrate();
        registry.add("spring.datasource.url",
                com.classwork.drinks.support.TestEnvironment::testDatabaseUrl);
    }

    @org.springframework.beans.factory.annotation.Autowired
    protected JdbcTemplate jdbcTemplate;

    private org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler scheduler;

    @org.junit.jupiter.api.BeforeEach
    void resetDatabase() {
        jdbcTemplate.execute(
                "TRUNCATE TABLE order_items, orders, inventory, customers RESTART IDENTITY CASCADE");
        scheduler = new org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler();
        scheduler.setPoolSize(1);
        scheduler.initialize();
    }

    @org.junit.jupiter.api.AfterEach
    void stopScheduler() {
        if (scheduler != null) {
            scheduler.shutdown();
        }
    }

    /** Plain WebSocket transport (the native endpoint, also reachable by SockJS clients). */
    protected WebSocketStompClient nativeClient() {
        WebSocketStompClient client = new WebSocketStompClient(new StandardWebSocketClient());
        client.setTaskScheduler(scheduler);
        return client;
    }

    /** SockJS fallback over the WebSocket transport. */
    protected WebSocketStompClient sockJsClient() {
        List<Transport> transports = List.of(new WebSocketTransport(new StandardWebSocketClient()));
        WebSocketStompClient client = new WebSocketStompClient(new SockJsClient(transports));
        client.setTaskScheduler(scheduler);
        return client;
    }

    protected StompSession connect(WebSocketStompClient client, String scheme) throws Exception {
        return client
                .connectAsync(scheme + "://localhost:" + port + "/ws-stock-alerts",
                        new StompSessionHandlerAdapter() {
                        })
                .get(TIMEOUT.toSeconds(), TimeUnit.SECONDS);
    }

    protected BlockingQueue<String> subscribe(StompSession session, String topic) throws Exception {
        BlockingQueue<String> received = new LinkedBlockingQueue<>();
        session.subscribe(topic, new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return byte[].class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                received.add(new String((byte[]) payload, StandardCharsets.UTF_8));
            }
        });
        // Frames from one session are processed in order, so a probe SEND queued after the SUBSCRIBE can
        // only come back once the broker holds the subscription. Dropping the echo proves it is live.
        session.send(topic, "{\"probe\":true}".getBytes(StandardCharsets.UTF_8));
        awaitMessage(received, "$.probe", Boolean.TRUE);
        return received;
    }

    protected String awaitMessage(BlockingQueue<String> received, String jsonPath, Object expected)
            throws Exception {
        long deadline = System.nanoTime() + TIMEOUT.toNanos();
        while (System.nanoTime() < deadline) {
            String message = received.poll(1, TimeUnit.SECONDS);
            if (message == null) {
                continue;
            }
            Object actual = JsonPath.read(message, jsonPath);
            if (expected.equals(actual)) {
                return message;
            }
        }
        throw new AssertionError("No message with " + jsonPath + " = " + expected + " arrived on time");
    }

    protected static void assertMoney(String json, String jsonPath, String expected) {
        // Bind to Object first: String.valueOf(char[]) would otherwise win overload resolution and the
        // inferred JsonPath type would be char[].
        Object value = JsonPath.read(json, jsonPath);
        assertThat(new java.math.BigDecimal(String.valueOf(value)))
                .isEqualByComparingTo(expected);
    }
}

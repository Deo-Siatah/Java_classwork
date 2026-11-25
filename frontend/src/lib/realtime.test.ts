import { describe, expect, it, vi } from "vitest";

describe("realtime client", () => {
  it("uses SockJS when no explicit WebSocket URL is configured", async () => {
    vi.stubEnv("VITE_WS_URL", "");
    vi.resetModules();
    const { createRealtimeClient, REPORT_TOPIC, ALERT_TOPIC } = await import("./realtime");

    const client = createRealtimeClient();

    expect(client.brokerURL).toBeUndefined();
    expect(typeof client.webSocketFactory).toBe("function");
    expect(client.reconnectDelay).toBeGreaterThan(0);
    expect(REPORT_TOPIC).toBe("/topic/reports");
    expect(ALERT_TOPIC).toBe("/topic/alerts");
  });

  it("connects directly to VITE_WS_URL when it is configured", async () => {
    vi.stubEnv("VITE_WS_URL", "wss://drinks-api.example.test/ws-stock-alerts");
    vi.resetModules();
    const { createRealtimeClient } = await import("./realtime");

    const client = createRealtimeClient();

    expect(client.brokerURL).toBe("wss://drinks-api.example.test/ws-stock-alerts");
    expect(client.webSocketFactory).toBeUndefined();
  });
});

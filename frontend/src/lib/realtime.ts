import { Client, type IStompSocket } from "@stomp/stompjs";
import SockJS from "sockjs-client";

import { API_BASE_URL } from "./api";

/** Running sales snapshot, broadcast after every committed order. */
export const REPORT_TOPIC = "/topic/reports";

/** Low-stock alerts, broadcast when a deduction leaves a row under its threshold. */
export const ALERT_TOPIC = "/topic/alerts";

const WS_PATH = "/ws-stock-alerts";

function readEnv(value: string | undefined): string | undefined {
  const trimmed = value?.trim();
  return trimmed ? trimmed : undefined;
}

/**
 * Builds the STOMP client. With `VITE_WS_URL` set the browser dials that native WebSocket
 * directly; otherwise it falls back to SockJS on the API origin, which is why the backend
 * registers `/ws-stock-alerts` both bare and with SockJS.
 */
export function createRealtimeClient(url = import.meta.env.VITE_WS_URL): Client {
  const client = new Client({
    reconnectDelay: 5_000,
    heartbeatIncoming: 10_000,
    heartbeatOutgoing: 10_000,
  });

  const configuredUrl = readEnv(url);
  if (configuredUrl) {
    client.brokerURL = configuredUrl;
  } else {
    client.webSocketFactory = () =>
      new SockJS(`${API_BASE_URL}${WS_PATH}`) as unknown as IStompSocket;
  }

  return client;
}

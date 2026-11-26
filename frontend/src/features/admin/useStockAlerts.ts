import { useEffect, useRef } from "react";

import { ALERT_TOPIC, createRealtimeClient } from "@/lib/realtime";
import type { StockAlert } from "@/types/api";

/**
 * Subscribes to `/topic/alerts` for as long as the component is mounted. The callback is kept in a
 * ref so re-renders never tear down and rebuild the socket.
 */
export function useStockAlerts(onAlert: (alert: StockAlert) => void) {
  const handler = useRef(onAlert);
  handler.current = onAlert;

  useEffect(() => {
    const client = createRealtimeClient();
    client.onConnect = () => {
      client.subscribe(ALERT_TOPIC, (message) => {
        try {
          handler.current(JSON.parse(message.body) as StockAlert);
        } catch {
          // A malformed frame must not take the dashboard down.
        }
      });
    };
    client.activate();

    return () => {
      void client.deactivate();
    };
  }, []);
}

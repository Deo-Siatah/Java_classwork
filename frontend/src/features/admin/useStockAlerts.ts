import { useEffect, useRef } from "react";

import { ALERT_TOPIC, createRealtimeClient, REPORT_TOPIC } from "@/lib/realtime";
import type { SalesUpdate, StockAlert } from "@/types/api";

/**
 * Subscribes to dashboard topics on one socket. Both callbacks stay in refs so dashboard renders
 * never tear down and reconnect the socket.
 */
export function useStockAlerts(
  onAlert: (alert: StockAlert) => void,
  onSalesUpdate: (update: SalesUpdate) => void,
) {
  const alertHandler = useRef(onAlert);
  const salesHandler = useRef(onSalesUpdate);
  alertHandler.current = onAlert;
  salesHandler.current = onSalesUpdate;

  useEffect(() => {
    const client = createRealtimeClient();
    client.onConnect = () => {
      client.subscribe(ALERT_TOPIC, (message) => {
        try {
          alertHandler.current(JSON.parse(message.body) as StockAlert);
        } catch {
          // A malformed frame must not take the dashboard down.
        }
      });
      client.subscribe(REPORT_TOPIC, (message) => {
        try {
          salesHandler.current(JSON.parse(message.body) as SalesUpdate);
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

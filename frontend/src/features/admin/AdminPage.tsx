import { useQueryClient } from "@tanstack/react-query";
import { useState } from "react";

import { Button } from "@/components/ui/button";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { formatMoney } from "@/lib/money";
import { queryKeys } from "@/lib/queryKeys";
import type { Admin, StockAlert } from "@/types/api";

import {
  useAdminSession,
  useCustomerOrders,
  useGrandTotal,
  useLogout,
  useSalesByBranch,
} from "./hooks";
import { LoginForm } from "./LoginForm";
import { StockPanel } from "./StockPanel";
import { useStockAlerts } from "./useStockAlerts";

type Tab = "activity" | "branches" | "stock";

export function AdminPage() {
  const session = useAdminSession();

  if (session.isPending) {
    return <p className="text-sm text-muted-foreground">Checking sign-in…</p>;
  }

  if (session.data === null || session.data === undefined) {
    return <LoginForm />;
  }

  return <Dashboard admin={session.data} />;
}

function Dashboard({ admin }: { admin: Admin }) {
  const [tab, setTab] = useState<Tab>("activity");
  const [alerts, setAlerts] = useState<StockAlert[]>([]);
  const queryClient = useQueryClient();
  const logout = useLogout();
  const grandTotal = useGrandTotal();

  useStockAlerts((alert) => {
    setAlerts((current) => [alert, ...current].slice(0, 3));
    void queryClient.invalidateQueries({ queryKey: queryKeys.allInventory });
    void queryClient.invalidateQueries({ queryKey: ["reports"] });
  });

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <p className="text-sm text-muted-foreground">Signed in as {admin.username}</p>
        <Button variant="outline" onClick={() => logout.mutate()} disabled={logout.isPending}>
          Sign out
        </Button>
      </div>

      <div className="space-y-2">
        {alerts.map((alert, index) => (
          <div
            key={`${alert.alertTimestamp}-${index}`}
            role="status"
            className="rounded-md border border-destructive/40 bg-destructive/10 p-3"
          >
            <p className="text-sm font-medium">
              {alert.drinkName} is low at {alert.branchName}
            </p>
            <p className="text-sm text-muted-foreground">
              {alert.remainingQuantity} left (threshold {alert.threshold}). {alert.message}
            </p>
            <Button
              size="sm"
              variant="ghost"
              onClick={() => setAlerts((current) => current.filter((_, i) => i !== index))}
            >
              Dismiss
            </Button>
          </div>
        ))}
      </div>

      <Card>
        <CardHeader>
          <CardTitle>Grand total</CardTitle>
          <CardDescription>Every branch, every order.</CardDescription>
        </CardHeader>
        <CardContent>
          <p className="text-3xl font-semibold">
            {grandTotal.data ? formatMoney(grandTotal.data.grandTotal) : "…"}
          </p>
        </CardContent>
      </Card>

      <div className="flex flex-wrap gap-2" role="group" aria-label="Dashboard sections">
        {(
          [
            ["activity", "Customer activity"],
            ["branches", "Branch breakdown"],
            ["stock", "Stock"],
          ] as const
        ).map(([value, label]) => (
          <Button
            key={value}
            type="button"
            aria-pressed={tab === value}
            variant={tab === value ? "default" : "outline"}
            onClick={() => setTab(value)}
          >
            {label}
          </Button>
        ))}
      </div>

      {tab === "activity" ? <CustomerActivity /> : null}
      {tab === "branches" ? <BranchBreakdown /> : null}
      {tab === "stock" ? <StockPanel /> : null}
    </div>
  );
}

function CustomerActivity() {
  const orders = useCustomerOrders();

  return (
    <Card>
      <CardHeader>
        <CardTitle>Customer activity</CardTitle>
        <CardDescription>Who bought what, where.</CardDescription>
      </CardHeader>
      <CardContent>
        {orders.data?.length === 0 ? (
          <p className="text-sm text-muted-foreground">No orders yet.</p>
        ) : null}
        <table className="w-full text-left text-sm">
          <thead className="text-muted-foreground">
            <tr>
              <th className="pb-2 font-medium">Customer</th>
              <th className="pb-2 font-medium">Phone</th>
              <th className="pb-2 font-medium">Branch</th>
              <th className="pb-2 font-medium">Amount</th>
            </tr>
          </thead>
          <tbody className="divide-y">
            {orders.data?.map((order) => (
              <tr key={order.orderId}>
                <td className="py-2">{order.customerName}</td>
                <td className="py-2">{order.phoneNumber}</td>
                <td className="py-2">{order.branchName}</td>
                <td className="py-2">{formatMoney(order.amount)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </CardContent>
    </Card>
  );
}

function BranchBreakdown() {
  const report = useSalesByBranch();

  return (
    <Card>
      <CardHeader>
        <CardTitle>Branch breakdown</CardTitle>
        <CardDescription>Sales per branch, zeros included.</CardDescription>
      </CardHeader>
      <CardContent>
        <ul className="divide-y">
          {report.data?.branchSales.map((row) => (
            <li key={row.branchName} className="flex items-center justify-between py-2 text-sm">
              <span>{row.branchName}</span>
              <span className="font-medium">{formatMoney(row.sales)}</span>
            </li>
          ))}
        </ul>
      </CardContent>
    </Card>
  );
}

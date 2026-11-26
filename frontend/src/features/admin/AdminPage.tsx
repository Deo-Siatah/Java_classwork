import { useQueryClient } from "@tanstack/react-query";
import { useEffect, useState } from "react";
import { Activity, Building2, CircleDollarSign, Compass, LogOut, MapPin, Mountain, PackageCheck, Waves, X } from "lucide-react";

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
  useAllBranches,
  useAllInventory,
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
  const inventory = useAllInventory();
  const branches = useAllBranches();

  useEffect(() => {
    if (alerts.length === 0) return;
    const timer = window.setTimeout(() => setAlerts((current) => current.slice(0, -1)), 6500);
    return () => window.clearTimeout(timer);
  }, [alerts]);

  useStockAlerts((alert) => {
    setAlerts((current) => [alert, ...current].slice(0, 3));
    void queryClient.invalidateQueries({ queryKey: queryKeys.allInventory });
    void queryClient.invalidateQueries({ queryKey: ["reports"] });
  }, () => {
    // A committed order changes sales, customer activity, and stock even when no alert was triggered.
    void queryClient.invalidateQueries({ queryKey: ["reports"] });
    void queryClient.invalidateQueries({ queryKey: queryKeys.allInventory });
  });

  return (
    <div className="space-y-7">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div><p className="mb-1 text-xs font-bold uppercase tracking-[0.2em] text-primary">Fazy Driks / Headquarters</p><h1 className="text-3xl font-black tracking-tight sm:text-4xl">Good day, {admin.username}<span className="text-primary">.</span></h1><p className="mt-2 text-sm text-muted-foreground">Your live view of sales, branches, and stock health.</p><p className="mt-1 text-xs font-medium text-slate-500">Signed in as {admin.username}</p></div>
        <Button variant="outline" className="rounded-xl bg-white" onClick={() => logout.mutate()} disabled={logout.isPending}>
          <LogOut size={15} /> {logout.isPending ? "Signing out…" : "Sign out"}
        </Button>
      </div>

      <div aria-label="Stock alerts" className="fixed bottom-5 right-5 z-50 flex w-[min(24rem,calc(100vw-2.5rem))] flex-col gap-3">
        {alerts.map((alert, index) => (
          <div
            key={`${alert.alertTimestamp}-${index}`}
            role="status"
            className="rounded-2xl border border-red-200 bg-white p-4 shadow-[0_18px_55px_-20px_rgba(127,29,29,0.35)] ring-1 ring-red-100"
          >
            <div className="flex items-start gap-3"><span className="grid size-9 shrink-0 place-items-center rounded-xl bg-red-50 text-destructive"><PackageCheck size={18} /></span><div className="min-w-0 flex-1"><div className="flex items-start justify-between gap-2"><p className="text-[11px] font-black uppercase tracking-wider text-destructive">Low stock alert</p><button type="button" aria-label="Dismiss alert" className="text-slate-400 hover:text-slate-700" onClick={() => setAlerts((current) => current.filter((_, i) => i !== index))}><X size={16} /></button></div><p className="mt-1 text-sm font-bold text-slate-900">{alert.drinkName}</p><p className="mt-0.5 text-xs text-slate-600">{alert.branchName} · {alert.remainingQuantity} left of {alert.threshold} required</p><p className="mt-2 text-[11px] text-muted-foreground">{alert.message}</p></div></div>
          </div>
        ))}
      </div>

      <Card className="overflow-hidden border-0 bg-slate-950 text-white shadow-[0_20px_60px_-34px_rgba(15,23,42,0.45)]">
        <CardHeader>
          <CardTitle className="flex items-center gap-2"><CircleDollarSign size={19} className="text-blue-300" />Grand total</CardTitle>
          <CardDescription className="text-slate-300">Every branch, every order.</CardDescription>
        </CardHeader>
        <CardContent>
          <p className="text-4xl font-black tracking-tight">
            {grandTotal.data ? formatMoney(grandTotal.data.grandTotal) : "…"}
          </p>
        </CardContent>
      </Card>

      <div className="grid gap-4 sm:grid-cols-3">
        <KpiCard title="Branches" value={branches.data ? String(branches.data.length).padStart(2, "0") : "—"} hint="Connected locations" icon={Building2} tone="dark" />
        <KpiCard title="Low stock items" value={inventory.data ? String(inventory.data.filter((row) => row.belowThreshold).length).padStart(2, "0") : "—"} hint="Need attention now" icon={PackageCheck} tone="red" />
        <KpiCard title="Live alerts" value={String(alerts.length).padStart(2, "0")} hint="Recent stock warnings" icon={Activity} tone="blue" />
      </div>

      <div className="flex flex-wrap gap-2 border-b pb-3" role="group" aria-label="Dashboard sections">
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
            className={tab === value ? "rounded-xl shadow-sm" : "rounded-xl bg-white"}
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

function KpiCard({ title, value, hint, icon: Icon, tone }: { title: string; value: string; hint: string; icon: typeof CircleDollarSign; tone: "blue" | "dark" | "red" }) {
  const styles = { blue: "bg-blue-50 text-primary", dark: "bg-slate-100 text-slate-800", red: "bg-red-50 text-destructive" };
  return <Card className="border-0 shadow-[0_12px_45px_-32px_rgba(15,23,42,0.38)] ring-1 ring-slate-200/80"><CardContent className="flex items-start justify-between p-5"><div><p className="text-xs font-bold uppercase tracking-[0.15em] text-muted-foreground">{title}</p><p className="mt-3 text-3xl font-black tracking-tight">{value}</p><p className="mt-1 text-xs text-muted-foreground">{hint}</p></div><span className={`grid size-11 place-items-center rounded-xl ${styles[tone]}`}><Icon size={20} /></span></CardContent></Card>;
}

function CustomerActivity() {
  const orders = useCustomerOrders();

  return (
      <Card className="overflow-hidden border-0 shadow-[0_12px_45px_-32px_rgba(15,23,42,0.38)] ring-1 ring-slate-200/80">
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
            <li key={row.branchName} className="flex items-center justify-between rounded-xl px-3 py-3 text-sm transition hover:bg-slate-50">
              <span className="flex items-center gap-3"><span className="grid size-9 place-items-center rounded-xl bg-blue-50 text-primary">{branchIcon(row.branchName)}</span><span className="font-semibold">{row.branchName}</span></span>
              <span className="font-medium">{formatMoney(row.sales)}</span>
            </li>
          ))}
        </ul>
      </CardContent>
    </Card>
  );
}

function branchIcon(branchName: string) {
  if (branchName === "NAIROBI") return <Compass size={17} />;
  if (branchName === "NAKURU") return <Mountain size={17} />;
  if (branchName === "MOMBASA") return <Waves size={17} />;
  return <MapPin size={17} />;
}

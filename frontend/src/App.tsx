import { Link, Navigate, Route, Routes } from "react-router-dom";
import { ArrowUpRight, ClipboardList, LayoutDashboard, Wine } from "lucide-react";

import { AdminPage } from "@/features/admin/AdminPage";
import { NotFoundPage } from "@/routes/NotFoundPage";
import { OrderPage } from "@/features/order/OrderPage";

export default function App() {
  return (
    <div className="min-h-screen bg-background text-foreground">
      <header className="sticky top-0 z-40 border-b border-border/80 bg-white/90 shadow-[0_2px_14px_-12px_rgba(15,23,42,0.28)] backdrop-blur-xl">
        <div className="mx-auto flex max-w-7xl items-center justify-between gap-4 px-4 py-3 sm:px-6 lg:px-8">
          <Link to="/order" className="flex items-center gap-3" aria-label="Fazy Driks POS home">
            <span className="grid size-10 place-items-center rounded-xl bg-slate-950 text-white shadow-sm">
              <Wine size={19} strokeWidth={2.3} />
            </span>
            <span className="leading-tight">
              <span className="block text-[15px] font-black tracking-tight">Fazy Driks</span>
              <span className="block text-[10px] font-semibold uppercase tracking-[0.2em] text-muted-foreground">Point of sale</span>
            </span>
          </Link>
          <nav className="flex items-center gap-1 rounded-xl border bg-slate-50/80 p-1 text-sm" aria-label="Main navigation">
            <Link className="inline-flex items-center gap-2 rounded-lg px-3 py-2 font-semibold text-slate-600 transition hover:bg-white hover:text-slate-950 hover:shadow-sm" to="/order">
              <ClipboardList size={16} /> <span>New order</span>
            </Link>
            <Link className="inline-flex items-center gap-2 rounded-lg px-3 py-2 font-semibold text-slate-600 transition hover:bg-white hover:text-slate-950 hover:shadow-sm" to="/admin">
              <LayoutDashboard size={16} /> <span>Dashboard</span>
            </Link>
          </nav>
          <div className="hidden items-center gap-2 text-xs font-medium text-muted-foreground sm:flex">
            <span className="size-2 rounded-full bg-emerald-500" /> POS online <ArrowUpRight size={14} />
          </div>
        </div>
      </header>
      <main className="mx-auto max-w-7xl px-4 py-7 sm:px-6 sm:py-9 lg:px-8">
        <Routes>
          <Route path="/" element={<Navigate replace to="/order" />} />
          <Route path="/order" element={<OrderPage />} />
          <Route path="/admin" element={<AdminPage />} />
          <Route path="*" element={<NotFoundPage />} />
        </Routes>
      </main>
    </div>
  );
}

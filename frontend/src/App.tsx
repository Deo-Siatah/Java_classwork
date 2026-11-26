import { Link, Navigate, Route, Routes } from "react-router-dom";

import { AdminPage } from "@/features/admin/AdminPage";
import { NotFoundPage } from "@/routes/NotFoundPage";
import { OrderPage } from "@/features/order/OrderPage";

export default function App() {
  return (
    <div className="min-h-screen bg-background text-foreground">
      <header className="border-b bg-card">
        <div className="mx-auto flex max-w-5xl items-center justify-between px-4 py-3">
          <span className="text-sm font-semibold tracking-wide">Drinks Distribution</span>
          <nav className="flex items-center gap-4 text-sm">
            <Link className="hover:underline" to="/order">
              Order
            </Link>
            <Link className="hover:underline" to="/admin">
              Admin
            </Link>
          </nav>
        </div>
      </header>
      <main className="mx-auto max-w-5xl px-4 py-8">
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

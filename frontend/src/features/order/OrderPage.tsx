import { useEffect, useState, type FormEvent } from "react";
import { Check, CircleCheck, Compass, MapPin, Mountain, Search, ShoppingBag, Waves } from "lucide-react";

import { Button } from "@/components/ui/button";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { formatMoney } from "@/lib/money";
import type { Customer, Order } from "@/types/api";

import { addToCart, cartTotal, setQuantity, type CartLine } from "./cart";
import {
  apiErrorMessage,
  useBranchInventory,
  useBranches,
  useCustomerLookup,
  usePlaceOrder,
  useRegisterCustomer,
} from "./hooks";

export function OrderPage() {
  const [branchId, setBranchId] = useState<number | null>(null);
  const [cart, setCart] = useState<CartLine[]>([]);
  const [phone, setPhone] = useState("");
  const [submittedPhone, setSubmittedPhone] = useState<string | null>(null);
  const [registered, setRegistered] = useState<Customer | null>(null);
  const [selectedCustomer, setSelectedCustomer] = useState<Customer | null>(null);
  const [fullName, setFullName] = useState("");
  const [placed, setPlaced] = useState<Order | null>(null);

  const branches = useBranches();
  const inventory = useBranchInventory(branchId);
  const lookup = useCustomerLookup(submittedPhone);
  const register = useRegisterCustomer();
  const placeOrder = usePlaceOrder();

  useEffect(() => {
    const normalized = phone.trim();
    setSelectedCustomer(null);
    setRegistered(null);
    if (!/^\d{9,15}$/.test(normalized)) {
      setSubmittedPhone(null);
      return;
    }
    const timer = window.setTimeout(() => setSubmittedPhone(normalized), 300);
    return () => window.clearTimeout(timer);
  }, [phone]);

  const customer = registered ?? selectedCustomer;
  const searching = submittedPhone !== null && submittedPhone === phone.trim() && lookup.isPending;
  const needsRegistration =
    submittedPhone !== null && submittedPhone === phone.trim() && registered === null && lookup.isSuccess && lookup.data === null;

  function chooseBranch(nextBranchId: number) {
    setBranchId(nextBranchId);
    // Stock differs per branch, so a cart built elsewhere cannot be reused.
    setCart([]);
    setPlaced(null);
    placeOrder.reset();
  }

  async function registerCustomer(event: FormEvent) {
    event.preventDefault();
    if (submittedPhone === null) {
      return;
    }
    const created = await register.mutateAsync({ fullName, phoneNumber: submittedPhone });
    setRegistered(created);
    setSelectedCustomer(created);
  }

  async function submitOrder() {
    if (customer === null || branchId === null || cart.length === 0) {
      return;
    }
    try {
      const order = await placeOrder.mutateAsync({
        customerId: customer.customerId,
        branchId,
        items: cart.map(({ drinkId, quantity }) => ({ drinkId, quantity })),
      });
      setPlaced(order);
      setCart([]);
    } catch {
      // The failure is surfaced from `placeOrder.error` below.
    }
  }

  if (placed !== null) {
    return <Receipt order={placed} onRestart={() => setPlaced(null)} />;
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div><p className="mb-1 text-xs font-bold uppercase tracking-[0.2em] text-primary">Sales terminal</p><h1 className="text-3xl font-black tracking-tight sm:text-4xl">New order<span className="text-primary">.</span></h1><p className="mt-2 text-sm text-muted-foreground">Select a branch, identify your customer, and build a fresh order.</p></div>
        <div className="inline-flex items-center gap-2 rounded-full border bg-white px-3 py-2 text-xs font-semibold text-slate-600 shadow-sm"><span className="size-2 rounded-full bg-emerald-500" /> Live inventory</div>
      </div>
      <div className="grid items-start gap-6 lg:grid-cols-[minmax(0,1fr)_360px]">
      <div className="space-y-5">
      <Card>
        <CardHeader>
          <CardTitle>Choose a branch</CardTitle>
          <CardDescription>
            View branch-specific stock and pricing before you build the cart.
          </CardDescription>
        </CardHeader>
        <CardContent className="space-y-2">
          <p className="text-sm font-medium">Branch</p>
          <div className="grid grid-cols-2 gap-2 sm:grid-cols-4" role="group" aria-label="Branch">
            {branches.data?.map((branch) => {
              const active = branchId === branch.branchId;
              const BranchIcon = branch.branchName === "MOMBASA" ? Waves : branch.branchName === "NAKURU" ? Mountain : branch.branchName === "NAIROBI" ? Compass : MapPin;
              return (
                <button key={branch.branchId} type="button" aria-pressed={active} onClick={() => chooseBranch(branch.branchId)} className={`group flex min-h-24 flex-col items-start justify-between rounded-xl border p-3 text-left transition-all ${active ? "border-primary bg-blue-50/80 text-primary shadow-sm ring-1 ring-primary/15" : "border-slate-200 bg-white hover:-translate-y-0.5 hover:border-slate-300 hover:shadow-sm"}`}>
                  <span className={`grid size-8 place-items-center rounded-lg ${active ? "bg-primary text-white" : "bg-slate-100 text-slate-600 group-hover:bg-blue-50 group-hover:text-primary"}`}><BranchIcon size={17} /></span>
                  <span className="flex w-full items-center justify-between text-xs font-bold tracking-wide">{branch.branchName}{active ? <Check size={15} /> : null}</span>
                </button>
              );
            })}
          </div>
          {branches.isError ? (
            <p className="text-sm text-destructive">Could not load branches.</p>
          ) : null}
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle>Who&apos;s ordering?</CardTitle>
          <CardDescription>Enter a mobile number and we&apos;ll find the customer automatically.</CardDescription>
        </CardHeader>
        <CardContent className="space-y-3">
          <div className="relative">
              <Search size={17} className="absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
              <label className="sr-only" htmlFor="phone">Mobile number</label>
              <input
                id="phone"
                className="h-12 w-full rounded-xl border border-input bg-slate-50 pl-10 pr-4 text-sm outline-none transition focus:border-primary focus:bg-white focus:ring-4 focus:ring-primary/10"
                value={phone}
                onChange={(event) => { setPhone(event.target.value.replace(/[^\d+]/g, "")); placeOrder.reset(); }}
                placeholder="0712 345 678"
                autoComplete="tel"
              />
          </div>

          {searching ? <p className="flex items-center gap-2 text-sm text-muted-foreground"><span className="size-2 animate-pulse rounded-full bg-primary" />Checking customer records…</p> : null}
          {customer !== null ? (
            <div className="flex items-center gap-3 rounded-xl border border-emerald-200 bg-emerald-50 p-3 text-sm">
              <span className="grid size-9 shrink-0 place-items-center rounded-full bg-emerald-600 text-white"><CircleCheck size={18} /></span>
              <div className="min-w-0 flex-1"><p className="text-[11px] font-bold uppercase tracking-wider text-emerald-700">Customer selected</p><p className="truncate font-semibold text-slate-900">Ordering for {customer.fullName}</p></div>
              <button type="button" className="text-xs font-semibold text-emerald-800 underline" onClick={() => setSelectedCustomer(null)}>Change</button>
            </div>
          ) : submittedPhone !== null && submittedPhone === phone.trim() && lookup.data ? (
            <button type="button" onClick={() => setSelectedCustomer(lookup.data ?? null)} className="flex w-full items-center gap-3 rounded-xl border border-blue-200 bg-blue-50/80 p-3 text-left transition hover:border-primary hover:bg-blue-50">
              <span className="grid size-9 place-items-center rounded-full bg-white font-bold text-primary shadow-sm">{lookup.data.fullName.slice(0, 1).toUpperCase()}</span>
              <span className="min-w-0 flex-1"><span className="block text-[11px] font-bold uppercase tracking-wider text-primary">We found you</span><span className="block truncate font-semibold text-slate-900">{lookup.data.fullName}</span></span>
              <span className="text-xs font-bold text-primary">Continue as {lookup.data.fullName} <Check size={14} className="ml-1 inline" /></span>
            </button>
          ) : null}

          {needsRegistration ? (
            <>
              <p className="rounded-lg bg-slate-50 p-3 text-sm text-muted-foreground">
                No customer found for {submittedPhone}. Add your name to continue.
              </p>
              <form className="flex flex-wrap items-end gap-2" onSubmit={registerCustomer}>
                <div className="grid gap-1">
                  <label className="text-sm font-medium" htmlFor="fullName">
                    Full name
                  </label>
                  <input
                    id="fullName"
                    className="h-10 rounded-md border border-input bg-background px-3 text-sm"
                    value={fullName}
                    onChange={(event) => setFullName(event.target.value)}
                    autoComplete="name"
                  />
                </div>
                <Button type="submit" disabled={register.isPending || fullName.trim() === ""}>
                  Register customer
                </Button>
              </form>
              {register.isError ? (
                <p role="alert" className="text-sm text-destructive">
                  {apiErrorMessage(register.error, "Could not register the customer.")}
                </p>
              ) : null}
            </>
          ) : null}
        </CardContent>
      </Card>

      {branchId !== null ? (
        <Card className="overflow-hidden border-0 shadow-[0_12px_45px_-32px_rgba(15,23,42,0.38)] ring-1 ring-slate-200/80">
          <CardHeader>
            <CardTitle>Catalogue</CardTitle>
            <CardDescription>Stock shown is live for the selected branch.</CardDescription>
          </CardHeader>
          <CardContent>
            {inventory.isPending ? <p className="text-sm">Loading stock…</p> : null}
            {inventory.isError ? (
              <p className="text-sm text-destructive">Could not load this branch&apos;s stock.</p>
            ) : null}
            {inventory.data?.length === 0 ? (
              <p className="text-sm text-muted-foreground">No stock recorded for this branch.</p>
            ) : null}
            <ul className="divide-y">
              {inventory.data?.map((item) => (
                <li key={item.drinkId} className="flex items-center justify-between gap-4 py-3">
                  <div>
                    <p className="font-medium">{item.brandName}</p>
                    <p className="text-sm text-muted-foreground">
                      <span>{formatMoney(item.unitPrice)}</span>
                      <span aria-hidden="true"> · </span>
                      <span>{item.quantity} in stock</span>
                    </p>
                  </div>
                  <Button
                    type="button"
                    variant="outline"
                    aria-label={`Add ${item.brandName}`}
                    disabled={item.quantity === 0}
                    onClick={() =>
                      setCart((current) =>
                        addToCart(current, {
                          drinkId: item.drinkId,
                          brandName: item.brandName,
                          unitPrice: item.unitPrice,
                          available: item.quantity,
                        }),
                      )
                    }
                  >
                    Add
                  </Button>
                </li>
              ))}
            </ul>
          </CardContent>
        </Card>
      ) : null}

      </div>

      <section aria-label="Cart" className="lg:sticky lg:top-24">
        <Card className="overflow-hidden border-0 shadow-[0_20px_60px_-34px_rgba(15,23,42,0.45)] ring-1 ring-slate-200/80">
          <CardHeader className="bg-slate-950 text-white">
            <CardTitle className="flex items-center gap-2 text-xl"><ShoppingBag size={18} />Cart <span className="ml-auto rounded-full bg-white/10 px-2.5 py-1 text-xs">{cart.length} items</span></CardTitle>
            <CardDescription className="text-slate-300">A clear summary of your selected drinks.</CardDescription>
          </CardHeader>
          <CardContent className="space-y-3">
            {cart.length === 0 ? (
              <div className="rounded-xl border border-dashed bg-slate-50 px-4 py-8 text-center"><ShoppingBag size={24} className="mx-auto mb-2 text-slate-400" /><p className="text-sm font-semibold">Your cart is waiting</p><p className="mt-1 text-xs text-muted-foreground">Add drinks from the catalogue.</p></div>
            ) : (
              <ul className="divide-y">
                {cart.map((line) => (
                  <li key={line.drinkId} className="flex items-center justify-between gap-3 py-3">
                    <span className="text-sm">
                      {line.brandName} × {line.quantity}
                    </span>
                    <div className="flex items-center gap-2">
                      <span className="text-sm text-muted-foreground">
                        {formatMoney(line.unitPrice * line.quantity)}
                      </span>
                      <Button
                        type="button"
                        size="sm"
                        variant="outline"
                        aria-label={`Decrease ${line.brandName}`}
                        onClick={() =>
                          setCart((current) =>
                            setQuantity(current, line.drinkId, line.quantity - 1),
                          )
                        }
                      >
                        −
                      </Button>
                      <Button
                        type="button"
                        size="sm"
                        variant="outline"
                        aria-label={`Increase ${line.brandName}`}
                        disabled={line.quantity >= line.available}
                        onClick={() =>
                          setCart((current) =>
                            setQuantity(current, line.drinkId, line.quantity + 1),
                          )
                        }
                      >
                        +
                      </Button>
                    </div>
                  </li>
                ))}
              </ul>
            )}

            <div className="flex items-center justify-between border-t border-dashed pt-4 text-sm">
              <span className="font-medium">Total</span>
              <span data-testid="cart-total" className="text-xl font-black tracking-tight">
                {formatMoney(cartTotal(cart))}
              </span>
            </div>

            {placeOrder.isError ? (
              <p role="alert" className="text-sm text-destructive">
                {apiErrorMessage(placeOrder.error, "Could not place the order.")}
              </p>
            ) : null}

            <Button
              type="button"
              className="h-12 w-full rounded-xl text-sm font-bold shadow-md shadow-primary/20"
              onClick={submitOrder}
              disabled={customer === null || cart.length === 0 || placeOrder.isPending}
            >
              {placeOrder.isPending ? "Placing…" : "Place order"}
            </Button>
          </CardContent>
        </Card>
      </section>
      </div>
    </div>
  );
}

function Receipt({ order, onRestart }: { order: Order; onRestart: () => void }) {
  return (
    <Card>
      <CardHeader>
        <CardTitle>Order #{order.orderId} placed</CardTitle>
        <CardDescription>
          {order.customerName} · {order.branchName}
        </CardDescription>
      </CardHeader>
      <CardContent className="space-y-3">
        <ul className="divide-y">
          {order.items.map((line) => (
            <li key={line.drinkId} className="flex items-center justify-between py-2 text-sm">
              <span>
                {line.brandName} × {line.quantity}
              </span>
              <span className="text-muted-foreground">{formatMoney(line.subtotal)}</span>
            </li>
          ))}
        </ul>
        <div className="flex items-center justify-between border-t pt-3 text-sm">
          <span className="font-medium">Total</span>
          <span className="font-semibold">{formatMoney(order.totalAmount)}</span>
        </div>
        <Button type="button" variant="secondary" onClick={onRestart}>
          Start another order
        </Button>
      </CardContent>
    </Card>
  );
}

import { useState, type FormEvent } from "react";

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
  const [fullName, setFullName] = useState("");
  const [placed, setPlaced] = useState<Order | null>(null);

  const branches = useBranches();
  const inventory = useBranchInventory(branchId);
  const lookup = useCustomerLookup(submittedPhone);
  const register = useRegisterCustomer();
  const placeOrder = usePlaceOrder();

  const customer = registered ?? lookup.data ?? null;
  const searching = submittedPhone !== null && lookup.isPending;
  const needsRegistration =
    submittedPhone !== null && registered === null && lookup.isSuccess && lookup.data === null;

  function chooseBranch(nextBranchId: number) {
    setBranchId(nextBranchId);
    // Stock differs per branch, so a cart built elsewhere cannot be reused.
    setCart([]);
    setPlaced(null);
    placeOrder.reset();
  }

  function lookUpCustomer(event: FormEvent) {
    event.preventDefault();
    setRegistered(null);
    setSubmittedPhone(phone.trim() === "" ? null : phone.trim());
    placeOrder.reset();
  }

  async function registerCustomer(event: FormEvent) {
    event.preventDefault();
    if (submittedPhone === null) {
      return;
    }
    const created = await register.mutateAsync({ fullName, phoneNumber: submittedPhone });
    setRegistered(created);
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
      <Card>
        <CardHeader>
          <CardTitle>Place an order</CardTitle>
          <CardDescription>
            Pick the branch that serves you, find the customer, then add drinks.
          </CardDescription>
        </CardHeader>
        <CardContent className="space-y-2">
          <p className="text-sm font-medium">Branch</p>
          <div className="flex flex-wrap gap-2" role="group" aria-label="Branch">
            {branches.data?.map((branch) => (
              <Button
                key={branch.branchId}
                type="button"
                aria-pressed={branchId === branch.branchId}
                variant={branchId === branch.branchId ? "default" : "outline"}
                onClick={() => chooseBranch(branch.branchId)}
              >
                {branch.branchName}
              </Button>
            ))}
          </div>
          {branches.isError ? (
            <p className="text-sm text-destructive">Could not load branches.</p>
          ) : null}
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle>Customer</CardTitle>
          <CardDescription>Search by phone; register first-time buyers on the spot.</CardDescription>
        </CardHeader>
        <CardContent className="space-y-3">
          <form className="flex flex-wrap items-end gap-2" onSubmit={lookUpCustomer}>
            <div className="grid gap-1">
              <label className="text-sm font-medium" htmlFor="phone">
                Phone number
              </label>
              <input
                id="phone"
                className="h-10 rounded-md border border-input bg-background px-3 text-sm"
                value={phone}
                onChange={(event) => setPhone(event.target.value)}
                placeholder="0712345678"
                autoComplete="tel"
              />
            </div>
            <Button type="submit" variant="secondary" disabled={searching}>
              Find customer
            </Button>
          </form>

          {customer !== null ? (
            <p className="text-sm">Ordering for {customer.fullName}</p>
          ) : null}

          {needsRegistration ? (
            <>
              <p className="text-sm text-muted-foreground">
                No customer found for {submittedPhone}.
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
        <Card>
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

      <section aria-label="Cart">
        <Card>
          <CardHeader>
            <CardTitle>Cart</CardTitle>
            <CardDescription>Prices are confirmed by the server at checkout.</CardDescription>
          </CardHeader>
          <CardContent className="space-y-3">
            {cart.length === 0 ? (
              <p className="text-sm text-muted-foreground">Your cart is empty.</p>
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

            <div className="flex items-center justify-between border-t pt-3 text-sm">
              <span className="font-medium">Total</span>
              <span data-testid="cart-total" className="font-semibold">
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
              onClick={submitOrder}
              disabled={customer === null || cart.length === 0 || placeOrder.isPending}
            >
              {placeOrder.isPending ? "Placing…" : "Place order"}
            </Button>
          </CardContent>
        </Card>
      </section>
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

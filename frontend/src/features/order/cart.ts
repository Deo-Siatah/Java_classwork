import type { Money } from "@/types/api";

/** A drink in the cart. Prices come from the branch catalogue, never from user input. */
export interface CartLine {
  drinkId: number;
  brandName: string;
  unitPrice: number;
  quantity: number;
  available: number;
}

export interface CartItem {
  drinkId: number;
  brandName: string;
  unitPrice: Money;
  available: number;
}

function toCents(amount: number): number {
  return Math.round(amount * 100);
}

/** Adds one unit, merging into the existing line and never exceeding branch stock. */
export function addToCart(cart: CartLine[], item: CartItem): CartLine[] {
  const existing = cart.find((line) => line.drinkId === item.drinkId);
  if (existing) {
    return setQuantity(cart, item.drinkId, existing.quantity + 1);
  }
  if (item.available <= 0) {
    return cart;
  }
  return [
    ...cart,
    {
      drinkId: item.drinkId,
      brandName: item.brandName,
      unitPrice: Number(item.unitPrice),
      quantity: 1,
      available: item.available,
    },
  ];
}

/** Sets an absolute quantity, clamped to `[0, available]`; zero removes the line. */
export function setQuantity(
  cart: CartLine[],
  drinkId: number,
  quantity: number,
): CartLine[] {
  return cart.flatMap((line) => {
    if (line.drinkId !== drinkId) {
      return [line];
    }
    const next = Math.min(quantity, line.available);
    return next <= 0 ? [] : [{ ...line, quantity: next }];
  });
}

/** Sum in cents so 3 × 49.99 + 0.02 is 149.99, not 149.98999999999998. */
export function cartTotal(cart: CartLine[]): number {
  const cents = cart.reduce(
    (sum, line) => sum + toCents(line.unitPrice) * line.quantity,
    0,
  );
  return cents / 100;
}

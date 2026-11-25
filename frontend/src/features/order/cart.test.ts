import { describe, expect, it } from "vitest";

import { addToCart, cartTotal, setQuantity, type CartLine } from "./cart";

const tusker = { drinkId: 1, brandName: "Tusker Lager 500ml", unitPrice: "185.50", available: 3 };
const coke = { drinkId: 2, brandName: "Coca-Cola 500ml", unitPrice: "60.00", available: 10 };

function lines(cart: CartLine[]): string[] {
  return cart.map((line) => `${line.brandName} x${line.quantity}`);
}

describe("cart", () => {
  it("adds a new drink as a new line", () => {
    const cart = addToCart([], tusker);

    expect(lines(cart)).toEqual(["Tusker Lager 500ml x1"]);
    expect(cart[0].unitPrice).toBe(185.5);
  });

  it("merges repeated additions of the same drink", () => {
    const cart = addToCart(addToCart([], tusker), tusker);

    expect(cart).toHaveLength(1);
    expect(lines(cart)).toEqual(["Tusker Lager 500ml x2"]);
  });

  it("never lets a line exceed what the branch has in stock", () => {
    let cart = addToCart([], tusker);
    cart = addToCart(cart, tusker);
    cart = addToCart(cart, tusker);
    cart = addToCart(cart, tusker);

    expect(lines(cart)).toEqual(["Tusker Lager 500ml x3"]);
  });

  it("removes a line when its quantity drops to zero", () => {
    const cart = addToCart(addToCart([], tusker), coke);

    expect(lines(setQuantity(cart, coke.drinkId, 0))).toEqual(["Tusker Lager 500ml x1"]);
  });

  it("caps an explicit quantity at the available stock", () => {
    const cart = setQuantity(addToCart([], tusker), tusker.drinkId, 99);

    expect(lines(cart)).toEqual(["Tusker Lager 500ml x3"]);
  });

  it("totals the lines in cents without floating point drift", () => {
    let cart = setQuantity(addToCart([], { ...tusker, unitPrice: "49.99" }), 1, 3);
    cart = addToCart(cart, { ...coke, unitPrice: "0.02" });

    expect(cartTotal(cart)).toBe(149.99);
  });

  it("totals an empty cart as zero", () => {
    expect(cartTotal([])).toBe(0);
  });
});

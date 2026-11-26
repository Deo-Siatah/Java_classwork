import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { http, HttpResponse } from "msw";
import { beforeEach, describe, expect, it } from "vitest";

import { server } from "@/test/server";
import { renderWithProviders } from "@/test/utils";
import type { Customer, InventoryItem, Order, PlaceOrderRequest } from "@/types/api";
import { OrderPage } from "./OrderPage";

const tusker: InventoryItem = {
  drinkId: 1,
  brandName: "Tusker Lager 500ml",
  category: "Beer",
  unitPrice: 185.5,
  quantity: 3,
  threshold: 10,
  belowThreshold: true,
};

const soldOutCoke: InventoryItem = {
  drinkId: 2,
  brandName: "Coca-Cola 500ml",
  category: "Soft drink",
  unitPrice: 60,
  quantity: 0,
  threshold: 10,
  belowThreshold: true,
};

const wanjiku: Customer = {
  customerId: 7,
  fullName: "Wanjiku Kamau",
  phoneNumber: "0712345678",
};

const order: Order = {
  orderId: 42,
  customerName: "Wanjiku Kamau",
  branchName: "NAKURU",
  totalAmount: 371,
  orderDate: "2026-11-25T09:00:00Z",
  items: [
    {
      drinkId: 1,
      brandName: "Tusker Lager 500ml",
      quantity: 2,
      unitPrice: 185.5,
      subtotal: 371,
    },
  ],
};

const conflict = {
  timestamp: "2026-11-25T09:00:00Z",
  status: 409,
  error: "Conflict",
  message: "Insufficient stock for Tusker Lager 500ml at NAKURU: requested 2, available 1",
  path: "/api/orders",
  details: ["requested 2", "available 1"],
};

function inventoryIs(items: InventoryItem[]) {
  server.use(http.get("*/api/inventory/1", () => HttpResponse.json(items)));
}

function customerSearch(found: Customer | null) {
  server.use(
    http.get("*/api/customers", () =>
      found ? HttpResponse.json(found) : HttpResponse.json(conflict, { status: 404 }),
    ),
  );
}

async function pickNakuru(user: ReturnType<typeof userEvent.setup>) {
  await user.click(await screen.findByRole("button", { name: "NAKURU" }));
  await screen.findByText("Tusker Lager 500ml");
}

async function pickNairobi(user: ReturnType<typeof userEvent.setup>) {
  await user.click(await screen.findByRole("button", { name: "NAIROBI" }));
  await screen.findByText("Tusker Lager 500ml");
}

async function findCustomer(user: ReturnType<typeof userEvent.setup>, phone = "0712345678") {
  await user.type(screen.getByLabelText(/mobile number/i), phone);
  await user.click(await screen.findByRole("button", { name: /continue as wanjiku kamau/i }));
  await screen.findByText(/ordering for wanjiku kamau/i);
}

describe("OrderPage", () => {
  beforeEach(() => {
    inventoryIs([tusker, soldOutCoke]);
    customerSearch(wanjiku);
  });

  it("offers every branch, Nairobi HQ included", async () => {
    renderWithProviders(<OrderPage />);

    // Await each one: React appends the buttons as separate DOM nodes, so a synchronous query can
    // observe a half-committed list.
    expect(await screen.findByRole("button", { name: "NAKURU" })).toBeInTheDocument();
    expect(await screen.findByRole("button", { name: "MOMBASA" })).toBeInTheDocument();
    expect(await screen.findByRole("button", { name: "KISUMU" })).toBeInTheDocument();
    expect(await screen.findByRole("button", { name: "NAIROBI" })).toBeInTheDocument();
  });

  it("shows the chosen branch catalogue with live stock and disables sold-out drinks", async () => {
    const user = userEvent.setup();
    renderWithProviders(<OrderPage />);

    await pickNakuru(user);

    expect(screen.getByText(/185\.50/)).toBeInTheDocument();
    expect(screen.getByText(/3 in stock/i)).toBeInTheDocument();
    expect(screen.getByText(/0 in stock/i)).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Add Coca-Cola 500ml" })).toBeDisabled();
    expect(screen.getByRole("button", { name: "Add Tusker Lager 500ml" })).toBeEnabled();
  });

  it("adds drinks to the cart and totals them from catalogue prices", async () => {
    const user = userEvent.setup();
    renderWithProviders(<OrderPage />);

    await pickNakuru(user);
    const add = screen.getByRole("button", { name: "Add Tusker Lager 500ml" });
    await user.click(add);
    await user.click(add);

    const cart = screen.getByRole("region", { name: /cart/i });
    expect(within(cart).getByText(/Tusker Lager 500ml × 2/)).toBeInTheDocument();
    expect(screen.getByTestId("cart-total")).toHaveTextContent(/371\.00/);
  });

  it("posts customer, branch and quantities without any client-side price", async () => {
    let sent: PlaceOrderRequest | undefined;
    server.use(
      http.post("*/api/orders", async ({ request }) => {
        sent = (await request.json()) as PlaceOrderRequest;
        return HttpResponse.json(order, { status: 201 });
      }),
    );

    const user = userEvent.setup();
    renderWithProviders(<OrderPage />);

    await pickNakuru(user);
    await user.click(screen.getByRole("button", { name: "Add Tusker Lager 500ml" }));
    await user.click(screen.getByRole("button", { name: "Add Tusker Lager 500ml" }));
    await findCustomer(user);
    await user.click(screen.getByRole("button", { name: /place order/i }));

    expect(await screen.findByRole("heading", { name: /order #42 placed/i })).toBeInTheDocument();
    expect(sent).toEqual({
      customerId: wanjiku.customerId,
      branchId: 1,
      items: [{ drinkId: tusker.drinkId, quantity: 2 }],
    });
  });

  it("places an order for Nairobi using Nairobi's branch id", async () => {
    const branches = [
      { branchId: 4, branchName: "NAIROBI", location: "Nairobi" },
      { branchId: 1, branchName: "NAKURU", location: "Nakuru" },
      { branchId: 2, branchName: "MOMBASA", location: "Mombasa" },
      { branchId: 3, branchName: "KISUMU", location: "Kisumu" },
    ];
    let sent: PlaceOrderRequest | undefined;
    server.use(
      http.get("*/api/branches", () => HttpResponse.json(branches)),
      http.get("*/api/inventory/4", () => HttpResponse.json([tusker, soldOutCoke])),
      http.post("*/api/orders", async ({ request }) => {
        sent = (await request.json()) as PlaceOrderRequest;
        return HttpResponse.json({ ...order, branchName: "NAIROBI" }, { status: 201 });
      }),
    );

    const user = userEvent.setup();
    renderWithProviders(<OrderPage />);

    await pickNairobi(user);
    await user.click(screen.getByRole("button", { name: "Add Tusker Lager 500ml" }));
    await findCustomer(user);
    await user.click(screen.getByRole("button", { name: /place order/i }));

    expect(await screen.findByRole("heading", { name: /order #42 placed/i })).toBeInTheDocument();
    expect(screen.getByText(/NAIROBI/)).toBeInTheDocument();
    expect(sent).toEqual({
      customerId: wanjiku.customerId,
      branchId: 4,
      items: [{ drinkId: tusker.drinkId, quantity: 1 }],
    });
  });

  it("reports a 409 and refreshes stock instead of pretending the order worked", async () => {
    let inventoryCalls = 0;
    server.use(
      http.get("*/api/inventory/1", () => {
        inventoryCalls += 1;
        return HttpResponse.json([tusker, soldOutCoke]);
      }),
      http.post("*/api/orders", () => HttpResponse.json(conflict, { status: 409 })),
    );

    const user = userEvent.setup();
    renderWithProviders(<OrderPage />);

    await pickNakuru(user);
    await user.click(screen.getByRole("button", { name: "Add Tusker Lager 500ml" }));
    await findCustomer(user);
    await user.click(screen.getByRole("button", { name: /place order/i }));

    expect(await screen.findByRole("alert")).toHaveTextContent(/insufficient stock/i);
    await waitFor(() => expect(inventoryCalls).toBeGreaterThanOrEqual(2));
    expect(screen.queryByRole("heading", { name: /order #/i })).not.toBeInTheDocument();
  });

  it("registers a customer the phone search could not find", async () => {
    let registered: { fullName: string; phoneNumber: string } | undefined;
    server.use(
      http.get("*/api/customers", () => HttpResponse.json(conflict, { status: 404 })),
      http.post("*/api/customers", async ({ request }) => {
        registered = (await request.json()) as { fullName: string; phoneNumber: string };
        return HttpResponse.json<Customer>(
          { customerId: 8, ...registered },
          { status: 201 },
        );
      }),
    );

    const user = userEvent.setup();
    renderWithProviders(<OrderPage />);

    await user.type(screen.getByLabelText(/mobile number/i), "0799999999");
    await screen.findByText(/no customer found/i);

    await user.type(screen.getByLabelText(/full name/i), "Achieng Otieno");
    await user.click(screen.getByRole("button", { name: /register customer/i }));

    expect(await screen.findByText(/ordering for achieng otieno/i)).toBeInTheDocument();
    expect(registered).toEqual({ fullName: "Achieng Otieno", phoneNumber: "0799999999" });
  });

  it("checks the phone automatically and lets the customer confirm their name", async () => {
    let lookupCalls = 0;
    server.use(
      http.get("*/api/customers", () => {
        lookupCalls += 1;
        return HttpResponse.json(wanjiku);
      }),
    );

    const user = userEvent.setup();
    renderWithProviders(<OrderPage />);
    await user.type(screen.getByLabelText(/mobile number/i), "0712345678");

    expect(await screen.findByRole("button", { name: /continue as wanjiku kamau/i })).toBeInTheDocument();
    expect(lookupCalls).toBeGreaterThan(0);
    expect(screen.queryByRole("button", { name: /find customer/i })).not.toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: /continue as wanjiku kamau/i }));
    expect(screen.getByText(/ordering for wanjiku kamau/i)).toBeInTheDocument();
  });
});

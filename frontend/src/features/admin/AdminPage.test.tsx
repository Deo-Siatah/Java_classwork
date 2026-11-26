import { act, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { http, HttpResponse } from "msw";
import { beforeEach, describe, expect, it, vi } from "vitest";

import { server } from "@/test/server";
import { renderWithProviders } from "@/test/utils";
import type {
  Admin,
  BranchSales,
  BranchStock,
  CustomerOrder,
  Drink,
  RestockRequest,
  SalesUpdate,
  StockAlert,
} from "@/types/api";

import { AdminPage } from "./AdminPage";

const { client, subscribers } = vi.hoisted(() => {
  const subscribers = new Map<string, (message: { body: string }) => void>();
  const client = {
    onConnect: undefined as (() => void) | undefined,
    subscribe: (topic: string, callback: (message: { body: string }) => void) => {
      subscribers.set(topic, callback);
      return { unsubscribe: () => {} };
    },
    activate: () => client.onConnect?.(),
    deactivate: () => {},
  };
  return { client, subscribers };
});

vi.mock("@/lib/realtime", () => ({
  createRealtimeClient: () => client,
  ALERT_TOPIC: "/topic/alerts",
  REPORT_TOPIC: "/topic/reports",
}));

const admin: Admin = { username: "admin", role: "ADMIN", expiresInSeconds: 28_800 };

const unauthorized = {
  timestamp: "2026-11-25T09:00:00Z",
  status: 401,
  error: "Unauthorized",
  message: "Admin sign-in required",
  path: "/api/auth/me",
  details: [],
};

const branchSales: BranchSales[] = [
  { branchName: "NAKURU", sales: 9000 },
  { branchName: "MOMBASA", sales: 3345.5 },
  { branchName: "KISUMU", sales: 0 },
  { branchName: "NAIROBI", sales: 0 },
];

const customerOrders: CustomerOrder[] = [
  {
    orderId: 3,
    customerName: "Wanjiku Kamau",
    phoneNumber: "0712345678",
    branchName: "NAKURU",
    orderDate: "2026-11-25T08:00:00Z",
    amount: 371,
  },
];

const drinks: Drink[] = [
  { drinkId: 1, brandName: "Tusker Lager 500ml", category: "Beer", unitPrice: 185.5 },
  { drinkId: 2, brandName: "Coca-Cola 500ml", category: "Soft drink", unitPrice: 60 },
];

function stock(quantity: number): BranchStock[] {
  return [
    {
      branchId: 1,
      branchName: "NAKURU",
      drinkId: 1,
      drinkName: "Tusker Lager 500ml",
      quantity,
      threshold: 10,
      belowThreshold: quantity < 10,
    },
  ];
}

const alert: StockAlert = {
  branchName: "NAKURU",
  drinkName: "Tusker Lager 500ml",
  remainingQuantity: 2,
  threshold: 10,
  alertTimestamp: "2026-11-25T09:05:00Z",
  message: "CRITICAL: Stock level below minimum threshold!",
};

let authenticated = false;
let restocked: RestockRequest | undefined;

function installAdminHandlers() {
  authenticated = false;
  restocked = undefined;
  let currentStock = stock(5);

  server.use(
    http.get("*/api/auth/me", () =>
      authenticated ? HttpResponse.json(admin) : HttpResponse.json(unauthorized, { status: 401 }),
    ),
    http.post("*/api/auth/login", () => {
      authenticated = true;
      return HttpResponse.json(admin);
    }),
    http.post("*/api/auth/logout", () => {
      authenticated = false;
      return HttpResponse.json({ message: "signed out" });
    }),
    http.get("*/api/reports/grand-total", () =>
      HttpResponse.json({ branchSales, grandTotal: 12345.5 }),
    ),
    http.get("*/api/reports/sales-by-branch", () =>
      HttpResponse.json({ branchSales, grandTotal: 12345.5 }),
    ),
    http.get("*/api/reports/customer-orders", () => HttpResponse.json(customerOrders)),
    http.get("*/api/inventory", () => HttpResponse.json(currentStock)),
    http.get("*/api/drinks", () => HttpResponse.json(drinks)),
    http.post("*/api/inventory/restock", async ({ request }) => {
      restocked = (await request.json()) as RestockRequest;
      currentStock = stock(currentStock[0].quantity + restocked.quantity);
      return HttpResponse.json(currentStock[0]);
    }),
  );
}

async function signIn(user: ReturnType<typeof userEvent.setup>) {
  await screen.findByRole("heading", { name: /admin sign-in/i });
  await user.type(screen.getByLabelText(/username/i), "admin");
  await user.type(screen.getByLabelText(/password/i), "correct horse");
  await user.click(screen.getByRole("button", { name: /sign in/i }));
  await screen.findByText(/grand total/i);
}

describe("AdminPage", () => {
  beforeEach(() => {
    installAdminHandlers();
  });

  it("shows the sign-in gate and no dashboard data when the session is missing", async () => {
    renderWithProviders(<AdminPage />);

    expect(await screen.findByRole("heading", { name: /admin sign-in/i })).toBeInTheDocument();
    expect(screen.queryByText(/grand total/i)).not.toBeInTheDocument();
  });

  it("signs in with the cookie session and shows the KPI cards", async () => {
    const user = userEvent.setup();
    renderWithProviders(<AdminPage />);

    await signIn(user);

    expect(screen.getByText(/12,345\.50/)).toBeInTheDocument();
    expect(screen.getByText(/signed in as admin/i)).toBeInTheDocument();
  });

  it("turns a pushed low-stock alert into a toast", async () => {
    authenticated = true;
    renderWithProviders(<AdminPage />);

    await screen.findByText(/grand total/i);

    act(() => {
      subscribers.get("/topic/alerts")?.({ body: JSON.stringify(alert) });
    });

    const toast = await screen.findByRole("status");
    expect(toast).toHaveTextContent(/Tusker Lager 500ml/);
    expect(toast).toHaveTextContent(/NAKURU/);
    expect(toast).toHaveTextContent(/2/);

    await userEvent.click(await screen.findByRole("button", { name: /dismiss/i }));
    expect(screen.queryByRole("status")).not.toBeInTheDocument();
  });

  it("refreshes sales, customer activity, and stock from the reports topic", async () => {
    authenticated = true;
    let currentTotal = 12345.5;
    let currentStock = stock(5);
    let currentOrders = customerOrders;
    let totalCalls = 0;
    let stockCalls = 0;
    let orderCalls = 0;
    server.use(
      http.get("*/api/reports/grand-total", () => {
        totalCalls += 1;
        return HttpResponse.json({ branchSales, grandTotal: currentTotal });
      }),
      http.get("*/api/inventory", () => {
        stockCalls += 1;
        return HttpResponse.json(currentStock);
      }),
      http.get("*/api/reports/customer-orders", () => {
        orderCalls += 1;
        return HttpResponse.json(currentOrders);
      }),
    );
    renderWithProviders(<AdminPage />);

    expect(await screen.findByText(/12,345\.50/)).toBeInTheDocument();
    expect(await screen.findByText("Wanjiku Kamau")).toBeInTheDocument();
    await waitFor(() => expect(stockCalls).toBeGreaterThan(0));

    currentTotal = 54321;
    currentStock = stock(2);
    currentOrders = [
      ...customerOrders,
      {
        orderId: 4,
        customerName: "Achieng Otieno",
        phoneNumber: "0799999999",
        branchName: "MOMBASA",
        orderDate: "2026-11-26T09:00:00Z",
        amount: 800,
      },
    ];
    act(() => {
      subscribers.get("/topic/reports")?.({
        body: JSON.stringify({
          grandTotal: 54321,
          branchSales: [
            { branchName: "NAKURU", sales: 40000 },
            { branchName: "MOMBASA", sales: 10000 },
            { branchName: "KISUMU", sales: 4321 },
            { branchName: "NAIROBI", sales: 0 },
          ],
        } satisfies SalesUpdate),
      });
    });

    expect(await screen.findByText(/54,321\.00/)).toBeInTheDocument();
    expect(await screen.findByText("Achieng Otieno")).toBeInTheDocument();
    await waitFor(() => {
      expect(totalCalls).toBeGreaterThan(1);
      expect(orderCalls).toBeGreaterThan(1);
      expect(stockCalls).toBeGreaterThan(1);
    });

    const user = userEvent.setup();
    await user.click(await screen.findByRole("button", { name: /^stock$/i }));
    expect(await screen.findByText(/2 units/)).toBeInTheDocument();
  });

  it("restocks through the mutation and refreshes the stock monitor", async () => {
    authenticated = true;
    const user = userEvent.setup();
    renderWithProviders(<AdminPage />);

    await screen.findByText(/grand total/i);
    await user.click(await screen.findByRole("button", { name: /^stock$/i }));

    expect(await screen.findByText(/5 units/)).toBeInTheDocument();

    const quantity = screen.getByLabelText(/quantity/i);
    await user.clear(quantity);
    await user.type(quantity, "24");
    await user.click(await screen.findByRole("button", { name: /^restock$/i }));

    await waitFor(() =>
      expect(restocked).toEqual({ branchId: 1, drinkId: 1, quantity: 24 }),
    );
    expect(await screen.findByText(/29 units/)).toBeInTheDocument();
  });

  it("shows customer activity and branch breakdown tabs", async () => {
    authenticated = true;
    const user = userEvent.setup();
    renderWithProviders(<AdminPage />);

    await screen.findByText(/grand total/i);

    expect(await screen.findByText("Wanjiku Kamau")).toBeInTheDocument();
    expect(screen.getByText("0712345678")).toBeInTheDocument();

    await user.click(await screen.findByRole("button", { name: /branch breakdown/i }));

    expect(screen.getByText("NAIROBI")).toBeInTheDocument();
    expect(screen.getByText(/9,000\.00/)).toBeInTheDocument();
  });

  it("signs out and returns to the gate", async () => {
    authenticated = true;
    const user = userEvent.setup();
    renderWithProviders(<AdminPage />);

    await screen.findByText(/grand total/i);
    await user.click(await screen.findByRole("button", { name: /sign out/i }));

    expect(await screen.findByRole("heading", { name: /admin sign-in/i })).toBeInTheDocument();
    expect(screen.queryByText(/grand total/i)).not.toBeInTheDocument();
  });
});


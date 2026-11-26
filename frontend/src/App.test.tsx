import { screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";

import App from "@/App";

import { renderWithProviders } from "./test/utils";

describe("App routing", () => {
  it("shows the customer order placeholder at /order", () => {
    renderWithProviders(<App />, "/order");

    expect(screen.getByRole("heading", { name: /place an order/i })).toBeInTheDocument();
    expect(screen.getByRole("link", { name: /admin/i })).toHaveAttribute("href", "/admin");
  });

  it("shows the admin sign-in gate at /admin", async () => {
    renderWithProviders(<App />, "/admin");

    expect(await screen.findByRole("heading", { name: /admin sign-in/i })).toBeInTheDocument();
    expect(screen.getByRole("link", { name: /order/i })).toHaveAttribute("href", "/order");
  });

  it("sends the root path to the order page", () => {
    renderWithProviders(<App />, "/");

    expect(screen.getByRole("heading", { name: /place an order/i })).toBeInTheDocument();
  });

  it("shows a not-found page for an unknown path", () => {
    renderWithProviders(<App />, "/no-such-page");

    expect(screen.getByRole("heading", { name: /page not found/i })).toBeInTheDocument();
    expect(screen.getByRole("link", { name: /back to ordering/i })).toHaveAttribute(
      "href",
      "/order",
    );
  });
});

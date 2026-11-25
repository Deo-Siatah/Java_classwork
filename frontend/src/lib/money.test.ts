import { describe, expect, it } from "vitest";

import { formatMoney } from "./money";

describe("formatMoney", () => {
  it("formats shillings with a thousands separator and two decimals", () => {
    expect(formatMoney(1250.5)).toMatch(/^(KES|Ksh)\s?1,250\.50$/);
  });

  it("keeps two decimals for whole numbers", () => {
    expect(formatMoney(0)).toMatch(/0\.00$/);
    expect(formatMoney(300)).toMatch(/300\.00$/);
  });

  it("accepts a decimal string from the API", () => {
    expect(formatMoney("450.00")).toBe(formatMoney(450));
  });
});

const KES = new Intl.NumberFormat("en-KE", {
  style: "currency",
  currency: "KES",
});

/** Formats shillings for display; API amounts arrive as numbers or numeric strings. */
export function formatMoney(amount: number | string): string {
  const value = typeof amount === "string" ? Number(amount) : amount;
  return KES.format(value);
}

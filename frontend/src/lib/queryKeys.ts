/**
 * Every React Query key in one place, so a mutation can invalidate a read without guessing
 * the array shape.
 */
export const queryKeys = {
  branches: ["branches"] as const,
  drinks: ["drinks"] as const,
  branchInventory: (branchId: number) => ["inventory", branchId] as const,
  allInventory: ["inventory", "all"] as const,
  customerByPhone: (phone: string) => ["customer", phone] as const,
  adminMe: ["auth", "me"] as const,
  salesByBranch: ["reports", "sales-by-branch"] as const,
  grandTotal: ["reports", "grand-total"] as const,
  customerOrders: (customerId?: number) =>
    ["reports", "customer-orders", customerId ?? "all"] as const,
} as const;

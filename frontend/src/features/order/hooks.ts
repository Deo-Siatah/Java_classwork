import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import axios from "axios";

import { api } from "@/lib/api";
import { queryKeys } from "@/lib/queryKeys";
import type {
  ApiErrorBody,
  Branch,
  CreateCustomerRequest,
  Customer,
  InventoryItem,
  Order,
  PlaceOrderRequest,
} from "@/types/api";

/** Nairobi HQ administers stock but is not orderable from the customer surface. */
export const CUSTOMER_BRANCHES = ["NAKURU", "MOMBASA", "KISUMU"] as const;

function isHttpStatus(error: unknown, status: number): boolean {
  return axios.isAxiosError(error) && error.response?.status === status;
}

export function isNotFound(error: unknown): boolean {
  return isHttpStatus(error, 404);
}

/** Prefers the server's message so a 409 names the drink and the remaining stock. */
export function apiErrorMessage(error: unknown, fallback: string): string {
  if (axios.isAxiosError<ApiErrorBody>(error)) {
    return error.response?.data?.message ?? fallback;
  }
  return fallback;
}

export function useBranches() {
  return useQuery({
    queryKey: queryKeys.branches,
    queryFn: async () => (await api.get<Branch[]>("/api/branches")).data,
    select: (branches) =>
      branches.filter((branch) =>
        (CUSTOMER_BRANCHES as readonly string[]).includes(branch.branchName),
      ),
  });
}

export function useBranchInventory(branchId: number | null) {
  return useQuery({
    queryKey: queryKeys.branchInventory(branchId ?? 0),
    enabled: branchId !== null,
    queryFn: async () => {
      if (branchId === null) {
        return [];
      }
      return (await api.get<InventoryItem[]>(`/api/inventory/${branchId}`)).data;
    },
  });
}

/** Resolves a phone number to a customer, treating 404 as "not registered yet". */
export function useCustomerLookup(phone: string | null) {
  return useQuery({
    queryKey: queryKeys.customerByPhone(phone ?? ""),
    enabled: phone !== null,
    retry: false,
    queryFn: async (): Promise<Customer | null> => {
      if (phone === null) {
        return null;
      }
      try {
        return (await api.get<Customer>("/api/customers", { params: { phone } })).data;
      } catch (error) {
        if (isNotFound(error)) {
          return null;
        }
        throw error;
      }
    },
  });
}

export function useRegisterCustomer() {
  return useMutation({
    mutationFn: async (request: CreateCustomerRequest) =>
      (await api.post<Customer>("/api/customers", request)).data,
  });
}

export function usePlaceOrder() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: async (request: PlaceOrderRequest) =>
      (await api.post<Order>("/api/orders", request)).data,
    // Refresh this branch's stock whether the order succeeded or lost a race.
    onSettled: (_order, _error, request) => {
      void queryClient.invalidateQueries({
        queryKey: queryKeys.branchInventory(request.branchId),
      });
      void queryClient.invalidateQueries({ queryKey: ["reports"] });
    },
  });
}

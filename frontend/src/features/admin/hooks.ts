import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import axios from "axios";

import { api } from "@/lib/api";
import { queryKeys } from "@/lib/queryKeys";
import type {
  Admin,
  Branch,
  BranchStock,
  CustomerOrder,
  Drink,
  LoginRequest,
  RestockRequest,
  SalesReport,
} from "@/types/api";

/** Session probe. A 401 is "not signed in", not a failure, so it maps to `null`. */
export function useAdminSession() {
  return useQuery({
    queryKey: queryKeys.adminMe,
    retry: false,
    staleTime: 5 * 60_000,
    queryFn: async (): Promise<Admin | null> => {
      try {
        return (await api.get<Admin>("/api/auth/me")).data;
      } catch (error) {
        if (axios.isAxiosError(error) && error.response?.status === 401) {
          return null;
        }
        throw error;
      }
    },
  });
}

export function useLogin() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: async (credentials: LoginRequest) =>
      (await api.post<Admin>("/api/auth/login", credentials)).data,
    onSuccess: (admin) => {
      queryClient.setQueryData(queryKeys.adminMe, admin);
    },
  });
}

export function useLogout() {
  const queryClient = useQueryClient();

  const clearSession = () => {
    // Local state is cleared even if the request fails, matching the "401 clears auth" rule.
    queryClient.setQueryData(queryKeys.adminMe, null);
    queryClient.removeQueries({ queryKey: queryKeys.allInventory });
  };

  return useMutation({
    mutationFn: async () => {
      await api.post("/api/auth/logout");
    },
    onSuccess: clearSession,
    onError: clearSession,
  });
}

export function useGrandTotal() {
  return useQuery({
    queryKey: queryKeys.grandTotal,
    queryFn: async () => (await api.get<SalesReport>("/api/reports/grand-total")).data,
  });
}

export function useSalesByBranch() {
  return useQuery({
    queryKey: queryKeys.salesByBranch,
    queryFn: async () => (await api.get<SalesReport>("/api/reports/sales-by-branch")).data,
  });
}

export function useCustomerOrders(customerId?: number) {
  return useQuery({
    queryKey: queryKeys.customerOrders(customerId),
    queryFn: async () =>
      (
        await api.get<CustomerOrder[]>("/api/reports/customer-orders", {
          params: customerId === undefined ? undefined : { customerId },
        })
      ).data,
  });
}

export function useAllInventory() {
  return useQuery({
    queryKey: queryKeys.allInventory,
    queryFn: async () => (await api.get<BranchStock[]>("/api/inventory")).data,
  });
}

/** Every branch, Nairobi HQ included — this is the admin surface. */
export function useAllBranches(enabled = true) {
  return useQuery({
    queryKey: queryKeys.branches,
    enabled,
    queryFn: async () => (await api.get<Branch[]>("/api/branches")).data,
  });
}

export function useDrinks(enabled = true) {
  return useQuery({
    queryKey: queryKeys.drinks,
    enabled,
    queryFn: async () => (await api.get<Drink[]>("/api/drinks")).data,
  });
}

export function useRestock() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: async (request: RestockRequest) =>
      (await api.post<BranchStock>("/api/inventory/restock", request)).data,
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: queryKeys.allInventory });
      void queryClient.invalidateQueries({ queryKey: ["reports"] });
    },
  });
}

/**
 * Mirrors the backend DTO records in `com.classwork.drinks.web.dto` and
 * `com.classwork.drinks.realtime`. Money crosses the wire as a JSON number or numeric
 * string, so it is typed as `number | string` and formatted with `formatMoney`.
 */

export type Money = number | string;

export interface Branch {
  branchId: number;
  branchName: string;
  location: string;
}

export interface Drink {
  drinkId: number;
  brandName: string;
  category: string;
  unitPrice: Money;
}

export interface InventoryItem {
  drinkId: number;
  brandName: string;
  category: string;
  unitPrice: Money;
  quantity: number;
  threshold: number;
  belowThreshold: boolean;
}

export interface BranchStock {
  branchId: number;
  branchName: string;
  drinkId: number;
  drinkName: string;
  quantity: number;
  threshold: number;
  belowThreshold: boolean;
}

export interface Customer {
  customerId: number;
  fullName: string;
  phoneNumber: string;
}

export interface CreateCustomerRequest {
  fullName: string;
  phoneNumber: string;
}

export interface OrderLineRequest {
  drinkId: number;
  quantity: number;
}

export interface PlaceOrderRequest {
  customerId: number;
  branchId: number;
  items: OrderLineRequest[];
}

export interface OrderLine {
  drinkId: number;
  brandName: string;
  quantity: number;
  unitPrice: Money;
  subtotal: Money;
}

export interface Order {
  orderId: number;
  customerName: string;
  branchName: string;
  totalAmount: Money;
  orderDate: string;
  items: OrderLine[];
}

export interface RestockRequest {
  branchId: number;
  drinkId: number;
  quantity: number;
}

export interface BranchSales {
  branchName: string;
  sales: Money;
}

/** Body of `GET /api/reports/sales-by-branch` and `GET /api/reports/grand-total`. */
export interface SalesReport {
  branchSales: BranchSales[];
  grandTotal: Money;
}

export interface CustomerOrder {
  orderId: number;
  customerName: string;
  phoneNumber: string;
  branchName: string;
  orderDate: string;
  amount: Money;
}

/** Body of `GET /api/auth/me` and `POST /api/auth/login`. */
export interface Admin {
  username: string;
  role: string;
  expiresInSeconds: number;
}

export interface LoginRequest {
  username: string;
  password: string;
}

/** Payload pushed to `/topic/reports` after every committed order. */
export interface SalesUpdate {
  grandTotal: Money;
  branchSales: BranchSales[];
}

/** Payload pushed to `/topic/alerts` when stock drops below its minimum threshold. */
export interface StockAlert {
  branchName: string;
  drinkName: string;
  remainingQuantity: number;
  threshold: number;
  alertTimestamp: string;
  message: string;
}

/** The `@RestControllerAdvice` envelope every non-2xx response carries. */
export interface ApiErrorBody {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  path: string;
  details: string[];
}

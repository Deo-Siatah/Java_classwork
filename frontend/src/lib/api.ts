import axios from "axios";
import type { InternalAxiosRequestConfig } from "axios";

const DEFAULT_BASE_URL = "http://localhost:8080";

function readEnv(value: string | undefined): string | undefined {
  const trimmed = value?.trim();
  return trimmed ? trimmed : undefined;
}

/** API origin with no trailing slash and no `/api` suffix. */
export const API_BASE_URL = readEnv(import.meta.env.VITE_API_BASE_URL) ?? DEFAULT_BASE_URL;

let csrfToken: string | null = null;
let csrfTokenRequest: Promise<string> | null = null;
const csrfExemptPaths = new Set(["/api/auth/login", "/api/customers", "/api/orders"]);

/**
 * Single Axios instance for the whole app.
 *
 * Admin auth rides on the `admin_token` HttpOnly cookie, so `withCredentials` is required.
 * Because of the cookie, unsafe admin methods use Spring Security's double-submit CSRF:
 * browser JavaScript cannot read the API cookie across the Vercel and Render domains. The API
 * returns the token at `/api/auth/csrf`; this client sends it in the header while credentials
 * carry the matching cookie.
 *
 * The fetch adapter is selected explicitly: it is the modern browser transport, and MSW can
 * only intercept it (jsdom's XMLHttpRequest bypasses the mock server).
 */
export const api = axios.create({
  baseURL: API_BASE_URL,
  adapter: "fetch",
  withCredentials: true,
  withXSRFToken: false,
});

api.defaults.headers.common.Accept = "application/json";

async function getCsrfToken(): Promise<string> {
  if (csrfToken !== null) return csrfToken;
  csrfTokenRequest ??= api.get<{ token: string }>("/api/auth/csrf")
    .then(({ data }) => {
      csrfToken = data.token;
      return data.token;
    })
    .catch((error: unknown) => {
      csrfTokenRequest = null;
      throw error;
    });
  return csrfTokenRequest;
}

api.interceptors.request.use(async (config: InternalAxiosRequestConfig) => {
  const method = (config.method ?? "get").toLowerCase();
  const path = config.url?.split("?")[0] ?? "";
  const unsafe = ["post", "put", "patch", "delete"].includes(method);
  if (unsafe && !csrfExemptPaths.has(path)) {
    config.headers.set("X-XSRF-TOKEN", await getCsrfToken());
  }
  return config;
});


import axios from "axios";

const DEFAULT_BASE_URL = "http://localhost:8080";

function readEnv(value: string | undefined): string | undefined {
  const trimmed = value?.trim();
  return trimmed ? trimmed : undefined;
}

/** API origin with no trailing slash and no `/api` suffix. */
export const API_BASE_URL = readEnv(import.meta.env.VITE_API_BASE_URL) ?? DEFAULT_BASE_URL;

/**
 * Single Axios instance for the whole app.
 *
 * Admin auth rides on the `admin_token` HttpOnly cookie, so `withCredentials` is required.
 * Because of the cookie, unsafe admin methods use Spring Security's double-submit CSRF:
 * Axios copies the `XSRF-TOKEN` cookie into the `X-XSRF-TOKEN` header. `withXSRFToken` forces
 * that even cross-origin, which is the deployed Vercel → Render setup.
 *
 * The fetch adapter is selected explicitly: it is the modern browser transport, and MSW can
 * only intercept it (jsdom's XMLHttpRequest bypasses the mock server).
 */
export const api = axios.create({
  baseURL: API_BASE_URL,
  adapter: "fetch",
  withCredentials: true,
  withXSRFToken: true,
  xsrfCookieName: "XSRF-TOKEN",
  xsrfHeaderName: "X-XSRF-TOKEN",
});

api.defaults.headers.common.Accept = "application/json";


import { describe, expect, it, vi } from "vitest";

import type { Branch } from "@/types/api";

describe("api client", () => {
  it("sends cookies and the double-submit CSRF pair with every request", async () => {
    vi.resetModules();
    const { api } = await import("./api");

    expect(api.defaults.withCredentials).toBe(true);
    expect(api.defaults.withXSRFToken).toBe(true);
    expect(api.defaults.xsrfCookieName).toBe("XSRF-TOKEN");
    expect(api.defaults.xsrfHeaderName).toBe("X-XSRF-TOKEN");
    expect(api.defaults.headers.common.Accept).toBe("application/json");
  });

  it("defaults to the local backend when VITE_API_BASE_URL is missing", async () => {
    vi.stubEnv("VITE_API_BASE_URL", "");
    vi.resetModules();
    const { API_BASE_URL } = await import("./api");

    expect(API_BASE_URL).toBe("http://localhost:8080");
  });

  it("uses VITE_API_BASE_URL when the environment provides one", async () => {
    vi.stubEnv("VITE_API_BASE_URL", "https://drinks-api.example.test");
    vi.resetModules();
    const { api, API_BASE_URL } = await import("./api");

    expect(API_BASE_URL).toBe("https://drinks-api.example.test");
    expect(api.defaults.baseURL).toBe("https://drinks-api.example.test");
  });

  it("talks to the mocked backend", async () => {
    vi.stubEnv("VITE_API_BASE_URL", "https://drinks-api.example.test");
    vi.resetModules();
    const { api } = await import("./api");

    const response = await api.get<Branch[]>("/api/branches");

    expect(response.data.map((branch) => branch.branchName)).toEqual([
      "NAKURU",
      "MOMBASA",
      "KISUMU",
      "NAIROBI",
    ]);
  });
});

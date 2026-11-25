import { http, HttpResponse } from "msw";
import { setupServer } from "msw/node";

import type { Branch } from "@/types/api";

/**
 * Handlers shared by every component test. Individual tests add one-off handlers with
 * `server.use(...)`; anything unmatched fails the test so a missing mock is never silent.
 */
export const handlers = [
  http.get("*/api/branches", () =>
    HttpResponse.json<Branch[]>([
      { branchId: 1, branchName: "NAKURU", location: "Nakuru CBD" },
      { branchId: 2, branchName: "MOMBASA", location: "Mombasa Island" },
      { branchId: 3, branchName: "KISUMU", location: "Kisumu CBD" },
      { branchId: 4, branchName: "NAIROBI", location: "Nairobi HQ" },
    ]),
  ),
];

export const server = setupServer(...handlers);

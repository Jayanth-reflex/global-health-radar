import { defineConfig, devices } from "@playwright/test";

/**
 * Smoke tests for the core public journeys. Run against a deployed (or locally running) app with a
 * reachable gateway in Phase 7: `E2E_BASE_URL=https://... npx playwright test`.
 */
export default defineConfig({
  testDir: "./e2e",
  fullyParallel: true,
  reporter: "list",
  use: {
    baseURL: process.env.E2E_BASE_URL ?? "http://localhost:3000",
    trace: "on-first-retry",
  },
  projects: [{ name: "chromium", use: { ...devices["Desktop Chrome"] } }],
});

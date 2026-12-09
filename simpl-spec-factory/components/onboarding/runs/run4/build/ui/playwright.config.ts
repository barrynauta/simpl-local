import { defineConfig, devices } from '@playwright/test';

/**
 * End-to-end tests against a running UI (default http://localhost:4633, the gateway-backed
 * instance). Run with: UI_URL=http://localhost:4633 npx playwright test
 * The suite expects the stack of work/compose.yml to be up (Keycloak and gateway on 8396).
 */
export default defineConfig({
  testDir: './e2e',
  timeout: 60_000,
  expect: { timeout: 10_000 },
  fullyParallel: false,
  workers: 1,
  retries: 0,
  reporter: [['list']],
  use: {
    baseURL: process.env['UI_URL'] ?? 'http://localhost:4633',
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure',
  },
  projects: [{ name: 'chromium', use: { ...devices['Desktop Chrome'] } }],
});

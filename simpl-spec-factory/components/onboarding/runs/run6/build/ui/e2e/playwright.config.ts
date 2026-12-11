import { defineConfig, devices } from '@playwright/test';

/**
 * End-to-end tests against a running stack (UI, gateway, Keycloak, backend).
 * UI_URL: the UI (default http://localhost:4633). GATEWAY_URL: the tier-1 gateway (default http://localhost:8396).
 * EIDAS_OFF_UI_URL: the second UI with eIDAS switched off (default http://localhost:4634).
 */
export default defineConfig({
  testDir: '.',
  testMatch: /.*\.e2e\.ts$/,
  outputDir: './test-results',
  timeout: 60_000,
  expect: { timeout: 10_000 },
  fullyParallel: false,
  workers: 1,
  retries: 0,
  reporter: [['list'], ['html', { outputFolder: './playwright-report', open: 'never' }]],
  use: {
    baseURL: process.env['UI_URL'] ?? 'http://localhost:4633',
    headless: true,
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure',
  },
  projects: [{ name: 'chromium', use: { ...devices['Desktop Chrome'] } }],
});

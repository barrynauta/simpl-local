import AxeBuilder from '@axe-core/playwright';
import { expect, Page, Route } from '@playwright/test';

export const UI_URL = process.env['UI_URL'] ?? 'http://localhost:4633';
export const GATEWAY_URL = process.env['GATEWAY_URL'] ?? 'http://localhost:8396';
export const EIDAS_OFF_UI_URL = process.env['EIDAS_OFF_UI_URL'] ?? 'http://localhost:4634';
const PASSWORD_SUFFIX = process.env['E2E_PASSWORD_SUFFIX'] ?? '-Pass1!';

export const APPLICANT_AREA = '/onboarding/application/onboarding-requests';
export const NOTARY_AREA = '/onboarding/administration';
export const TEMPLATES_AREA = '/onboarding/administration/management/onboarding-procedures';

/** Opens a protected page and logs in on the Keycloak form (test realm users: password = user name + suffix). */
export async function loginAt(page: Page, path: string, user: string, base = UI_URL): Promise<void> {
  await page.goto(`${base}${path}`);
  await page.waitForURL(/\/protocol\/openid-connect\/auth|\/login-actions\//, { timeout: 20_000 });
  await page.locator('#username').fill(user);
  await page.locator('#password').fill(`${user}${PASSWORD_SUFFIX}`);
  await Promise.all([page.waitForURL((u) => u.toString().startsWith(base)), page.locator('#kc-login').click()]);
  await expect(page.locator('[data-testid="current-user"]')).toHaveText(user);
}

export function uniqueOrg(prefix = 'E2E Org'): string {
  return `${prefix} ${Date.now()} ${Math.floor(Math.random() * 1000)}`;
}

/** Answers matching API calls with an RFC 9457 problem. */
export function problem(status: number, type: string, detail?: string) {
  return async (route: Route) =>
    route.fulfill({
      status,
      contentType: 'application/problem+json',
      body: JSON.stringify({ type, title: undefined, status, ...(detail ? { detail } : {}) }),
    });
}

export async function expectNoSeriousA11yViolations(page: Page): Promise<void> {
  const res = await new AxeBuilder({ page }).analyze();
  const bad = res.violations.filter((v) => v.impact === 'critical' || v.impact === 'serious');
  expect(bad.map((v) => `${v.id}: ${v.nodes.map((n) => n.target.join(' ')).join(', ')}`)).toEqual([]);
}

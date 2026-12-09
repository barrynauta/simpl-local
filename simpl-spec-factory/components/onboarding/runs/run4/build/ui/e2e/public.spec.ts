import { expect, test } from '@playwright/test';
import { USERS, keycloakLogin, loginAuthority } from './helpers';

test.describe('public start page and login (D66, D67, D27)', () => {
  test('start page answers without login', async ({ page }) => {
    const res = await page.goto('/');
    expect(res?.status()).toBe(200);
    await expect(page.getByTestId('start-title')).toBeVisible();
    await expect(page.getByTestId('access-portal')).toHaveText(/Access the onboarding portal/);
    await expect(page.getByTestId('authority-login')).toHaveText(/Governance authority login/);
  });

  test('the portal button logs in to realm onboarding with PKCE', async ({ page }) => {
    await page.goto('/');
    await page.getByTestId('access-portal').click();
    await page.waitForURL(/\/auth\/realms\/onboarding\/protocol\/openid-connect\/auth/);
    const url = new URL(page.url());
    expect(url.searchParams.get('client_id')).toBe('frontend-cli');
    expect(url.searchParams.get('response_type')).toBe('code');
    expect(url.searchParams.get('code_challenge_method')).toBe('S256');
  });

  test('the governance authority login uses realm authority', async ({ page }) => {
    await page.goto('/');
    await page.getByTestId('authority-login').click();
    await page.waitForURL(/\/auth\/realms\/authority\/protocol\/openid-connect\/auth/);
  });

  test('a management page without a session logs in to realm authority', async ({ page }) => {
    await page.goto('/onboarding/administration');
    await page.waitForURL(/\/auth\/realms\/authority\//);
  });

  test('an applicant page without a session logs in to realm onboarding', async ({ page }) => {
    await page.goto('/onboarding/application/onboarding-requests');
    await page.waitForURL(/\/auth\/realms\/onboarding\//);
  });

  test('a user without a known role sees Access denied', async ({ page }) => {
    await loginAuthority(page, USERS.noRole);
    await expect(page).toHaveURL(/\/access-denied$/);
    await expect(page.getByTestId('access-denied')).toContainText('Access denied');
  });

  test('tokens are not stored in web storage', async ({ page }) => {
    await page.goto('/onboarding/application/onboarding-requests');
    await keycloakLogin(page, USERS.applicant);
    await expect(page.getByTestId('current-user')).toBeVisible();
    const stored = await page.evaluate(() => JSON.stringify({ ...localStorage }) + JSON.stringify({ ...sessionStorage }));
    expect(stored).not.toMatch(/eyJ[A-Za-z0-9_-]{10,}\./);
  });

  test('unknown routes show the not found page', async ({ page }) => {
    await page.goto('/does/not/exist');
    await expect(page.getByTestId('not-found')).toBeVisible();
  });
});

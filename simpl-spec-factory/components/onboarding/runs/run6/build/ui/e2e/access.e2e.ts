import { expect, test } from '@playwright/test';
import { loginAt, NOTARY_AREA, TEMPLATES_AREA } from './support';

test.describe('access denied (REG-010, REG-017)', () => {
  test('a user without NOTARY or T2IAA_M sees Access denied', async ({ page }) => {
    await loginAt(page, NOTARY_AREA, 'other1');
    await expect(page.getByRole('heading', { name: 'Access denied' })).toBeVisible();
    await expect(page).toHaveURL(new RegExp(`${NOTARY_AREA}$`));
  });

  test('a T2IAA_M-only user sees Access denied on the request pages, without redirect or table', async ({ page }) => {
    await loginAt(page, `${NOTARY_AREA}/onboarding-requests`, 'manager1');
    await expect(page.getByRole('heading', { name: 'Access denied' })).toBeVisible();
    await expect(page).toHaveURL(/\/onboarding\/administration\/onboarding-requests$/);
    await expect(page.locator('table')).toHaveCount(0);
  });

  test('a NOTARY-only user sees Access denied on the template pages', async ({ page }) => {
    await loginAt(page, TEMPLATES_AREA, 'notary1');
    await expect(page.getByRole('heading', { name: 'Access denied' })).toBeVisible();
  });
});

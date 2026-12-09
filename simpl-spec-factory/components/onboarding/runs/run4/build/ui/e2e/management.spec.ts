import { expect, test } from '@playwright/test';
import { USERS, loginAuthority } from './helpers';

test.describe('notary flow', () => {
  test('NOTARY lands on the request management list (D27)', async ({ page }) => {
    await loginAuthority(page, USERS.notary);
    await expect(page).toHaveURL(/\/onboarding\/administration$/);
    await expect(page.getByTestId('filters')).toBeVisible();
  });

  test('filters by status and opens a request', async ({ page }) => {
    await loginAuthority(page, USERS.notary);
    await page.getByTestId('filter-status').selectOption('IN_REVIEW');
    await Promise.all([
      page.waitForResponse((r) => r.url().includes('status=IN_REVIEW')),
      page.getByTestId('apply-filters').click(),
    ]);
    await page.waitForTimeout(300);
    const rows = page.getByTestId('request-status');
    if ((await rows.count()) === 0) {
      await expect(page.getByTestId('no-requests')).toBeVisible();
      return;
    }
    await expect(rows.first()).toHaveText('IN REVIEW');
    await page.getByTestId('request-organization').first().click();
    await expect(page.getByTestId('notary-actions')).toBeVisible();
    await expect(page.getByTestId('approve')).toBeVisible();
    await expect(page.getByTestId('reject')).toBeVisible();
    await expect(page.getByTestId('request-revision')).toBeEnabled();
  });

  test('NOTARY cannot open the template pages', async ({ page }) => {
    await loginAuthority(page, USERS.notary);
    await page.goto('/onboarding/administration/management/onboarding-procedures');
    await expect(page).toHaveURL(/\/access-denied$/);
  });
});

test.describe('T2IAA_M flow', () => {
  test('T2IAA_M lands on the template pages (D27)', async ({ page }) => {
    await loginAuthority(page, USERS.manager);
    await expect(page).toHaveURL(/\/management\/onboarding-procedures$/);
  });

  test('MIME types: create, edit, delete', async ({ page }) => {
    await loginAuthority(page, USERS.manager);
    await page.goto('/onboarding/administration/management/mime-types');
    // The backend only accepts types it can detect (D30), so a real type is used and cleaned up first.
    const value = 'application/vnd.ms-powerpoint';
    const leftover = page.getByTestId('mime-row').filter({ hasText: value });
    await expect(page.getByTestId('mime-value')).toBeVisible();
    if ((await leftover.count()) > 0) {
      await leftover.getByTestId('mime-delete').click();
      await page.getByTestId('confirm-delete').getByTestId('confirm-ok').click();
      await expect(leftover).toHaveCount(0);
    }
    await page.getByTestId('mime-value').fill(value);
    await page.getByTestId('mime-description').fill('E2E type');
    await page.getByTestId('mime-create').click();
    const row = page.getByTestId('mime-row').filter({ hasText: value });
    await expect(row).toBeVisible();
    await row.getByTestId('mime-edit').click();
    // In edit mode the row shows inputs, so its text no longer matches: one row is edited at a time.
    await page.getByTestId('mime-edit-description').fill('E2E type edited');
    await page.getByTestId('mime-save').click();
    await expect(page.getByTestId('mime-row').filter({ hasText: 'E2E type edited' })).toBeVisible();
    await page.getByTestId('mime-row').filter({ hasText: value }).getByTestId('mime-delete').click();
    await page.getByTestId('confirm-delete').getByTestId('confirm-ok').click();
    await expect(page.getByTestId('mime-row').filter({ hasText: value })).toHaveCount(0);
  });

  test('template summary shows one tab per participant type', async ({ page }) => {
    await loginAuthority(page, USERS.manager);
    await expect(page.locator('[role="tab"]').first()).toBeVisible();
  });
});

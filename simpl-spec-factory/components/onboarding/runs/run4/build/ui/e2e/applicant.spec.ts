import { expect, test } from '@playwright/test';
import { USERS, loginApplicant } from './helpers';

test.describe('applicant flow', () => {
  test('lands on the request list after login (D67)', async ({ page }) => {
    await loginApplicant(page);
    await expect(page).toHaveURL(/\/onboarding\/application\/onboarding-requests$/);
    await expect(page.getByTestId('create-request')).toBeVisible();
  });

  test('legacy /onboarding/application/request goes to the creation page', async ({ page }) => {
    await loginApplicant(page);
    await page.goto('/onboarding/application/request');
    await expect(page).toHaveURL(/\/onboarding\/application\/create-onboarding-request$/);
  });

  test('creates a request, comments on it and deletes it', async ({ page }) => {
    await loginApplicant(page, USERS.applicant2);
    await page.getByTestId('create-request').click();
    await expect(page).toHaveURL(/create-onboarding-request$/);
    const org = `E2E Org ${Date.now()}`;
    await page.getByTestId('organization').fill(org);
    await page.getByTestId('contact-email').fill('contact@example.org');
    const select = page.getByTestId('participant-type');
    const options = await select.locator('option').evaluateAll((os) => os.map((o) => (o as HTMLOptionElement).value).filter(Boolean));
    test.skip(options.length === 0, 'No onboarding procedure template is configured in this stack.');
    await select.selectOption(options[0]);
    await page.getByTestId('create-submit').click();
    await expect(page).toHaveURL(/\/onboarding\/application\/onboarding-requests\/[^/]+$/);
    await expect(page.getByTestId('detail-organization')).toHaveText(org);
    await expect(page.getByTestId('detail-status')).toHaveText('IN PROGRESS');

    const hostile = '<b>not bold</b> plain text';
    await page.getByTestId('comment-input').fill(hostile);
    await page.getByTestId('comment-submit').click();
    await expect(page.getByTestId('comment-content').first()).toHaveText(hostile);

    await page.getByTestId('delete-request').click();
    await page.getByTestId('confirm-delete').getByTestId('confirm-ok').click();
    await expect(page).toHaveURL(/\/onboarding\/application\/onboarding-requests$/);
    await expect(page.getByTestId('message-success')).toBeVisible();
  });

  test('the applicant cannot open the management pages (D27)', async ({ page }) => {
    await loginApplicant(page);
    // Management pages belong to realm authority, where the applicant has no session or account:
    // the page is never shown, the authority login is started instead.
    await page.goto('/onboarding/administration/management/onboarding-procedures');
    await expect(page).toHaveURL(/\/auth\/realms\/authority\/protocol\/openid-connect\/auth/);
    await expect(page.getByTestId('template-summary')).toHaveCount(0);
  });
});

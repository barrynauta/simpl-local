import { expect, test } from '@playwright/test';
import { APPLICANT_AREA, expectNoSeriousA11yViolations, loginAt, uniqueOrg } from './support';

test.describe('applicant flows', () => {
  test('creates an onboarding request, comments on it and deletes it', async ({ page }) => {
    await loginAt(page, APPLICANT_AREA, 'applicant1');
    await expect(page.getByRole('heading', { name: 'My onboarding requests' })).toBeVisible();
    await expectNoSeriousA11yViolations(page);
    await page.goto('/onboarding/application/create-onboarding-request');
    const org = uniqueOrg();
    await page.getByLabel('Organisation name').fill(org);
    await page.getByLabel('Organisation contact email').fill('contact@e2e.test');
    const select = page.getByLabel('Participant type');
    const values = await select.locator('option:not([disabled])').all();
    test.skip(values.length === 0, 'no onboarding procedure template is configured');
    await select.selectOption({ index: 1 });
    await expectNoSeriousA11yViolations(page);
    await page.getByRole('button', { name: 'Submit' }).click();
    await expect(page.getByText('The onboarding request has been created.')).toBeVisible();
    await expect(page.getByText('IN PROGRESS').first()).toBeVisible();
    await expectNoSeriousA11yViolations(page);

    await page.getByLabel('Comment').fill('Hello from the e2e test');
    await page.getByRole('button', { name: 'Send comment' }).click();
    await expect(page.getByText('Hello from the e2e test')).toBeVisible();
    await expect(page.locator('.app-comment__author').first()).toHaveText('applicant1');

    await page.getByRole('button', { name: 'Delete', exact: true }).click();
    await expect(page.getByRole('dialog')).toContainText(`for the organisation ${org}`);
    await page.getByRole('dialog').getByRole('button', { name: /Confirm|Delete/ }).click();
    await expect(page.getByText('The onboarding request has been deleted.')).toBeVisible();
  });

  test('refuses a second request with the same organisation name', async ({ page }) => {
    await loginAt(page, '/onboarding/application/create-onboarding-request', 'applicant2');
    const org = uniqueOrg('E2E Dup');
    for (let i = 0; i < 2; i++) {
      await page.goto('/onboarding/application/create-onboarding-request');
      await page.getByLabel('Organisation name').fill(org);
      await page.getByLabel('Organisation contact email').fill('dup@e2e.test');
      await page.getByLabel('Participant type').selectOption({ index: 1 });
      await page.getByRole('button', { name: 'Submit' }).click();
      if (i === 0) {
        await expect(page.getByText('The onboarding request has been created.')).toBeVisible();
      }
    }
    await expect(page.getByRole('alert')).toContainText(
      'It is not possible to create multiple onboarding requests with the same organisation name',
    );
  });
});

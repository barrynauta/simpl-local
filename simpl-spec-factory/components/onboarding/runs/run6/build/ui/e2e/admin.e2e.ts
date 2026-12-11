import { expect, test } from '@playwright/test';
import { expectNoSeriousA11yViolations, loginAt, NOTARY_AREA, TEMPLATES_AREA } from './support';

test.describe('NOTARY and T2IAA_M pages', () => {
  test('the NOTARY list shows the Requester Email column and opens a request', async ({ page }) => {
    await loginAt(page, NOTARY_AREA, 'notary1');
    await expect(page.getByRole('heading', { name: 'Onboarding requests' })).toBeVisible();
    await expect(page.getByRole('columnheader', { name: /Requester Email/i })).toBeVisible();
    await expectNoSeriousA11yViolations(page);
    const view = page.getByRole('link', { name: 'View' }).first();
    test.skip((await view.count()) === 0, 'no onboarding request exists');
    await view.click();
    await expect(page.getByRole('tablist')).toBeVisible();
    await expectNoSeriousA11yViolations(page);
    const retry = page.getByRole('button', { name: 'Retry Failed Rules' });
    const faults = await page.locator('[data-execution-status="FAULT"]').count();
    await expect(retry).toHaveCount(faults > 0 ? 1 : 0);
  });

  test('the template pages have valid tabs and a mandatory Document Name (REG-005, REG-007)', async ({ page }) => {
    await loginAt(page, TEMPLATES_AREA, 'manager1');
    await expect(page.getByRole('tablist')).toBeVisible();
    await expectNoSeriousA11yViolations(page);
    const panel = page.locator('[role="tabpanel"]:not([hidden])');
    const details = panel.getByRole('link', { name: /View details/ });
    for (const tab of await page.getByRole('tab').all()) {
      await tab.click();
      if (await details.waitFor({ state: 'visible', timeout: 2000 }).then(() => true, () => false)) {
        break;
      }
    }
    test.skip((await details.count()) === 0, 'no onboarding procedure template exists');
    // SIMPL-4746 AC5, SIMPL-4747 AC7: each document shows its description and its MIME type value.
    await expect(panel.getByRole('columnheader', { name: 'Document Description' })).toBeVisible();
    await expect(panel.getByRole('cell', { name: /^[a-z]+\/[\w.+-]+$/ }).first()).toBeVisible();
    await details.click();
    await expect(page.getByRole('tab', { name: 'Documents' })).toHaveAttribute('aria-selected', 'true');
    await page.getByRole('button', { name: 'Edit Documents' }).click();
    const names = page.getByLabel('Document Name');
    await expect(names.first()).toBeVisible();
    const before = await names.count();
    await page.getByRole('button', { name: 'Add Documents' }).click();
    await page.getByRole('button', { name: 'User Upload' }).click();
    // Wait for the new, empty document form before touching it.
    await expect(names).toHaveCount(before + 1);
    const name = names.nth(before);
    await expect(name).toHaveValue('');
    await expect(name).toHaveAttribute('aria-required', 'true');
    await name.focus();
    await name.blur();
    await expect(page.getByText('Document Name is mandatory').first()).toBeVisible();
    await expectNoSeriousA11yViolations(page);
    await page.getByRole('button', { name: 'Cancel' }).first().click();
    await page.getByRole('tab', { name: 'Rules' }).click();
    await expectNoSeriousA11yViolations(page);
    await page.getByRole('tab', { name: 'Identity Attributes' }).click();
    await expectNoSeriousA11yViolations(page);
  });
});

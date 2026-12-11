import { expect, test } from '@playwright/test';
import { APPLICANT_AREA, loginAt, problem } from './support';

const TYPES: [string, number, string][] = [
  ['badRequest', 400, 'The request is not valid'],
  ['unauthorized', 401, 'Your session has expired'],
  ['forbidden', 403, 'You do not have permission'],
  ['notFound', 404, 'The requested resource was not found'],
  ['conflict', 409, 'The operation conflicts'],
  ['payloadTooLarge', 413, 'The file is too large'],
  ['unprocessableEntity', 422, 'The request could not be processed'],
  ['mimeTypeNotSupported', 415, 'Mime type not supported'],
  ['internalServerError', 500, 'An unexpected error occurred on the server'],
  ['serviceUnavailable', 503, 'The service is temporarily unavailable'],
  ['gatewayTimeout', 504, 'The service did not answer in time'],
];

const LIST = '**/onboardingRequests?**';

test.describe('problem types on screen', () => {
  test.beforeEach(async ({ page }) => {
    await loginAt(page, APPLICANT_AREA, 'applicant1');
  });

  for (const [type, status, text] of TYPES) {
    test(`shows the default text of ${type}`, async ({ page }) => {
      await page.route(LIST, problem(status, `urn:problem-type:simpl:${type}`));
      await page.reload();
      await expect(page.getByRole('alert')).toContainText(text);
      await expect(page.getByRole('alert')).toHaveAttribute('data-problem-type', type);
    });
  }

  test('shows the detail of a problem when there is one', async ({ page }) => {
    await page.route(LIST, problem(403, 'urn:problem-type:simpl:forbidden', 'Operation not permitted'));
    await page.reload();
    await expect(page.getByRole('alert')).toContainText('Operation not permitted');
  });

  test('handles a gateway 401 that is not problem+json', async ({ page }) => {
    await page.route(LIST, (r) => r.fulfill({ status: 401, contentType: 'text/plain', body: 'Unauthorized' }));
    await page.reload();
    await expect(page.getByRole('alert')).toContainText('Your session has expired');
  });

  test('says that the service cannot be reached when a dependency is down', async ({ page }) => {
    await page.route(LIST, (r) => r.abort('connectionrefused'));
    await page.reload();
    await expect(page.getByRole('alert')).toContainText('The service cannot be reached');
  });

  test('halts the creation when the templates cannot be loaded (REG-012)', async ({ page }) => {
    await page.route('**/onboardingProcedureTemplates', problem(503, 'urn:problem-type:simpl:serviceUnavailable'));
    await page.goto('/onboarding/application/create-onboarding-request');
    await expect(page.getByRole('alert')).toBeVisible();
    await expect(page.getByRole('button', { name: 'Submit' })).toHaveCount(0);
  });
});

import { expect, test } from '@playwright/test';
import { ONBOARDING_API, PROBLEM_STATUS, PROBLEM_TEXTS, ProblemKey, fulfilProblem, loginApplicant } from './helpers';

const LIST = '/onboarding/application/onboarding-requests';

/** Intercepts the request list call; the rest of the app talks to the live stack. */
test.describe('error handling with route interception (D4, D62)', () => {
  test.beforeEach(async ({ page }) => {
    await loginApplicant(page);
  });

  for (const key of Object.keys(PROBLEM_STATUS) as ProblemKey[]) {
    test(`${key} (${PROBLEM_STATUS[key]}) without detail shows the decided text`, async ({ page }) => {
      await page.route(ONBOARDING_API, (route) => fulfilProblem(route, key));
      await page.goto(LIST);
      await expect(page.getByTestId('message-danger')).toContainText(PROBLEM_TEXTS[key]);
    });
  }

  test('detail is shown when present', async ({ page }) => {
    await page.route(ONBOARDING_API, (route) => fulfilProblem(route, 'conflict', 'Operation not permitted'));
    await page.goto(LIST);
    await expect(page.getByTestId('message-danger')).toContainText('Operation not permitted');
  });

  test('URL form of the type is understood', async ({ page }) => {
    await page.route(ONBOARDING_API, (route) => fulfilProblem(route, 'notFound', undefined, 'url'));
    await page.goto(LIST);
    await expect(page.getByTestId('message-danger')).toContainText(PROBLEM_TEXTS.notFound);
  });

  test('an answer without body falls back to the status text', async ({ page }) => {
    await page.route(ONBOARDING_API, (route) => route.fulfill({ status: 500, headers: { 'Access-Control-Allow-Origin': '*' }, body: '' }));
    await page.goto(LIST);
    await expect(page.getByTestId('message-danger')).toContainText(PROBLEM_TEXTS.internalServerError);
  });

  test('dependency down: network error shows service unavailable, never a blank page', async ({ page }) => {
    await page.route(ONBOARDING_API, (route) => route.abort('connectionrefused'));
    await page.goto(LIST);
    await expect(page.getByTestId('message-danger')).toContainText('The service is currently unavailable. Please try again later.');
    await expect(page.getByTestId('current-user')).toBeVisible();
  });

  test('dependency down: 503 from the gateway', async ({ page }) => {
    await page.route(ONBOARDING_API, (route) =>
      route.fulfill({ status: 503, contentType: 'text/html', headers: { 'Access-Control-Allow-Origin': '*' }, body: '<html>down</html>' }),
    );
    await page.goto(LIST);
    await expect(page.getByTestId('message-danger')).toContainText(PROBLEM_TEXTS.serviceUnavailable);
  });

  test('slow response: the page stays usable and the list arrives', async ({ page }) => {
    await page.route(ONBOARDING_API, async (route) => {
      await new Promise((r) => setTimeout(r, 3000));
      await route.continue();
    });
    await page.goto(LIST);
    await expect(page.getByTestId('current-user')).toBeVisible();
    await expect(page.getByTestId('request-table').or(page.getByTestId('no-requests'))).toBeVisible({ timeout: 20_000 });
    await expect(page.getByTestId('message-danger')).toHaveCount(0);
  });
});

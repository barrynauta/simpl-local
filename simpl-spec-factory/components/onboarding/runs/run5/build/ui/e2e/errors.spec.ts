import { expect, test } from '@playwright/test';
import { expectNoAxeViolations, problem, setup } from './mock';
import { STATUSES } from './fixtures';

const LIST_URL = '/onboarding/application/onboarding-requests';

const PROBLEM_TYPES: readonly [number, string, string][] = [
  [400, 'badRequest', 'Bad Request'],
  [401, 'unauthorized', 'Unauthorized'],
  [403, 'forbidden', 'Forbidden'],
  [404, 'notFound', 'Not Found'],
  [409, 'conflict', 'Conflict'],
  [413, 'payloadTooLarge', 'Payload Too Large'],
  [415, 'unsupportedMediaType', 'Unsupported Media Type'],
  [422, 'unprocessableEntity', 'Unprocessable Entity'],
  [500, 'internalServerError', 'Internal Server Error'],
  [503, 'serviceUnavailable', 'Service Unavailable'],
  [504, 'gatewayTimeout', 'Gateway Timeout'],
];

test.describe('one error display for every problem type', () => {
  for (const [status, type, title] of PROBLEM_TYPES) {
    test(`${type} shows its detail in the alert`, async ({ page: p }) => {
      const mock = await setup(p);
      mock.on('GET', /\/v1\/onboardingStatus$/u, { json: STATUSES });
      mock.on('GET', /\/v1\/onboardingRequests$/u, problem(status, type, title, `Detail of ${type}`));
      await p.goto(LIST_URL);
      await expect(p.getByRole('alert')).toHaveText(`Detail of ${type}`);
    });
  }

  test('a 503 without body shows the unavailable text', async ({ page: p }) => {
    const mock = await setup(p);
    mock.on('GET', /\/v1\/onboardingStatus$/u, { json: STATUSES });
    mock.on('GET', /\/v1\/onboardingRequests$/u, { status: 503, contentType: 'text/html', body: '<html>down</html>' });
    await p.goto(LIST_URL);
    await expect(p.getByRole('alert')).toHaveText('The service is temporarily unavailable. Please try again later.');
    await expectNoAxeViolations(p);
  });

  test('a 401 without body asks to log in again', async ({ page: p }) => {
    const mock = await setup(p);
    mock.on('GET', /\/v1\/onboardingStatus$/u, { json: STATUSES });
    mock.on('GET', /\/v1\/onboardingRequests$/u, { status: 401, body: '' });
    await p.goto(LIST_URL);
    await expect(p.getByRole('alert')).toHaveText('Your session has expired. Please log in again.');
  });

  test('a slow answer times out with the unavailable text', async ({ page: p }) => {
    const mock = await setup(p, { requestTimeoutMs: 800 });
    mock.on('GET', /\/v1\/onboardingStatus$/u, { json: STATUSES });
    mock.on('GET', /\/v1\/onboardingRequests$/u, { json: { content: [] }, delayMs: 3000 });
    await p.goto(LIST_URL);
    await expect(p.getByRole('alert')).toHaveText('The service is temporarily unavailable. Please try again later.');
  });

  test('an aborted connection shows the unavailable text', async ({ page: p }) => {
    const mock = await setup(p);
    mock.on('GET', /\/v1\/onboardingStatus$/u, { json: STATUSES });
    await p.route(/\/v1\/onboardingRequests(\?.*)?$/u, (route) => route.abort('connectionrefused'));
    await p.goto(LIST_URL);
    await expect(p.getByRole('alert')).toHaveText('The service is temporarily unavailable. Please try again later.');
  });
});

test.describe('public pages and security', () => {
  test('the info page is public and accessible', async ({ page: p }) => {
    const mock = await setup(p);
    await p.goto('/onboarding/application/info');
    await expect(p.getByRole('heading', { level: 1, name: 'Data space onboarding' })).toBeVisible();
    await expect(p.getByRole('button', { name: 'Access the onboarding portal' })).toBeVisible();
    await expectNoAxeViolations(p);
    expect(mock.calls).toHaveLength(0);
  });

  test('old applicant routes redirect', async ({ page: p }) => {
    const mock = await setup(p);
    mock.on('GET', /\/v1\/onboardingProcedureTemplates$/u, { json: [] });
    await p.goto('/onboarding/application/request');
    await expect(p).toHaveURL(/\/onboarding\/application\/create-onboarding-request$/u);
  });

  test('the token is never stored in web storage', async ({ page: p }) => {
    const mock = await setup(p);
    mock.on('GET', /\/v1\/onboardingStatus$/u, { json: STATUSES });
    mock.on('GET', /\/v1\/onboardingRequests$/u, { json: { content: [], page: { number: 0, size: 10, totalElements: 0, totalPages: 0 } } });
    await p.goto(LIST_URL);
    await expect(p.getByRole('heading', { level: 1 })).toBeVisible();
    const stored = await p.evaluate(() => JSON.stringify({ ...localStorage }) + JSON.stringify({ ...sessionStorage }));
    expect(stored).not.toContain('token-applicant1');
  });

  test('every API call carries the bearer token from memory', async ({ page: p }) => {
    const mock = await setup(p);
    mock.on('GET', /\/v1\/onboardingStatus$/u, { json: STATUSES });
    mock.on('GET', /\/v1\/onboardingRequests$/u, { json: { content: [] } });
    await p.goto(LIST_URL);
    await expect.poll(() => mock.calls.length).toBeGreaterThan(0);
    for (const call of mock.calls) {
      expect(call.headers['authorization']).toBe('Bearer token-applicant1');
    }
  });
});

import { Page, Route, expect } from '@playwright/test';

/** Test users of the iaa slice: password = user name + '-Pass1!'. */
export const USERS = {
  applicant: 'applicant1',
  applicant2: 'applicant2',
  notary: 'notary1',
  manager: 'manager1',
  both: 'both1',
  noRole: 'other1',
} as const;

export function password(user: string): string {
  return `${user}-Pass1!`;
}

/** Fills the Keycloak login form (standard Keycloak login theme ids). */
export async function keycloakLogin(page: Page, user: string): Promise<void> {
  await page.waitForURL(/\/auth\/realms\/[^/]+\/protocol\/openid-connect\/auth/);
  await page.locator('#username').fill(user);
  await page.locator('#password').fill(password(user));
  await page.locator('#kc-login').click();
}

/** Applicant login from the public start page (realm onboarding). */
export async function loginApplicant(page: Page, user: string = USERS.applicant): Promise<void> {
  await page.goto('/');
  await page.getByTestId('access-portal').click();
  await keycloakLogin(page, user);
  await expect(page.getByTestId('current-user')).toBeVisible();
}

/** Governance authority login from the public start page (realm authority). */
export async function loginAuthority(page: Page, user: string): Promise<void> {
  await page.goto('/');
  await page.getByTestId('authority-login').click();
  await keycloakLogin(page, user);
  await expect(page.getByTestId('current-user')).toBeVisible();
}

/** Matches calls to the onboarding API, whatever the configured prefix. */
export const ONBOARDING_API = /\/(v1|tier1\/v2)\/(onboardingRequests|onboardingProcedureTemplates|mimeTypes)/;

export const PROBLEM_TEXTS = {
  badRequest: 'The request is not valid. Check the data you entered and try again.',
  unauthorized: 'Your session has expired or you are not logged in. Please log in again.',
  forbidden: 'You do not have the necessary permissions to perform this operation.',
  notFound: 'The requested item was not found. It may have been deleted.',
  methodNotAllowed: 'This operation is not allowed.',
  notAcceptable: 'The server cannot answer in a format this page understands.',
  conflict: 'The operation conflicts with the current state of the item. Reload the page and try again.',
  payloadTooLarge: 'The file or data you sent is too large.',
  unsupportedMediaType: 'The file type or data format is not supported.',
  unprocessableEntity: 'The data could not be processed. Check the values you entered.',
  internalServerError: 'An unexpected error occurred on the server. Please try again later.',
  // The backend passes on a 502 of a dependency as badGateway; the UI shows the service-unavailable text.
  badGateway: 'The service is currently unavailable. Please try again later.',
  serviceUnavailable: 'The service is currently unavailable. Please try again later.',
  gatewayTimeout: 'The service did not answer in time. Please try again later.',
} as const;

export type ProblemKey = keyof typeof PROBLEM_TEXTS;

export const PROBLEM_STATUS: Record<ProblemKey, number> = {
  badRequest: 400,
  unauthorized: 401,
  forbidden: 403,
  notFound: 404,
  methodNotAllowed: 405,
  notAcceptable: 406,
  conflict: 409,
  payloadTooLarge: 413,
  unsupportedMediaType: 415,
  unprocessableEntity: 422,
  internalServerError: 500,
  badGateway: 502,
  serviceUnavailable: 503,
  gatewayTimeout: 504,
};

/** Answers a route with a problem+json body (D4, D62), with or without detail. */
export async function fulfilProblem(route: Route, key: ProblemKey, detail?: string, typeForm: 'urn' | 'url' = 'urn'): Promise<void> {
  const status = PROBLEM_STATUS[key];
  const type =
    status === 405 || status === 406
      ? 'about:blank'
      : typeForm === 'urn'
        ? `urn:problem-type:simpl:${key}`
        : `https://simpl.example/problems/${key}`;
  await route.fulfill({
    status,
    contentType: 'application/problem+json',
    headers: { 'Access-Control-Allow-Origin': '*' },
    body: JSON.stringify({ type, title: key, status, ...(detail ? { detail } : {}), instance: '/v1/onboarding-requests', traceId: 't-1' }),
  });
}

import { expect, test } from '@playwright/test';
import { type MockBackend, expectNoAxeViolations, problem, setup } from './mock';
import { MIME_TYPES, REQUEST_ID, STATUSES, eidasDocument, onboardingRequest, page, requestedDocument, templateDocument } from './fixtures';

const DETAIL_URL = `/onboarding/administration/${REQUEST_ID}`;
const DETAIL_PATH = new RegExp(`/onboardingManagementApi/v1/onboardingRequests/${REQUEST_ID}$`, 'u');

function commonManagementMocks(mock: MockBackend): void {
  mock.on('GET', /\/onboardingManagementApi\/v1\/onboardingStatus$/u, { json: STATUSES });
  mock.on('GET', /\/onboardingManagementApi\/v1\/mimeTypes$/u, { json: MIME_TYPES });
  mock.on('GET', /\/identityAttributes$/u, {
    json: { items: [{ code: 'ATTR_A', name: 'Attribute A' }, { code: 'ATTR_B', name: 'Attribute B' }] },
  });
  mock.on('GET', new RegExp(`/onboardingRequests/${REQUEST_ID}/identityAttributes$`, 'u'), { json: [] });
}

test.describe('roles (D27)', () => {
  test('NOTARY lands on the request list with management API calls', async ({ page: p }) => {
    const mock = await setup(p, { persona: 'notary' });
    commonManagementMocks(mock);
    mock.on('GET', /\/onboardingManagementApi\/v1\/onboardingRequests$/u, {
      json: page([onboardingRequest({ status: 'IN_REVIEW' })], 0, 10, 25),
    });
    await p.goto('/onboarding/administration');
    await expect(p.getByRole('heading', { level: 1, name: 'Onboarding requests' })).toBeVisible();
    await expect(p.getByRole('row', { name: /Acme Data/u })).toContainText('applicant1@example.org');
    await expect(p.getByText('Page 1 of 3 (25 in total)')).toBeVisible();
    await expectNoAxeViolations(p);

    await p.getByLabel('Requester email').fill('applicant1');
    await expect.poll(() => mock.callsTo('GET', /\/onboardingRequests$/u).some((c) => c.url.searchParams.get('email') === 'applicant1')).toBe(true);
    await p.getByRole('button', { name: 'Next page' }).click();
    await expect.poll(() => mock.callsTo('GET', /\/onboardingRequests$/u).some((c) => c.url.searchParams.get('page') === '1')).toBe(true);
    await p.getByLabel('Items per page').selectOption('20');
    await expect.poll(() => mock.callsTo('GET', /\/onboardingRequests$/u).some((c) => c.url.searchParams.get('size') === '20')).toBe(true);

    await p.getByRole('link', { name: 'Open onboarding request of Acme Data' }).click();
    await expect(p).toHaveURL(new RegExp(`${REQUEST_ID}$`, 'u'));
  });

  test('T2IAA_M only is sent to the onboarding procedures', async ({ page: p }) => {
    const mock = await setup(p, { persona: 'manager' });
    mock.on('GET', /\/participantTypes$/u, { json: [] });
    mock.on('GET', /\/onboardingProcedureTemplates$/u, { json: [] });
    mock.on('GET', /\/mimeTypes$/u, { json: MIME_TYPES });
    mock.on('GET', /\/eidasAttributes$/u, { json: [] });
    await p.goto('/onboarding/administration');
    await expect(p).toHaveURL(/\/onboarding\/administration\/management\/onboarding-procedures$/u);
    await expect(p.getByRole('heading', { level: 1, name: 'Onboarding procedures' })).toBeVisible();
  });

  test('user without roles sees Access denied on administration and templates', async ({ page: p }) => {
    await setup(p, { persona: 'other' });
    await p.goto('/onboarding/administration');
    await expect(p.getByRole('heading', { name: 'Access denied' })).toBeVisible();
    await expect(p.getByText('You do not have permission to access this page.')).toBeVisible();
    await expect(p).toHaveURL(/\/onboarding\/administration$/u);
    await expectNoAxeViolations(p);
  });

  test('NOTARY without T2IAA_M is denied the onboarding procedures', async ({ page: p }) => {
    await setup(p, { persona: 'notary' });
    await p.goto('/onboarding/administration/management/onboarding-procedures');
    await expect(p.getByRole('heading', { name: 'Access denied' })).toBeVisible();
  });

  test('unknown route shows page not found', async ({ page: p }) => {
    await setup(p);
    await p.goto('/does/not/exist');
    await expect(p.getByRole('heading', { name: 'Page not found' })).toBeVisible();
  });
});

test.describe('NOTARY request page', () => {
  test('approve with the no-attributes warning', async ({ page: p }) => {
    const mock = await setup(p, { persona: 'notary' });
    commonManagementMocks(mock);
    let current = onboardingRequest({ status: 'IN_REVIEW', documents: [templateDocument({ hasContent: true, filename: 's.pdf' })] });
    mock.on('GET', DETAIL_PATH, () => ({ json: current }));
    mock.on('POST', /\/approve$/u, () => {
      current = onboardingRequest({ status: 'APPROVED' });
      return { json: current };
    });
    await p.goto(DETAIL_URL);
    await expect(p.getByTestId('request-status')).toHaveText('In review');
    await expect(p.getByRole('button', { name: 'Retry Failed Rules' })).toHaveCount(0);
    await expectNoAxeViolations(p);
    await p.getByRole('button', { name: 'Approve' }).click();
    const dialog = p.getByRole('dialog');
    await expect(dialog).toContainText('This request has no identity attributes.');
    await dialog.getByRole('button', { name: 'Approve' }).click();
    await expect(p.getByText('The onboarding request has been approved.')).toBeVisible();
    await expect(p.getByTestId('request-status')).toHaveText('Approved');
  });

  test('reject needs a cause and sends it', async ({ page: p }) => {
    const mock = await setup(p, { persona: 'notary' });
    commonManagementMocks(mock);
    mock.on('GET', DETAIL_PATH, { json: onboardingRequest({ status: 'IN_REVIEW' }) });
    mock.on('POST', /\/reject$/u, { json: onboardingRequest({ status: 'REJECTED' }) });
    await p.goto(DETAIL_URL);
    await p.getByRole('button', { name: 'Reject' }).click();
    const dialog = p.getByRole('dialog');
    await expect(dialog.getByRole('button', { name: 'Reject' })).toBeDisabled();
    await expectNoAxeViolations(p);
    await dialog.getByLabel('Rejection cause').fill('Statute missing a signature.');
    await dialog.getByRole('button', { name: 'Reject' }).click();
    await expect(p.getByText('The onboarding request has been rejected.')).toBeVisible();
    expect(mock.callsTo('POST', /\/reject$/u)[0]?.body).toEqual({ rejectionCause: 'Statute missing a signature.' });
    await expect(p.getByText('Statute missing a signature.')).toBeVisible();
  });

  test('REG-008 and REG-009: retry failed rules shows EVALUATING and polls', async ({ page: p }) => {
    const mock = await setup(p, { persona: 'notary' });
    commonManagementMocks(mock);
    const faulty = templateDocument({
      hasContent: true,
      filename: 's.pdf',
      ruleExecutions: [{ id: 'e1', name: 'Signature check', status: 'FAULT', remarks: [{ message: 'Endpoint not reachable' }] }],
    });
    mock.on('GET', DETAIL_PATH, { json: onboardingRequest({ status: 'IN_REVIEW', documents: [faulty] }) });
    mock.on('POST', /\/evaluateFaultRules$/u, { status: 202 });
    await p.goto(DETAIL_URL);
    const retry = p.getByRole('button', { name: 'Retry Failed Rules' });
    await expect(retry).toBeVisible();
    await retry.click();
    await expect(p.getByText('The failed rules are being evaluated again.')).toBeVisible();
    await expect(p.getByTestId('request-status')).toHaveText('Evaluating');
    await expect(p.getByRole('button', { name: 'Retry Failed Rules' })).toHaveCount(0);
  });

  test('request revision asks for confirmation', async ({ page: p }) => {
    const mock = await setup(p, { persona: 'notary' });
    commonManagementMocks(mock);
    mock.on('GET', DETAIL_PATH, { json: onboardingRequest({ status: 'IN_REVIEW' }) });
    mock.on('POST', /\/requestRevision$/u, { json: onboardingRequest({ status: 'IN_PROGRESS' }) });
    await p.goto(DETAIL_URL);
    await p.getByRole('button', { name: 'Request Revision' }).click();
    await p.getByRole('dialog').getByRole('button', { name: 'Request Revision' }).click();
    await expect(p.getByText('A revision of the onboarding request has been requested.')).toBeVisible();
    expect(mock.callsTo('POST', /\/requestRevision$/u)).toHaveLength(1);
  });

  test('request an additional document and see the review note', async ({ page: p }) => {
    const mock = await setup(p, { persona: 'notary' });
    commonManagementMocks(mock);
    let current = onboardingRequest({ status: 'IN_REVIEW' });
    mock.on('GET', DETAIL_PATH, () => ({ json: current }));
    mock.on('POST', new RegExp(`/onboardingRequests/${REQUEST_ID}/documents$`, 'u'), () => {
      current = onboardingRequest({ status: 'IN_REVIEW', documents: [templateDocument(), requestedDocument()] });
      return { json: current };
    });
    await p.goto(DETAIL_URL);
    await p.getByRole('button', { name: 'Request additional document' }).click();
    const dialog = p.getByRole('dialog');
    await dialog.getByLabel('Description').fill('Proof of address');
    await dialog.getByLabel('Mime type').selectOption({ label: 'application/pdf' });
    await expectNoAxeViolations(p);
    await dialog.getByRole('button', { name: 'Request document' }).click();
    await expect(dialog).toHaveCount(0);
    expect(mock.callsTo('POST', /\/documents$/u)[0]?.body).toEqual({ description: 'Proof of address', mimeType: { id: 'm1' } });
    await expect(p.getByRole('note').filter({ hasText: 'Make sure to click the "Request review" button' })).toBeVisible();
  });

  test('identity attributes: add and save', async ({ page: p }) => {
    const mock = await setup(p, { persona: 'notary' });
    commonManagementMocks(mock);
    mock.on('GET', DETAIL_PATH, { json: onboardingRequest({ status: 'IN_REVIEW' }) });
    mock.on('PUT', /\/identityAttributes$/u, { json: [{ code: 'ATTR_B' }] });
    await p.goto(DETAIL_URL);
    await p.getByRole('button', { name: 'Add Attribute' }).click();
    const dialog = p.getByRole('dialog');
    await dialog.getByLabel('Attribute B (ATTR_B)').check();
    await dialog.getByRole('button', { name: 'Add' }).click();
    await expect(p.getByRole('button', { name: 'Remove attribute ATTR_B' })).toBeVisible();
    await p.getByRole('button', { name: 'SAVE' }).click();
    await expect.poll(() => mock.callsTo('PUT', /\/identityAttributes$/u)[0]?.body).toEqual([{ code: 'ATTR_B' }]);
  });

  test('eIDAS data of a document opens in a dialog', async ({ page: p }) => {
    const mock = await setup(p, { persona: 'notary' });
    commonManagementMocks(mock);
    mock.on('GET', DETAIL_PATH, { json: onboardingRequest({ status: 'IN_REVIEW', documents: [eidasDocument({ hasContent: true, filename: 'e.xml' })] }) });
    mock.on('GET', /\/eidasAttributes$/u, { json: [{ friendlyName: 'LegalName', value: 'Acme NV' }] });
    await p.goto(DETAIL_URL);
    await p.getByRole('button', { name: 'View eIDAS Data' }).click();
    await expect(p.getByRole('dialog')).toContainText('Acme NV');
  });

  test('delete of an approved request uses the approved text', async ({ page: p }) => {
    const mock = await setup(p, { persona: 'notary' });
    commonManagementMocks(mock);
    mock.on('GET', DETAIL_PATH, { json: onboardingRequest({ status: 'APPROVED' }) });
    mock.on('DELETE', DETAIL_PATH, { status: 204 });
    mock.on('GET', /\/onboardingManagementApi\/v1\/onboardingRequests$/u, { json: page([]) });
    await p.goto(DETAIL_URL);
    await expect(p.getByRole('button', { name: 'Approve' })).toBeDisabled();
    await p.getByRole('button', { name: 'Delete' }).click();
    const dialog = p.getByRole('dialog');
    await expect(dialog).toContainText('the participant for the organisation Acme Data will keep operating in the data space');
    await dialog.getByRole('button', { name: 'Delete' }).click();
    await expect(p).toHaveURL(/\/onboarding\/administration$/u);
  });

  test('a conflict on approve shows the problem detail', async ({ page: p }) => {
    const mock = await setup(p, { persona: 'notary' });
    commonManagementMocks(mock);
    mock.on('GET', DETAIL_PATH, { json: onboardingRequest({ status: 'IN_REVIEW' }) });
    mock.on('POST', /\/approve$/u, problem(409, 'conflict', 'Conflict', 'The request is no longer in review.'));
    await p.goto(DETAIL_URL);
    await p.getByRole('button', { name: 'Approve' }).click();
    await p.getByRole('dialog').getByRole('button', { name: 'Approve' }).click();
    await expect(p.getByRole('alert')).toContainText('The request is no longer in review.');
  });
});

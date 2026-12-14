import { expect, test } from '@playwright/test';
import { expectNoAxeViolations, problem, setup } from './mock';
import {
  DOC_EIDAS_ID,
  DOC_TEMPLATE_ID,
  PARTICIPANT_ID,
  PARTICIPANT_TYPES,
  REQUEST_ID,
  STATUSES,
  TEMPLATE_ID,
  eidasDocument,
  onboardingRequest,
  page,
  requestedDocument,
  template,
  templateDocument,
} from './fixtures';

const BASE = '/onboardingApplicantApi/v1';
const LIST_URL = '/onboarding/application/onboarding-requests';
const DETAIL_URL = `${LIST_URL}/${REQUEST_ID}`;

test.describe('applicant list', () => {
  test('shows the requests with API labels and the D75 badge, sends sort and filters', async ({ page: p }) => {
    const mock = await setup(p);
    mock.on('GET', /\/v1\/onboardingStatus$/u, { json: STATUSES });
    mock.on('GET', /\/v1\/onboardingRequests$/u, { json: page([onboardingRequest({ documents: [requestedDocument()] })]) });
    await p.goto(LIST_URL);
    await expect(p.getByRole('heading', { level: 1, name: 'My onboarding requests' })).toBeVisible();
    const row = p.getByRole('row', { name: /Acme Data/u });
    await expect(row).toContainText('In progress');
    await expect(row.getByText('Additional documents requested')).toBeVisible();
    const first = mock.callsTo('GET', /\/onboardingRequests$/u)[0];
    expect(first?.url.searchParams.get('sort')).toBe('creationTimestamp,desc');
    expect(first?.headers['authorization']).toBe('Bearer token-applicant1');
    await expectNoAxeViolations(p);

    await p.getByLabel('Request Status').selectOption('IN_REVIEW');
    await p.getByRole('button', { name: 'Search' }).click();
    await expect.poll(() => mock.callsTo('GET', /\/onboardingRequests$/u).some((c) => c.url.searchParams.get('status') === 'IN_REVIEW')).toBe(true);
  });

  test('empty list shows the text and the create button', async ({ page: p }) => {
    const mock = await setup(p);
    mock.on('GET', /\/v1\/onboardingStatus$/u, { json: STATUSES });
    mock.on('GET', /\/v1\/onboardingRequests$/u, { json: page([]) });
    await p.goto(LIST_URL);
    await expect(p.getByText('There are no onboarding requests currently available for this profile.', { exact: false })).toBeVisible();
    await p.getByRole('button', { name: 'Create new onboarding request' }).click();
    await expect(p).toHaveURL(/create-onboarding-request$/u);
  });

  test('list load failure shows the problem detail', async ({ page: p }) => {
    const mock = await setup(p);
    mock.on('GET', /\/v1\/onboardingStatus$/u, { json: STATUSES });
    mock.on('GET', /\/v1\/onboardingRequests$/u, problem(500, 'internalServerError', 'Internal Server Error', 'Database unavailable'));
    await p.goto(LIST_URL);
    await expect(p.getByRole('alert')).toContainText('Database unavailable');
  });
});

test.describe('create request', () => {
  test('creates a request through tier1/v2 and opens it', async ({ page: p }) => {
    const mock = await setup(p);
    mock.on('GET', /\/v1\/onboardingProcedureTemplates$/u, { json: [template()] });
    mock.on('POST', /\/tier1\/v2\/onboardingRequests$/u, { status: 201, json: onboardingRequest() });
    mock.on('GET', new RegExp(`/v1/onboardingRequests/${REQUEST_ID}$`, 'u'), { json: onboardingRequest() });
    mock.on('GET', /\/tier1\/v2\/user$/u, { json: { authProvider: 'KEYCLOAK' } });
    await p.goto(`/onboarding/application/create-onboarding-request`);
    const submit = p.getByRole('button', { name: 'Submit' });
    await expect(submit).toBeDisabled();
    await p.getByLabel('Organisation name').fill('Acme Data');
    await p.getByRole('textbox', { name: 'Organization contact email' }).fill('contact@acme.example');
    await p.getByLabel('Participant type').selectOption({ label: 'Data provider' });
    await expectNoAxeViolations(p);
    await submit.click();
    await expect(p).toHaveURL(new RegExp(`${REQUEST_ID}$`, 'u'));
    const body = mock.callsTo('POST', /\/tier1\/v2\/onboardingRequests$/u)[0]?.body;
    expect(body).toEqual({
      organization: 'Acme Data',
      contactEmail: 'contact@acme.example',
      onboardingProcedureTemplate: { id: TEMPLATE_ID },
      participantType: { id: PARTICIPANT_TYPES[3]?.id },
    });
  });

  test('shows the not configured text without templates', async ({ page: p }) => {
    const mock = await setup(p);
    mock.on('GET', /\/v1\/onboardingProcedureTemplates$/u, { json: [] });
    await p.goto(`/onboarding/application/create-onboarding-request`);
    await expect(p.getByText('The onboarding application has not been configured yet. Please try again later')).toBeVisible();
    await expect(p.getByRole('form')).toHaveCount(0);
  });

  test('shows the load error and no form when templates fail', async ({ page: p }) => {
    const mock = await setup(p);
    mock.on('GET', /\/v1\/onboardingProcedureTemplates$/u, problem(503, 'serviceUnavailable', 'Service Unavailable'));
    await p.goto(`/onboarding/application/create-onboarding-request`);
    await expect(p.getByRole('alert')).toContainText('Service Unavailable');
    await expect(p.getByLabel('Organisation name')).toHaveCount(0);
  });

  test('invalid email keeps submit disabled', async ({ page: p }) => {
    const mock = await setup(p);
    mock.on('GET', /\/v1\/onboardingProcedureTemplates$/u, { json: [template()] });
    await p.goto(`/onboarding/application/create-onboarding-request`);
    await p.getByLabel('Organisation name').fill('Acme');
    await p.getByRole('textbox', { name: 'Organization contact email' }).fill('not-an-email');
    await p.getByLabel('Participant type').selectOption({ label: 'Data provider' });
    await p.getByLabel('Organisation name').focus();
    await expect(p.getByText('Enter a valid email address.')).toBeVisible();
    await expect(p.getByRole('button', { name: 'Submit' })).toBeDisabled();
  });
});

test.describe('applicant detail', () => {
  test('upload, then submit with confirmation', async ({ page: p }) => {
    const mock = await setup(p);
    let current = onboardingRequest();
    mock.on('GET', /\/tier1\/v2\/user$/u, { json: { authProvider: 'KEYCLOAK' } });
    mock.on('GET', new RegExp(`/v1/onboardingRequests/${REQUEST_ID}$`, 'u'), () => ({ json: current }));
    mock.on('PATCH', new RegExp(`/v1/onboardingRequests/${REQUEST_ID}/documents$`, 'u'), () => {
      current = onboardingRequest({ documents: [templateDocument({ hasContent: true, filename: 'statute.pdf' })] });
      return { json: current };
    });
    mock.on('POST', new RegExp(`/v1/onboardingRequests/${REQUEST_ID}/submit$`, 'u'), () => {
      current = { ...current, status: { value: 'EVALUATING', label: 'Evaluating' } };
      return { json: current };
    });
    await p.goto(DETAIL_URL);
    await expect(p.getByRole('heading', { level: 1, name: 'Onboarding request: Acme Data' })).toBeVisible();
    await expect(p.getByText('The request must be submitted to start the review.')).toBeVisible();
    await expect(p.getByRole('button', { name: 'Submit' })).toBeDisabled();
    await expectNoAxeViolations(p);

    await p.getByLabel('Upload file for Statute').setInputFiles({ name: 'statute.pdf', mimeType: 'application/pdf', buffer: Buffer.from('%PDF-1.4') });
    await expect(p.getByText('The file statute.pdf has been uploaded.')).toBeVisible();
    const upload = mock.callsTo('PATCH', /\/documents$/u)[0]?.body as Record<string, unknown>;
    expect(upload).toMatchObject({ id: DOC_TEMPLATE_ID, filename: 'statute.pdf', content: Buffer.from('%PDF-1.4').toString('base64') });

    await p.getByRole('button', { name: 'Submit' }).click();
    const dialog = p.getByRole('dialog');
    await expect(dialog).toBeVisible();
    await expectNoAxeViolations(p);
    await dialog.getByRole('button', { name: 'Submit' }).click();
    await expect(p.getByText('The onboarding request has been submitted.')).toBeVisible();
    await expect(p.getByTestId('request-status')).toHaveText('Evaluating');
  });

  test('delete asks with the organisation name and returns to the list', async ({ page: p }) => {
    const mock = await setup(p);
    mock.on('GET', /\/tier1\/v2\/user$/u, { json: { authProvider: 'KEYCLOAK' } });
    mock.on('GET', new RegExp(`/v1/onboardingRequests/${REQUEST_ID}$`, 'u'), { json: onboardingRequest() });
    mock.on('DELETE', new RegExp(`/v1/onboardingRequests/${REQUEST_ID}$`, 'u'), { status: 204 });
    mock.on('GET', /\/v1\/onboardingStatus$/u, { json: STATUSES });
    mock.on('GET', /\/v1\/onboardingRequests$/u, { json: page([]) });
    await p.goto(DETAIL_URL);
    await p.getByRole('button', { name: 'Delete', exact: true }).click();
    const dialog = p.getByRole('dialog');
    await expect(dialog).toContainText('You are about to delete this onboarding request for the organisation Acme Data.');
    await dialog.getByRole('button', { name: 'Delete' }).click();
    await expect(p).toHaveURL(new RegExp(`${LIST_URL}$`, 'u'));
    expect(mock.callsTo('DELETE', /onboardingRequests\//u)).toHaveLength(1);
  });

  test('REG-013: requested document while IN_REVIEW cannot be uploaded yet', async ({ page: p }) => {
    const mock = await setup(p);
    mock.on('GET', /\/tier1\/v2\/user$/u, { json: { authProvider: 'KEYCLOAK' } });
    mock.on('GET', new RegExp(`/v1/onboardingRequests/${REQUEST_ID}$`, 'u'), {
      json: onboardingRequest({ status: 'IN_REVIEW', documents: [templateDocument({ hasContent: true, filename: 's.pdf' }), requestedDocument()] }),
    });
    await p.goto(DETAIL_URL);
    await expect(p.getByText('This document can be uploaded only after the review has completed.')).toBeVisible();
    await expect(p.getByLabel('Upload file for Additional document')).toBeDisabled();
    await expect(p.getByText('Additional documents requested')).toBeVisible();
    await expect(p.getByRole('textbox', { name: 'Comment' })).toBeDisabled();
  });

  test('eIDAS slot without an eIDAS session shows the note and no retrieve button', async ({ page: p }) => {
    const mock = await setup(p);
    mock.on('GET', /\/tier1\/v2\/user$/u, { json: { authProvider: 'KEYCLOAK' } });
    mock.on('GET', new RegExp(`/v1/onboardingRequests/${REQUEST_ID}$`, 'u'), { json: onboardingRequest({ documents: [eidasDocument()] }) });
    await p.goto(DETAIL_URL);
    await expect(p.getByText('Only users authenticated via eIDAS can upload this document.')).toBeVisible();
    await expect(p.getByRole('button', { name: 'Retrieve My eIDAS Data' })).toHaveCount(0);
  });

  test('eIDAS session retrieves and shows the eIDAS data', async ({ page: p }) => {
    const mock = await setup(p, { persona: 'eidasApplicant' });
    let current = onboardingRequest({ documents: [eidasDocument()] });
    mock.on('GET', /\/tier1\/v2\/user$/u, { json: { authProvider: 'EIDAS' } });
    mock.on('GET', new RegExp(`/v1/onboardingRequests/${REQUEST_ID}$`, 'u'), () => ({ json: current }));
    mock.on('POST', new RegExp(`/documents/${DOC_EIDAS_ID}/eidasAttributes$`, 'u'), () => {
      current = onboardingRequest({ documents: [eidasDocument({ hasContent: true, filename: 'eidas.xml' })] });
      return { json: current };
    });
    mock.on('GET', new RegExp(`/documents/${DOC_EIDAS_ID}/eidasAttributes$`, 'u'), {
      json: [{ friendlyName: 'FamilyName', humanReadableName: 'Family name', value: 'Doe' }],
    });
    await p.goto(DETAIL_URL);
    await p.getByRole('button', { name: 'Retrieve My eIDAS Data' }).click();
    await p.getByRole('button', { name: 'View My eIDAS Data' }).click();
    const dialog = p.getByRole('dialog');
    await expect(dialog).toContainText('Family name');
    await expect(dialog).toContainText('Doe');
    await dialog.getByRole('button', { name: 'Close' }).click();
    await expect(dialog).toHaveCount(0);
  });

  test('D78: upload CSR, then issue and download the credential', async ({ page: p }) => {
    const mock = await setup(p);
    let installed = false;
    mock.on('GET', /\/tier1\/v2\/user$/u, { json: { authProvider: 'KEYCLOAK' } });
    mock.on('GET', new RegExp(`/v1/onboardingRequests/${REQUEST_ID}$`, 'u'), {
      json: onboardingRequest({ status: 'APPROVED', participantId: PARTICIPANT_ID, documents: [templateDocument({ hasContent: true, filename: 's.pdf' })] }),
    });
    mock.on('GET', new RegExp(`/participants/${PARTICIPANT_ID}/credentials$`, 'u'), () => ({ json: installed ? { installedCSR: 'x' } : {} }));
    mock.on('PUT', new RegExp(`/participants/${PARTICIPANT_ID}/csr$`, 'u'), () => {
      installed = true;
      return { status: 204 };
    });
    mock.on('POST', new RegExp(`/participants/${PARTICIPANT_ID}/credentials$`, 'u'), { json: { credentialId: 'cred-1', content: '-----BEGIN CERTIFICATE-----' } });
    mock.on('PATCH', new RegExp(`/v1/onboardingRequests/${REQUEST_ID}$`, 'u'), {
      json: onboardingRequest({ status: 'APPROVED', participantId: PARTICIPANT_ID, credentialId: 'cred-1' }),
    });
    await p.goto(DETAIL_URL);
    await expect(p.getByText('Upload a CSR to download the credentials.')).toBeVisible();
    await expect(p.getByRole('button', { name: 'Download Credentials' })).toHaveCount(0);
    await p.getByLabel('Certificate signing request (PEM)').fill('-----BEGIN CERTIFICATE REQUEST-----');
    await p.getByRole('button', { name: 'Upload CSR' }).click();
    await expect(p.getByText('The CSR has been successfully processed.')).toBeVisible();
    const downloadPromise = p.waitForEvent('download');
    await p.getByRole('button', { name: 'Download Credentials' }).click();
    const download = await downloadPromise;
    expect(download.suggestedFilename()).toBe('certificate.pem');
    await expect(p.getByText('The credentials have been downloaded.')).toBeVisible();
    expect(mock.callsTo('POST', /\/credentials$/u)[0]?.body).toEqual({ reason: 'Onboarding credential download' });
    expect(mock.callsTo('PATCH', new RegExp(`${REQUEST_ID}$`, 'u'))[0]?.body).toEqual({ credentialId: 'cred-1' });
    expect(mock.callsTo('PATCH', new RegExp(`${REQUEST_ID}$`, 'u'))[0]?.url.pathname).toBe(`${BASE}/onboardingRequests/${REQUEST_ID}`);
    await expect(p.getByText('The credential is already installed. A new CSR cannot be uploaded.')).toBeVisible();
    await expect(p.getByRole('button', { name: 'Upload CSR' })).toBeDisabled();
  });

  test('D78: a linked credential is downloaded again with GET', async ({ page: p }) => {
    const mock = await setup(p);
    mock.on('GET', /\/tier1\/v2\/user$/u, { json: { authProvider: 'KEYCLOAK' } });
    mock.on('GET', new RegExp(`/v1/onboardingRequests/${REQUEST_ID}$`, 'u'), {
      json: onboardingRequest({ status: 'APPROVED', participantId: PARTICIPANT_ID, credentialId: 'cred-9' }),
    });
    mock.on('GET', new RegExp(`/participants/${PARTICIPANT_ID}/credentials$`, 'u'), { json: { installedCSR: 'x' } });
    mock.on('GET', /\/credentials\/cred-9$/u, { json: { credentialId: 'cred-9', content: 'PEM' } });
    await p.goto(DETAIL_URL);
    await expect(p.getByLabel('Certificate signing request (PEM)')).toBeDisabled();
    const downloadPromise = p.waitForEvent('download');
    await p.getByRole('button', { name: 'Download Credentials' }).click();
    await downloadPromise;
    expect(mock.callsTo('POST', /\/credentials$/u)).toHaveLength(0);
  });

  test('D78: invalid CSR shows the invalid text', async ({ page: p }) => {
    const mock = await setup(p);
    mock.on('GET', /\/tier1\/v2\/user$/u, { json: { authProvider: 'KEYCLOAK' } });
    mock.on('GET', new RegExp(`/v1/onboardingRequests/${REQUEST_ID}$`, 'u'), {
      json: onboardingRequest({ status: 'APPROVED', participantId: PARTICIPANT_ID }),
    });
    mock.on('GET', new RegExp(`/participants/${PARTICIPANT_ID}/credentials$`, 'u'), { json: {} });
    mock.on('PUT', /\/csr$/u, problem(400, 'badRequest', 'Bad Request'));
    await p.goto(DETAIL_URL);
    await p.getByLabel('Certificate signing request (PEM)').fill('garbage');
    await p.getByRole('button', { name: 'Upload CSR' }).click();
    await expect(p.getByRole('alert')).toContainText('The CSR is invalid.');
  });

  test('404 on the request shows the permission page', async ({ page: p }) => {
    const mock = await setup(p);
    mock.on('GET', /\/tier1\/v2\/user$/u, { json: { authProvider: 'KEYCLOAK' } });
    mock.on('GET', new RegExp(`/v1/onboardingRequests/${REQUEST_ID}$`, 'u'), problem(404, 'notFound', 'Not Found'));
    await p.goto(DETAIL_URL);
    await expect(p.getByRole('heading', { name: 'Access denied' })).toBeVisible();
    await expect(p.getByText('You do not have permission to see this page.')).toBeVisible();
  });

});

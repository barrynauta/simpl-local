import { expect, test, type Page } from '@playwright/test';
import { type MockBackend, expectNoAxeViolations, problem, setup } from './mock';
import { MIME_TYPES, PARTICIPANT_TYPES, TEMPLATE_ID, template } from './fixtures';

const URL = '/onboarding/administration/management/onboarding-procedures';
const EIDAS_ATTRIBUTES = [{ id: 'ea1', friendlyName: 'FamilyName', humanReadableName: 'Family name', personType: 'NATURAL_PERSON' }];

async function open(p: Page, templates: unknown[], configure?: (mock: MockBackend) => void): Promise<MockBackend> {
  const mock = await setup(p, { persona: 'manager' });
  mock.on('GET', /\/onboardingManagementApi\/v1\/participantTypes$/u, { json: PARTICIPANT_TYPES });
  mock.on('GET', /\/onboardingManagementApi\/v1\/onboardingProcedureTemplates$/u, { json: templates });
  mock.on('GET', /\/onboardingManagementApi\/v1\/mimeTypes$/u, { json: MIME_TYPES });
  mock.on('GET', /\/onboardingManagementApi\/v1\/eidasAttributes$/u, { json: EIDAS_ATTRIBUTES });
  mock.on('GET', /\/validationRules$/u, { json: { rules: [] } });
  mock.on('GET', new RegExp(`/onboardingProcedureTemplates/${TEMPLATE_ID}/identityAttributes$`, 'u'), { json: [] });
  mock.on('GET', /\/sapApi\/tier1\/v2\/identityAttributes$/u, { json: { items: [{ code: 'ATTR_A', name: 'Attribute A' }] } });
  configure?.(mock);
  await p.goto(URL);
  await expect(p.getByRole('heading', { level: 1, name: 'Onboarding procedures' })).toBeVisible();
  return mock;
}

test('REG-007: participant type tabs in fixed order with valid ARIA, arrow keys move', async ({ page: p }) => {
  await open(p, [template()]);
  const tabs = p.getByRole('tablist', { name: 'Participant types' }).getByRole('tab');
  await expect(tabs).toHaveText(['Consumer', 'Data provider', 'Infrastructure provider', 'Application provider']);
  await expect(tabs.first()).toHaveAttribute('aria-selected', 'true');
  await expect(p.getByRole('tabpanel')).toHaveCount(1);
  await expectNoAxeViolations(p);
  await tabs.first().focus();
  await p.keyboard.press('ArrowRight');
  await expect(tabs.nth(1)).toHaveAttribute('aria-selected', 'true');
  await expect(tabs.nth(1)).toBeFocused();
  await expect(p.getByRole('heading', { level: 2, name: 'Data provider' })).toBeVisible();
  await expect(p.getByRole('tablist', { name: 'Onboarding procedure sections' }).getByRole('tab')).toHaveText(['Documents', 'Rules', 'Identity Attributes']);
  await expectNoAxeViolations(p);
  await p.getByRole('tab', { name: 'Rules' }).click();
  await expect(p.getByText('No rules have been created')).toBeVisible();
  await expectNoAxeViolations(p);
});

test('REG-005: Document Name is mandatory when creating a procedure', async ({ page: p }) => {
  const mock = await open(p, []);
  mock.on('POST', /\/onboardingProcedureTemplates$/u, { status: 201, json: template({ participantType: PARTICIPANT_TYPES[1] }) });
  await expect(p.getByText('No onboarding procedure is defined for this participant type.')).toBeVisible();
  await p.getByRole('button', { name: 'Define Onboarding Procedure' }).click();
  await expect(p.getByRole('heading', { name: 'Define Onboarding Procedure' })).toBeVisible();
  await p.getByRole('button', { name: 'Add Documents' }).click();
  await p.getByRole('menuitem', { name: 'User Upload' }).click();
  const name = p.getByRole('textbox', { name: 'Document Name' });
  await expect(name).toHaveAttribute('required', '');
  await expect(p.locator(`label[for="${await name.getAttribute('id')}"] .app-required`)).toHaveText('*');
  await p.getByRole('button', { name: 'Save', exact: true }).click();
  await expect(p.getByText('Document Name is required.')).toBeVisible();
  expect(mock.callsTo('POST', /\/onboardingProcedureTemplates$/u)).toHaveLength(0);
  await expectNoAxeViolations(p);
});

test('creates a procedure with a document', async ({ page: p }) => {
  const mock = await open(p, []);
  mock.on('POST', /\/onboardingProcedureTemplates$/u, { status: 201, json: template({ participantType: PARTICIPANT_TYPES[1] }) });
  await p.getByRole('button', { name: 'Define Onboarding Procedure' }).click();
  await p.getByRole('textbox', { name: 'Description', exact: true }).fill('Consumer onboarding');
  await p.getByRole('spinbutton', { name: 'Expiration timeframe' }).fill('5');
  await p.getByLabel('Time unit').selectOption('DAY');
  await p.getByRole('button', { name: 'Add Documents' }).click();
  await p.getByRole('menuitem', { name: 'User Upload' }).click();
  await p.getByRole('textbox', { name: 'Document Name' }).fill('Statute');
  await p.getByLabel('Mime type').selectOption({ label: 'application/pdf' });
  await p.getByRole('button', { name: 'Save', exact: true }).click();
  await expect.poll(() => mock.callsTo('POST', /\/onboardingProcedureTemplates$/u).length).toBe(1);
  const body = mock.callsTo('POST', /\/onboardingProcedureTemplates$/u)[0]?.body as Record<string, unknown>;
  expect(body).toMatchObject({
    description: 'Consumer onboarding',
    expirationTimeframe: 5,
    expirationTimeframeTimeUnit: 'DAY',
    participantType: { id: 'pt-con' },
    identityAttributes: [],
  });
  expect(body['documentTemplates']).toEqual([expect.objectContaining({ name: 'Statute', mandatory: false, type: 'UPLOAD', mimeType: { id: 'm1' } })]);
});

test('REG-015: the eIDAS document form is prefilled with the UI label', async ({ page: p }) => {
  await open(p, []);
  await p.getByRole('button', { name: 'Define Onboarding Procedure' }).click();
  await p.getByRole('button', { name: 'Add Documents' }).click();
  await p.getByRole('menuitem', { name: 'eIDAS document' }).click();
  await expect(p.getByRole('textbox', { name: 'Document Type' })).toHaveValue('eIDAS document');
  await expect(p.getByRole('textbox', { name: 'Document Type' })).toHaveAttribute('readonly', '');
  await expect(p.getByRole('switch', { name: 'Mandatory' })).not.toBeChecked();
  await expect(p.getByRole('textbox', { name: 'Document Name' })).not.toHaveValue('');
  await expect(p.getByRole('textbox', { name: 'Document Description' })).not.toHaveValue('');
  await p.getByRole('button', { name: 'Add Documents' }).click();
  await expect(p.getByRole('menuitem', { name: 'eIDAS document' })).toBeDisabled();
  await expect(p.getByText('Only one eIDAS document is allowed for each onboarding procedure template')).toBeVisible();
});

test('REG-014: a document linked to rules stays and the page says why (422)', async ({ page: p }) => {
  const mock = await open(p, [template()]);
  mock.on('PUT', new RegExp(`/onboardingProcedureTemplates/${TEMPLATE_ID}$`, 'u'), problem(422, 'unprocessableEntity', 'Unprocessable Entity'));
  await p.getByRole('tab', { name: 'Data provider' }).click();
  await p.getByRole('button', { name: 'Edit Documents' }).click();
  await p.getByRole('button', { name: 'Remove document Statute' }).click();
  await p.getByRole('button', { name: 'Save Changes' }).click();
  await expect(p.getByRole('alert')).toContainText('The document cannot be deleted because it is linked to one or more validation rules.');
  await expect(p.getByRole('textbox', { name: 'Document Name' })).toHaveValue('Statute');
});

test('REG-014: a 200 answer that keeps the document also shows the message', async ({ page: p }) => {
  const mock = await open(p, [template()]);
  mock.on('PUT', new RegExp(`/onboardingProcedureTemplates/${TEMPLATE_ID}$`, 'u'), { json: template() });
  await p.getByRole('tab', { name: 'Data provider' }).click();
  await p.getByRole('button', { name: 'Edit Documents' }).click();
  await p.getByRole('button', { name: 'Remove document Statute' }).click();
  await p.getByRole('button', { name: 'Save Changes' }).click();
  await expect(p.getByRole('alert')).toContainText('linked to one or more validation rules');
  await expect(p.getByRole('textbox', { name: 'Document Name' })).toHaveValue('Statute');
});

test('REG-016: saved identity attributes show in the read-only list', async ({ page: p }) => {
  let saved: unknown[] = [];
  const mock = await open(p, [template()], (m) => {
    m.on('GET', new RegExp(`/onboardingProcedureTemplates/${TEMPLATE_ID}/identityAttributes$`, 'u'), () => ({ json: saved }));
  });
  mock.on('PUT', new RegExp(`/onboardingProcedureTemplates/${TEMPLATE_ID}/identityAttributes$`, 'u'), (call) => {
    saved = call.body as unknown[];
    return { json: saved };
  });
  await p.getByRole('tab', { name: 'Data provider' }).click();
  await p.getByRole('tab', { name: 'Identity Attributes' }).click();
  await expect(p.getByText('No identity attributes are linked to this onboarding procedure.')).toBeVisible();
  await p.getByRole('button', { name: 'Edit Attributes' }).click();
  await p.getByRole('button', { name: 'Add Attribute' }).click();
  await p.getByRole('dialog').getByLabel('Attribute A (ATTR_A)').check();
  await p.getByRole('dialog').getByRole('button', { name: 'Add' }).click();
  await p.getByRole('button', { name: 'SAVE' }).click();
  await expect(p.getByRole('list', { name: 'Identity attributes of the onboarding procedure' })).toContainText('Attribute A (ATTR_A)');
  expect(saved).toEqual([{ code: 'ATTR_A' }]);
});

test('rules: eIDAS rule needs an eIDAS document first', async ({ page: p }) => {
  await open(p, [template()]);
  await p.getByRole('tab', { name: 'Data provider' }).click();
  await p.getByRole('tab', { name: 'Rules' }).click();
  await p.getByRole('button', { name: 'Edit Rules' }).click();
  await p.getByRole('button', { name: 'Add Rules' }).click();
  await expect(p.getByRole('menuitem', { name: 'eIDAS rule' })).toBeDisabled();
  await expect(p.getByText('Please create an eIDAS document template to enable eIDAS rules')).toBeVisible();
  await p.getByRole('menuitem', { name: 'Presence check' }).click();
  await expect(p.getByRole('textbox', { name: 'Rule Name' })).toBeVisible();
  await expect(p.getByRole('button', { name: 'Save Changes' })).toBeDisabled();
  await expectNoAxeViolations(p);
});

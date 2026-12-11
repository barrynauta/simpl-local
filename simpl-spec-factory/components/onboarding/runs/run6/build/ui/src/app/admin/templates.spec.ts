import { HttpTestingController } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, Router } from '@angular/router';
import { button, configure, expectReq, flushProblem, MANAGEMENT_V1, SAP_T1, settle } from '../../testing/helpers';
import { MimeTypesComponent } from './mime-types.component';
import { TemplateCreateComponent } from './template-create.component';
import { TemplateDetailComponent } from './template-detail.component';
import {
  DOC_LINKED_MESSAGE,
  EIDAS_RULE_NEEDS_DOC_MESSAGE,
  INSTRUCTIONS_WARNING,
  NO_DOCS_FOR_RULES_MESSAGE,
  NO_RULES_MESSAGE,
  ONE_EIDAS_DOC_MESSAGE,
} from './template-model';
import { TEMPLATES_BASE, TemplatesOverviewComponent } from './templates-overview.component';

const T = `${MANAGEMENT_V1}/onboardingProcedureTemplates`;
const TYPES = [
  { id: 'pt1', value: 'CONSUMER', label: 'Consumer' },
  { id: 'pt2', value: 'DATA_PROVIDER', label: 'Data Provider' },
];
const MIMES = { content: [{ id: 'm1', value: 'application/pdf', description: 'PDF' }, { id: 'm2', value: 'application/json', description: 'JSON' }], page: { totalElements: 2 } };

function template(over: Record<string, unknown> = {}) {
  return {
    id: 'tpl1',
    participantType: TYPES[0],
    description: 'Consumer procedure',
    expirationTimeframe: 30,
    expirationTimeframeTimeUnit: 'DAY',
    applicationInstructions: 'Upload your statute',
    identityAttributes: [],
    documentTemplates: [{ id: 'dt1', name: 'Statute', description: 'Company statute', mandatory: true, mimeType: { id: 'm1', value: 'application/pdf' }, type: 'UPLOAD' }],
    ...over,
  };
}

function dialogButton(el: HTMLElement, label: string): HTMLButtonElement {
  return [...el.querySelectorAll<HTMLButtonElement>('[role="dialog"] button')].find((b) => (b.textContent ?? '').trim() === label)!;
}

function type(el: HTMLElement | null, value: string, ev = 'input'): void {
  const i = el as HTMLInputElement;
  i.value = value;
  i.dispatchEvent(new Event(ev));
}

function menuItem(el: HTMLElement, label: string): HTMLButtonElement | undefined {
  return [...el.querySelectorAll<HTMLButtonElement>('.app-menu__item')].find((b) => (b.textContent ?? '').trim() === label);
}

describe('TemplatesOverviewComponent', () => {
  it('shows a tab per participant type with the template or the define button', async () => {
    const { http } = configure({ auth: { realm: 'management', roles: ['T2IAA_M'] } });
    const f = TestBed.createComponent(TemplatesOverviewComponent);
    f.detectChanges();
    expectReq(http, 'GET', `${MANAGEMENT_V1}/participantTypes`).flush(TYPES);
    expectReq(http, 'GET', T).flush([template()]);
    await settle(f);
    const el = f.nativeElement as HTMLElement;
    const tabs = el.querySelectorAll('[role="tab"]');
    expect(tabs).toHaveLength(2);
    expect(el.querySelector('[role="tablist"]')).not.toBeNull();
    for (const tab of Array.from(tabs)) {
      const panel = el.querySelector(`#${tab.getAttribute('aria-controls')}`);
      expect(panel?.getAttribute('role')).toBe('tabpanel');
      expect(['true', 'false']).toContain(tab.getAttribute('aria-selected'));
    }
    expect(el.textContent).toContain('View details');
    (tabs[1] as HTMLButtonElement).click();
    await settle(f);
    expect(el.textContent).toContain('Define Onboarding Procedure');
  });

  it('shows the documents with description and MIME type value, on the tab named in the URL (SIMPL-4746 AC5, SIMPL-4747 AC6 AC7)', async () => {
    const { http } = configure({ auth: { realm: 'management', roles: ['T2IAA_M'] } });
    TestBed.inject(ActivatedRoute).snapshot.queryParams = { participantType: 'pt2' };
    const f = TestBed.createComponent(TemplatesOverviewComponent);
    f.detectChanges();
    expectReq(http, 'GET', `${MANAGEMENT_V1}/participantTypes`).flush(TYPES);
    expectReq(http, 'GET', T).flush([
      template(),
      template({ id: 'tpl2', participantType: TYPES[1], documentTemplates: [
        { id: 'dx', name: 'Licence', description: 'Business licence', mandatory: false, mimeType: { id: 'm2' }, type: 'UPLOAD' },
      ] }),
    ]);
    await settle(f, 1);
    expectReq(http, 'GET', `${MANAGEMENT_V1}/mimeTypes`).flush(MIMES);
    await settle(f);
    const el = f.nativeElement as HTMLElement;
    const selected = el.querySelector('[role="tab"][aria-selected="true"]');
    expect(selected?.textContent?.trim()).toBe('Data Provider');
    const panel = el.querySelector(`#${selected!.getAttribute('aria-controls')}`) as HTMLElement;
    expect(panel.hidden).toBe(false);
    expect(panel.textContent).toContain('Data Provider');
    expect(panel.textContent).toContain('Licence');
    expect(panel.textContent).toContain('Business licence');
    expect(panel.textContent).toContain('application/json');
    const first = [...el.querySelectorAll<HTMLElement>('[role="tabpanel"]')].find((p) => p !== panel)!;
    expect(first.textContent).toContain('Company statute');
    expect(first.textContent).toContain('application/pdf');
  });

  it('shows a load error', async () => {
    const { http } = configure();
    const f = TestBed.createComponent(TemplatesOverviewComponent);
    f.detectChanges();
    flushProblem(expectReq(http, 'GET', `${MANAGEMENT_V1}/participantTypes`), 500, 'urn:problem-type:simpl:internalServerError', 'Boom');
    expectReq(http, 'GET', T).flush([]);
    await settle(f);
    expect((f.nativeElement as HTMLElement).textContent).toContain('Boom');
  });
});

describe('TemplateCreateComponent', () => {
  it('defines a procedure with a document, Document Name mandatory (REG-005)', async () => {
    const { http } = configure({ config: { eidasEnabled: true } });
    const router = TestBed.inject(Router);
    const nav = vi.spyOn(router, 'navigate').mockResolvedValue(true);
    const f = TestBed.createComponent(TemplateCreateComponent);
    f.componentRef.setInput('participantTypeId', 'pt2');
    f.detectChanges();
    expectReq(http, 'GET', `${MANAGEMENT_V1}/participantTypes`).flush(TYPES);
    expectReq(http, 'GET', `${MANAGEMENT_V1}/mimeTypes`).flush(MIMES);
    await settle(f);
    const el = f.nativeElement as HTMLElement;
    expect(el.textContent).toContain('Data Provider');
    button(el, 'Add Documents')!.click();
    await settle(f);
    menuItem(el, 'User Upload')!.click();
    await settle(f);
    const name = el.querySelector('input[id*="-name-"]') as HTMLInputElement;
    expect(name.required).toBe(true);
    expect(name.getAttribute('aria-required')).toBe('true');
    expect(el.querySelector(`label[for="${name.id}"]`)?.textContent).toContain('*');
    (el.querySelector('form') as HTMLFormElement).dispatchEvent(new Event('submit'));
    await settle(f);
    expect(el.textContent).toContain('Document Name is mandatory');
    http.expectNone(T);
    type(name, 'Statute');
    type(el.querySelector('textarea[id*="-desc-"]'), 'Company statute');
    const mime = el.querySelector('select[id*="-mime-"]') as HTMLSelectElement;
    mime.value = 'm1';
    mime.dispatchEvent(new Event('change'));
    await settle(f);
    (el.querySelector('form') as HTMLFormElement).dispatchEvent(new Event('submit'));
    await settle(f, 1);
    const post = expectReq(http, 'POST', T);
    expect(post.request.body).toMatchObject({
      participantType: { id: 'pt2' },
      expirationTimeframe: 30,
      expirationTimeframeTimeUnit: 'DAY',
      identityAttributes: [],
      documentTemplates: [{ name: 'Statute', description: 'Company statute', mandatory: true, mimeType: { id: 'm1' }, type: 'UPLOAD' }],
    });
    post.flush({ id: 'tplNew' });
    await settle(f);
    // SIMPL-4747 AC6: back to the summary page on the tab of the participant type.
    expect(nav.mock.calls[0][0]).toEqual([TEMPLATES_BASE]);
    expect(nav.mock.calls[0][1]).toMatchObject({ queryParams: { participantType: 'pt2' } });
  });

  it('shows an unknown participant type and a save error', async () => {
    const { http } = configure();
    const f = TestBed.createComponent(TemplateCreateComponent);
    f.componentRef.setInput('participantTypeId', 'nope');
    f.detectChanges();
    expectReq(http, 'GET', `${MANAGEMENT_V1}/participantTypes`).flush(TYPES);
    expectReq(http, 'GET', `${MANAGEMENT_V1}/mimeTypes`).flush(MIMES);
    await settle(f);
    expect((f.nativeElement as HTMLElement).textContent).toContain('The participant type does not exist.');

    const g = TestBed.createComponent(TemplateCreateComponent);
    g.componentRef.setInput('participantTypeId', 'pt1');
    g.detectChanges();
    expectReq(http, 'GET', `${MANAGEMENT_V1}/participantTypes`).flush(TYPES);
    expectReq(http, 'GET', `${MANAGEMENT_V1}/mimeTypes`).flush(MIMES);
    await settle(g);
    const el = g.nativeElement as HTMLElement;
    (el.querySelector('form') as HTMLFormElement).dispatchEvent(new Event('submit'));
    await settle(g, 1);
    flushProblem(expectReq(http, 'POST', T), 409, 'urn:problem-type:simpl:conflict', 'A template already exists');
    await settle(g);
    expect(el.textContent).toContain('A template already exists');
  });
});

describe('TemplateDetailComponent', () => {
  let http: HttpTestingController;

  async function open(tpl: Record<string, unknown>, rules: unknown[] = [], eidasEnabled = false) {
    ({ http } = configure({ config: { eidasEnabled }, auth: { realm: 'management', roles: ['T2IAA_M'] } }));
    const f = TestBed.createComponent(TemplateDetailComponent);
    f.componentRef.setInput('templateId', 'tpl1');
    f.detectChanges();
    expectReq(http, 'GET', `${T}/tpl1`).flush(tpl);
    expectReq(http, 'GET', `${MANAGEMENT_V1}/mimeTypes`).flush(MIMES);
    expectReq(http, 'GET', `${T}/tpl1/validationRules`).flush({ content: rules });
    if (eidasEnabled) {
      expectReq(http, 'GET', `${MANAGEMENT_V1}/eidasAttributes`).flush([
        { id: 'a1', friendlyName: 'FamilyName', humanReadableName: 'Family name', personType: 'NATURAL_PERSON' },
        { id: 'a2', friendlyName: 'LegalName', humanReadableName: 'Legal name', personType: 'LEGAL_PERSON' },
      ]);
    }
    await settle(f);
    return { f, el: f.nativeElement as HTMLElement };
  }

  function tab(el: HTMLElement, label: string): HTMLButtonElement {
    return [...el.querySelectorAll<HTMLButtonElement>('[role="tab"]')].find((t) => (t.textContent ?? '').trim() === label)!;
  }

  it('renders valid ARIA tabs with every panel in the DOM (REG-007)', async () => {
    const { el, f } = await open(template());
    const tabs = [...el.querySelectorAll('[role="tab"]')];
    expect(tabs.map((t) => t.textContent?.trim())).toEqual(['Documents', 'Rules', 'Identity Attributes']);
    expect(el.querySelector('[role="tablist"]')?.children.length).toBe(3);
    for (const t of tabs) {
      const panel = el.querySelector(`#${t.getAttribute('aria-controls')}`)!;
      expect(panel.getAttribute('role')).toBe('tabpanel');
      expect(panel.getAttribute('aria-labelledby')).toBe(t.id);
    }
    expect(el.textContent).toContain(INSTRUCTIONS_WARNING);
    tab(el, 'Rules').dispatchEvent(new KeyboardEvent('keydown', { key: 'ArrowRight', bubbles: true }));
    await settle(f);
    expect(tab(el, 'Identity Attributes').getAttribute('aria-selected')).toBe('true');
  });

  it('keeps a document linked to a rule and says why (REG-014)', async () => {
    const rule = { id: 'r1', ruleType: 'DOCUMENT_PRESENCE_CHECK', name: 'Statute present', description: 'd', validSince: '2026-01-01T00:00:00Z',
      active: true, required: true, forApproval: false, documentTemplate: { id: 'dt1' } };
    const { el, f } = await open(template(), [rule]);
    button(el, 'Edit Documents')!.click();
    await settle(f);
    button(el, 'Remove document Statute')!.click();
    await settle(f);
    expect(el.textContent).toContain(DOC_LINKED_MESSAGE);
    expect((el.querySelector('input[id*="-name-"]') as HTMLInputElement).value).toBe('Statute');
  });

  it('shows the server message when the save is refused', async () => {
    const { el, f } = await open(template());
    button(el, 'Edit Documents')!.click();
    await settle(f);
    button(el, 'Remove document Statute')!.click();
    await settle(f);
    button(el, 'Save Changes')!.click();
    await settle(f, 1);
    const msg = 'The document template cannot be deleted because it is linked to validation rules';
    flushProblem(expectReq(http, 'PUT', `${T}/tpl1`), 422, 'urn:problem-type:simpl:unprocessableEntity', msg);
    await settle(f);
    expect(el.textContent).toContain(msg);
  });

  it('prefills the eIDAS document and allows only one (REG-015)', async () => {
    const { el, f } = await open(template(), [], true);
    button(el, 'Edit Documents')!.click();
    await settle(f);
    button(el, 'Add Documents')!.click();
    await settle(f);
    menuItem(el, 'eIDAS document')!.click();
    await settle(f);
    const forms = el.querySelectorAll('fieldset[data-document-type="EIDAS"]');
    expect(forms).toHaveLength(1);
    const form = forms[0] as HTMLElement;
    expect((form.querySelector('input[id*="-name-"]') as HTMLInputElement).value).toBe('eIDAS Document');
    expect((form.querySelector('textarea') as HTMLTextAreaElement).value).toBe('eIDAS Document. Upload your eID identity');
    expect((form.querySelector('input[type="checkbox"]') as HTMLInputElement).checked).toBe(false);
    const typeField = form.querySelector('input[id*="-type-"]') as HTMLInputElement;
    expect(typeField.readOnly).toBe(true);
    expect(typeField.value).toBe('eIDAS document');
    button(el, 'Add Documents')!.click();
    await settle(f);
    expect(menuItem(el, 'eIDAS document')!.disabled).toBe(true);
    expect(el.textContent).toContain(ONE_EIDAS_DOC_MESSAGE);
    button(el, 'Save Changes')!.click();
    await settle(f, 1);
    const put = expectReq(http, 'PUT', `${T}/tpl1`);
    expect(put.request.body.documentTemplates[1]).toMatchObject({ name: 'eIDAS Document', type: 'EIDAS', mandatory: false, mimeType: { id: 'm2' } });
    put.flush(template());
    await settle(f, 1);
    expectReq(http, 'GET', `${T}/tpl1/validationRules`).flush({ content: [] });
    await settle(f);
    expect(el.textContent).toContain('The documents have been saved.');
  });

  it('hides the eIDAS items when eIDAS is disabled', async () => {
    const { el, f } = await open(template());
    button(el, 'Edit Documents')!.click();
    await settle(f);
    button(el, 'Add Documents')!.click();
    await settle(f);
    expect(menuItem(el, 'User Upload')).toBeDefined();
    expect(menuItem(el, 'eIDAS document')).toBeUndefined();
    button(el, 'Cancel')!.click();
    await settle(f);
  });

  it('shows the rule messages and creates a presence rule', async () => {
    const empty = await open(template({ documentTemplates: [] }));
    expect(empty.el.textContent).toContain(NO_DOCS_FOR_RULES_MESSAGE);
    TestBed.resetTestingModule();

    const { el, f } = await open(template(), [], true);
    expect(el.textContent).toContain(NO_RULES_MESSAGE);
    button(el, 'Edit Rules')!.click();
    await settle(f);
    button(el, 'Add Rules')!.click();
    await settle(f);
    expect(menuItem(el, 'eIDAS rule')!.disabled).toBe(true);
    expect(el.textContent).toContain(EIDAS_RULE_NEEDS_DOC_MESSAGE);
    menuItem(el, 'Presence check rule')!.click();
    await settle(f);
    expect(button(el, 'Save Changes')!.disabled).toBe(true);
    const form = el.querySelector('fieldset[data-rule-type="DOCUMENT_PRESENCE_CHECK"]') as HTMLElement;
    type(form.querySelector('input[id$="-name"]'), 'Statute present');
    type(form.querySelector('textarea[id$="-desc"]'), 'The statute is uploaded');
    const doc = form.querySelector('select[id$="-doc"]') as HTMLSelectElement;
    doc.value = 'dt1';
    doc.dispatchEvent(new Event('change'));
    await settle(f);
    expect(button(el, 'Save Changes')!.disabled).toBe(false);
    button(el, 'Save Changes')!.click();
    await settle(f, 1);
    const put = expectReq(http, 'PUT', `${T}/tpl1/validationRules`);
    expect(put.request.body.content[0]).toMatchObject({ ruleType: 'DOCUMENT_PRESENCE_CHECK', name: 'Statute present', documentTemplate: { id: 'dt1' } });
    put.flush({ content: [] });
    await settle(f, 1);
    expectReq(http, 'GET', `${T}/tpl1/validationRules`).flush({
      content: [{ id: 'r1', ...put.request.body.content[0] }],
    });
    await settle(f);
    expect(el.textContent).toContain('The rules have been saved.');
    expect(el.textContent).toContain('Statute present');
  });

  it('builds composite and eIDAS rules and deletes a saved rule', async () => {
    const eidasDoc = { id: 'de', name: 'eIDAS Document', description: 'e', mandatory: false, mimeType: { id: 'm2' }, type: 'EIDAS' };
    const composite = {
      id: 'c1', ruleType: 'COMPOSITE', name: 'All checks', description: 'c', validSince: '2026-01-01T00:00:00Z', strategy: 'ALL',
      active: true, required: true, forApproval: true,
      rules: [{ id: 'c2', ruleType: 'DOCUMENT_CONTENT_CHECK', name: 'Content', description: 'k', validSince: '2026-01-01T00:00:00Z',
        documentTemplate: { id: 'dt1' }, validationUri: 'http://validator' }],
    };
    const { el, f } = await open(template({ documentTemplates: [...template().documentTemplates, eidasDoc] }), [composite], true);
    const title = button(el, 'All checks')!;
    expect(title.getAttribute('aria-expanded')).toBe('false');
    title.click();
    await settle(f);
    expect(title.getAttribute('aria-expanded')).toBe('true');
    expect(el.textContent).toContain('http://validator');

    button(el, 'Edit Rules')!.click();
    await settle(f);
    button(el, 'Add Rules')!.click();
    await settle(f);
    menuItem(el, 'eIDAS rule')!.click();
    await settle(f);
    const form = el.querySelector('fieldset[data-rule-type="EIDAS"]') as HTMLElement;
    expect((form.querySelector('select[id$="-doc"]') as HTMLSelectElement).value).toBe('de');
    type(form.querySelector('input[id$="-name"]'), 'Family name present');
    type(form.querySelector('textarea[id$="-desc"]'), 'Natural person family name');
    const attr = form.querySelector('select[id$="-attr"]') as HTMLSelectElement;
    expect([...attr.options].map((o) => o.textContent?.trim())).toEqual(['Select an eIDAS attribute', 'Family name']);
    (form.querySelector('input[type="radio"][id$="-pt-LEGAL_PERSON"]') as HTMLInputElement).click();
    await settle(f);
    expect([...attr.options].map((o) => o.textContent?.trim())).toEqual(['Select an eIDAS attribute', 'Legal name']);
    attr.value = 'a2';
    attr.dispatchEvent(new Event('change'));
    const cond = form.querySelector('select[id$="-cond"]') as HTMLSelectElement;
    cond.value = 'CONTAINS';
    cond.dispatchEvent(new Event('change'));
    await settle(f);
    const value = form.querySelector('input[id$="-value"]') as HTMLInputElement;
    expect(value.disabled).toBe(false);
    expect(button(el, 'Save Changes')!.disabled).toBe(true);
    type(value, 'ACME');
    await settle(f);

    const compositeForm = el.querySelector('fieldset[data-rule-type="COMPOSITE"]') as HTMLElement;
    const childType = compositeForm.querySelector('select[id$="-child-type"]') as HTMLSelectElement;
    childType.value = 'DOCUMENT_PRESENCE_CHECK';
    childType.dispatchEvent(new Event('change'));
    await settle(f);
    // The composite has one child: fewer than two is an error, so save is disabled (AC9).
    expect(button(el, 'Save Changes')!.disabled).toBe(true);
    // A new child opens in edit mode at once (AC5).
    button(compositeForm, 'Add child rule')!.click();
    await settle(f);
    expect(compositeForm.querySelectorAll('fieldset[data-rule-type="DOCUMENT_PRESENCE_CHECK"]').length).toBe(1);
    button(compositeForm.querySelector('fieldset[data-rule-type="DOCUMENT_PRESENCE_CHECK"]') as HTMLElement, 'Remove rule Presence check')!.click();
    await settle(f);
    dialogButton(el, 'Remove').click();
    await settle(f);
    expect(compositeForm.querySelectorAll('fieldset[data-rule-type="DOCUMENT_PRESENCE_CHECK"]').length).toBe(0);
    expect(button(el, 'Save Changes')!.disabled).toBe(true);

    button(el, 'Remove rule All checks')!.click();
    await settle(f);
    dialogButton(el, 'Remove').click();
    await settle(f, 1);
    expectReq(http, 'DELETE', `${T}/tpl1/validationRules/c1`).flush(null);
    await settle(f);
    expect(el.querySelector('fieldset[data-rule-type="COMPOSITE"]')).toBeNull();
    button(el, 'Save Changes')!.click();
    await settle(f, 1);
    const put = expectReq(http, 'PUT', `${T}/tpl1/validationRules`);
    expect(put.request.body.content).toHaveLength(1);
    expect(put.request.body.content[0]).toMatchObject({ ruleType: 'EIDAS', eidasPersonType: 'LEGAL_PERSON', eidasAttribute: { id: 'a2' },
      eidasAttributeCondition: 'CONTAINS', eidasAttributeValue: 'ACME', documentTemplate: { id: 'de' } });
    flushProblem(put, 422, 'urn:problem-type:simpl:unprocessableEntity', 'The rule type cannot be modified');
    await settle(f);
    expect(el.textContent).toContain('The rule type cannot be modified');
  });

  it('lists child rules read-only with edit and remove icons, and highlights the selected rule (SIMPL-8500 AC4 to AC9)', async () => {
    const child = (id: string, name: string) => ({ id, ruleType: 'DOCUMENT_PRESENCE_CHECK', name, description: 'p', validSince: '2026-01-01T00:00:00Z',
      documentTemplate: { id: 'dt1' } });
    const composite = {
      id: 'c1', ruleType: 'COMPOSITE', name: 'All checks', description: 'c', validSince: '2026-01-01T00:00:00Z', strategy: 'ALL',
      rules: [child('k1', 'Statute present'), child('k2', 'Statute again')],
    };
    const { el, f } = await open(template(), [composite]);
    button(el, 'Edit Rules')!.click();
    await settle(f);
    const compositeForm = el.querySelector('fieldset[data-rule-type="COMPOSITE"]') as HTMLElement;
    // Children are read-only rows first, each with an icon-only edit and remove button.
    expect(compositeForm.querySelectorAll('fieldset').length).toBe(0);
    const rows = compositeForm.querySelectorAll('.app-rule-row');
    expect(rows).toHaveLength(2);
    expect(rows[0].textContent).toContain('Statute present');
    const edit = button(compositeForm, 'Edit rule Statute present')!;
    expect(edit.textContent?.trim()).toBe('');
    expect(button(compositeForm, 'Remove rule Statute again')).toBeTruthy();
    expect(button(el, 'Save Changes')!.disabled).toBe(false);

    const menu = el.querySelector('nav[aria-label="Rule menu"]') as HTMLElement;
    const menuItems = () => [...menu.querySelectorAll<HTMLButtonElement>('button')];
    expect(menuItems().map((b) => b.textContent?.trim())).toEqual(['All checks', 'Statute present', 'Statute again']);
    expect(menu.querySelector('[aria-current="true"]')).toBeNull();

    // The edit icon opens only that child, and the menu highlights it.
    edit.click();
    await settle(f);
    const childForm = compositeForm.querySelector('fieldset[data-rule-type="DOCUMENT_PRESENCE_CHECK"]') as HTMLElement;
    expect(compositeForm.querySelectorAll('fieldset[data-rule-type="DOCUMENT_PRESENCE_CHECK"]')).toHaveLength(1);
    expect((childForm.querySelector('input[id$="-name"]') as HTMLInputElement).value).toBe('Statute present');
    expect(childForm.classList).toContain('app-rule-form--selected');
    expect(menu.querySelector('[aria-current="true"]')?.textContent?.trim()).toBe('Statute present');
    expect(compositeForm.querySelectorAll('.app-rule-row')).toHaveLength(1);

    // An error in a child disables save; a closed child with an error says so (AC7).
    type(childForm.querySelector('input[id$="-name"]'), '');
    await settle(f);
    expect(button(el, 'Save Changes')!.disabled).toBe(true);
    menuItems()[2].click();
    await settle(f);
    expect(menu.querySelector('[aria-current="true"]')?.textContent?.trim()).toBe('Statute again');
    expect(compositeForm.textContent).toContain('This rule has errors');
    expect(button(compositeForm, 'Edit rule Presence check rule')).toBeTruthy();

    // The trash icon asks for confirmation before removing the child (AC6).
    button(compositeForm, 'Remove rule Presence check rule')!.click();
    await settle(f);
    expect(el.textContent).toContain('Do you want to remove the child rule');
    dialogButton(el, 'Cancel').click();
    await settle(f);
    expect(compositeForm.querySelectorAll('.app-rule-row')).toHaveLength(1);
    button(compositeForm, 'Remove rule Presence check rule')!.click();
    await settle(f);
    dialogButton(el, 'Remove').click();
    await settle(f);
    // One child left: AC9 keeps save disabled.
    expect(button(el, 'Save Changes')!.disabled).toBe(true);
    expect(compositeForm.textContent).toContain('A composite rule needs at least two child rules');
  });

  it('shows the saved identity attributes read-only (REG-016)', async () => {
    const { el, f } = await open(template());
    tab(el, 'Identity Attributes').click();
    await settle(f);
    expect(el.textContent).toContain('No identity attributes are linked to this onboarding procedure.');
    button(el, 'Edit Attributes')!.click();
    await settle(f);
    button(el, 'Add Attribute')!.click();
    await settle(f, 1);
    http.expectOne((r) => r.url === `${SAP_T1}/identityAttributes`).flush({ items: [{ code: 'ATTR_A', name: 'Attribute A' }] });
    await settle(f);
    (el.querySelector('[role="dialog"] input[type="checkbox"]') as HTMLInputElement).click();
    await settle(f);
    dialogButton(el, 'Add').click();
    await settle(f);
    button(el, 'Save')!.click();
    await settle(f, 1);
    const put = expectReq(http, 'PUT', `${T}/tpl1/identityAttributes`);
    expect(put.request.body).toEqual([{ code: 'ATTR_A' }]);
    put.flush([{ code: 'ATTR_A' }]);
    await settle(f);
    const list = el.querySelector('[aria-label="Identity attributes"]');
    expect(list?.textContent).toContain('ATTR_A');
    expect(el.textContent).not.toContain('No identity attributes are linked');
    expect(button(el, 'Edit Attributes')).toBeDefined();
  });

  it('edits the details and deletes the template', async () => {
    const { el, f } = await open(template());
    button(el, 'Edit Details')!.click();
    await settle(f);
    type(el.querySelector('#tpl-timeframe'), '12');
    type(el.querySelector('#tpl-instructions'), 'New instructions');
    await settle(f);
    button(el, 'Save Details')!.click();
    await settle(f, 1);
    const put = expectReq(http, 'PUT', `${T}/tpl1`);
    expect(put.request.body).toMatchObject({ expirationTimeframe: 12, applicationInstructions: 'New instructions', identityAttributes: [] });
    put.flush(template({ expirationTimeframe: 12, applicationInstructions: 'New instructions' }));
    await settle(f);
    expect(el.querySelector('[data-testid="application-instructions"]')?.textContent).toContain('New instructions');

    const router = TestBed.inject(Router);
    const nav = vi.spyOn(router, 'navigate').mockResolvedValue(true);
    button(el, 'Delete onboarding procedure')!.click();
    await settle(f);
    dialogButton(el, 'Delete').click();
    await settle(f, 1);
    expectReq(http, 'DELETE', `${T}/tpl1`).flush(null);
    await settle(f);
    expect(nav).toHaveBeenCalled();
  });

  it('shows a load error', async () => {
    ({ http } = configure());
    const f = TestBed.createComponent(TemplateDetailComponent);
    f.componentRef.setInput('templateId', 'tpl1');
    f.detectChanges();
    flushProblem(expectReq(http, 'GET', `${T}/tpl1`), 404, 'urn:problem-type:simpl:notFound', 'No template');
    flushProblem(expectReq(http, 'GET', `${MANAGEMENT_V1}/mimeTypes`), 500, 'urn:problem-type:simpl:internalServerError');
    flushProblem(expectReq(http, 'GET', `${T}/tpl1/validationRules`), 500, 'urn:problem-type:simpl:internalServerError');
    await settle(f);
    expect((f.nativeElement as HTMLElement).textContent).toContain('No template');
  });
});

describe('MimeTypesComponent', () => {
  it('lists, creates, edits and deletes MIME types', async () => {
    vi.useFakeTimers({ shouldAdvanceTime: true });
    const { http } = configure();
    const f = TestBed.createComponent(MimeTypesComponent);
    f.detectChanges();
    expectReq(http, 'GET', `${MANAGEMENT_V1}/mimeTypes`).flush(MIMES);
    await settle(f);
    const el = f.nativeElement as HTMLElement;
    expect(el.textContent).toContain('application/pdf');

    button(el, 'Add MIME type')!.click();
    await settle(f);
    type(el.querySelector('#mime-value'), 'text/csv');
    vi.advanceTimersByTime(400);
    await settle(f, 1);
    expectReq(http, 'GET', `${MANAGEMENT_V1}/mimeTypes/supported`).flush(['text/csv']);
    type(el.querySelector('#mime-description'), 'CSV');
    await settle(f);
    dialogButton(el, 'Save').click();
    await settle(f, 1);
    const post = expectReq(http, 'POST', `${MANAGEMENT_V1}/mimeTypes`);
    expect(post.request.body).toEqual({ value: 'text/csv', description: 'CSV' });
    post.flush({ id: 'm3', value: 'text/csv', description: 'CSV' });
    await settle(f, 1);
    expectReq(http, 'GET', `${MANAGEMENT_V1}/mimeTypes`).flush(MIMES);
    await settle(f);
    expect(el.textContent).toContain('The MIME type has been created.');

    button(el, 'Edit application/pdf')!.click();
    await settle(f);
    type(el.querySelector('#mime-description'), 'Portable');
    await settle(f);
    dialogButton(el, 'Save').click();
    await settle(f, 1);
    flushProblem(expectReq(http, 'PUT', `${MANAGEMENT_V1}/mimeTypes/m1`), 400, 'urn:problem-type:simpl:badRequest', 'Mime type not supported');
    await settle(f);
    expect(el.querySelector('[role="dialog"]')?.textContent).toContain('Mime type not supported');
    dialogButton(el, 'Cancel').click();
    await settle(f);

    button(el, 'Delete application/json')!.click();
    await settle(f);
    dialogButton(el, 'Delete').click();
    await settle(f, 1);
    expectReq(http, 'DELETE', `${MANAGEMENT_V1}/mimeTypes/m2`).flush(null);
    await settle(f, 1);
    expectReq(http, 'GET', `${MANAGEMENT_V1}/mimeTypes`).flush({ content: [], page: { totalElements: 0 } });
    await settle(f);
    expect(el.textContent).toContain('No MIME types have been defined.');
    f.componentInstance.goTo(0);
    f.componentInstance.resize(50);
    http.match(() => true).forEach((r) => r.flush(MIMES));
    vi.useRealTimers();
  });
});

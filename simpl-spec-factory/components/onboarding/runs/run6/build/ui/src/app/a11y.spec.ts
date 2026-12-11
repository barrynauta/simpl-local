import { ComponentFixture, TestBed } from '@angular/core/testing';
import axe from 'axe-core';
import {
  APPLICANT_V1,
  button,
  configure,
  expectReq,
  makeRequest,
  MANAGEMENT_V1,
  settle,
} from '../testing/helpers';
import { NotaryRequestDetailComponent } from './admin/notary-request-detail.component';
import { NotaryRequestListComponent } from './admin/notary-request-list.component';
import { TemplateDetailComponent } from './admin/template-detail.component';
import { RequestCreateComponent } from './applicant/request-create.component';
import { RequestDetailComponent } from './applicant/request-detail.component';
import { RequestListComponent } from './applicant/request-list.component';
import { AccessDeniedComponent } from './shared/pages.component';

/** axe in jsdom: rules that need layout or rendering (contrast, scrolling regions) cannot run here. */
async function audit<T>(f: ComponentFixture<T>): Promise<axe.Result[]> {
  const host = f.nativeElement as HTMLElement;
  document.body.appendChild(host);
  const res = await axe.run(host, {
    rules: {
      'color-contrast': { enabled: false },
      region: { enabled: false },
      'scrollable-region-focusable': { enabled: false },
      // Experimental in axe, so off by default; the black-box suite runs it (REG-006).
      'label-content-name-mismatch': { enabled: true },
    },
  });
  return res.violations.filter((v) => v.impact === 'critical' || v.impact === 'serious');
}

/** EUI selects default to aria-label "Select an option": the aria-label must equal the visible label. */
function expectSelectNamesMatchLabels(root: HTMLElement): number {
  const selects = [...root.querySelectorAll<HTMLSelectElement>('select')];
  for (const sel of selects) {
    const label = root.querySelector(`label[for="${sel.id}"]`);
    const visible = (label?.textContent ?? '').replace('*', '').replace(/\s+/g, ' ').trim();
    expect(visible).not.toBe('');
    expect(sel.getAttribute('aria-label')).toBe(visible);
  }
  return selects.length;
}

/**
 * axe label-content-name-mismatch: a button or link with both an aria-label and visible text must have
 * an aria-label that starts with that visible text. Icon-only controls have no visible text and pass.
 */
function expectNamesStartWithVisibleText(root: HTMLElement): number {
  let checked = 0;
  for (const el of root.querySelectorAll<HTMLElement>('button[aria-label], a[aria-label]')) {
    const clone = el.cloneNode(true) as HTMLElement;
    clone.querySelectorAll('[aria-hidden="true"]').forEach((n) => n.remove());
    const visible = (clone.textContent ?? '').replace(/\s+/g, ' ').trim();
    if (visible) {
      checked++;
      expect(el.getAttribute('aria-label')!.startsWith(visible), `${el.getAttribute('aria-label')} / ${visible}`).toBe(true);
    }
  }
  return checked;
}

function summary(v: axe.Result[]): string[] {
  return v.map((x) => `${x.id}: ${x.nodes.map((n) => n.html).join(' | ')}`);
}

describe('accessibility (axe, critical and serious)', () => {
  it('the audit itself detects an unlabelled input and an invalid tablist (control)', async () => {
    const div = document.createElement('div');
    div.innerHTML = '<input type="text"><div role="tablist"><button>x</button></div>';
    document.body.appendChild(div);
    const res = await axe.run(div, { rules: { 'color-contrast': { enabled: false } } });
    const ids = res.violations.map((v) => v.id);
    expect(ids).toContain('label');
    expect(ids).toContain('aria-required-children');
    div.remove();
  });

  it('applicant request detail with file inputs', async () => {
    const { http } = configure();
    const f = TestBed.createComponent(RequestDetailComponent);
    f.componentRef.setInput('id', 'r1');
    f.detectChanges();
    expectReq(http, 'GET', `${APPLICANT_V1}/onboardingRequests/r1`).flush(
      makeRequest({
        status: { value: 'IN_PROGRESS', label: 'IN PROGRESS' },
        documents: [
          { id: 'd1', documentTemplate: { id: 't1', name: 'Statute', mandatory: true, mimeType: { value: 'application/pdf' } }, hasContent: true, filename: 'a.pdf' },
          { id: 'x1', description: 'Extra', mandatory: true, hasContent: false },
        ],
      }),
    );
    await settle(f);
    expect(summary(await audit(f))).toEqual([]);
    // "Download" and "Delete file" buttons carry the document name after their visible text.
    expect(expectNamesStartWithVisibleText(f.nativeElement)).toBeGreaterThanOrEqual(2);
    expect(button(f.nativeElement, 'Delete file of Statute')).toBeTruthy();
  });

  it('applicant list and creation form', async () => {
    const { http } = configure();
    const f = TestBed.createComponent(RequestListComponent);
    f.detectChanges();
    expectReq(http, 'GET', `${APPLICANT_V1}/onboardingRequests`).flush({ content: [makeRequest()], page: { totalElements: 1 } });
    await settle(f);
    expect(summary(await audit(f))).toEqual([]);
    const g = TestBed.createComponent(RequestCreateComponent);
    g.detectChanges();
    expectReq(http, 'GET', `${APPLICANT_V1}/onboardingProcedureTemplates`).flush([
      { id: 'tpl1', participantType: { id: 'pt1', value: 'CONSUMER' }, documentTemplates: [] },
    ]);
    await settle(g);
    expect(summary(await audit(g))).toEqual([]);
    const sel = (g.nativeElement as HTMLElement).querySelector('#participantType') as HTMLSelectElement;
    expect(sel.getAttribute('aria-label')).toBe('Participant type');
    expect(expectSelectNamesMatchLabels(g.nativeElement)).toBe(1);
    expect(expectSelectNamesMatchLabels(f.nativeElement)).toBe(2);
  });

  it('NOTARY list and detail with tabs (REG-006, REG-007)', async () => {
    const { http } = configure({ auth: { realm: 'management', roles: ['NOTARY'] } });
    const f = TestBed.createComponent(NotaryRequestListComponent);
    f.detectChanges();
    expectReq(http, 'GET', `${MANAGEMENT_V1}/onboardingStatus`).flush([]);
    expectReq(http, 'GET', `${MANAGEMENT_V1}/onboardingRequests`).flush({ content: [makeRequest()], page: { totalElements: 1 } });
    await settle(f);
    expect(summary(await audit(f))).toEqual([]);

    const g = TestBed.createComponent(NotaryRequestDetailComponent);
    g.componentRef.setInput('id', 'r1');
    g.detectChanges();
    expectReq(http, 'GET', `${MANAGEMENT_V1}/onboardingStatus`).flush([]);
    expectReq(http, 'GET', `${MANAGEMENT_V1}/onboardingRequests/r1`).flush(makeRequest());
    await settle(g);
    expect(summary(await audit(g))).toEqual([]);
  });

  it('template detail with documents and rules in edit mode', async () => {
    const { http } = configure({ config: { eidasEnabled: true }, auth: { realm: 'management', roles: ['T2IAA_M'] } });
    const f = TestBed.createComponent(TemplateDetailComponent);
    f.componentRef.setInput('templateId', 'tpl1');
    f.detectChanges();
    const T = `${MANAGEMENT_V1}/onboardingProcedureTemplates`;
    expectReq(http, 'GET', `${T}/tpl1`).flush({
      id: 'tpl1', participantType: { id: 'pt1', value: 'CONSUMER' }, description: 'x', expirationTimeframe: 3, expirationTimeframeTimeUnit: 'DAY',
      identityAttributes: [{ code: 'ATTR_A' }],
      documentTemplates: [
        { id: 'dt1', name: 'Statute', description: 'd', mandatory: true, mimeType: { id: 'm1' }, type: 'UPLOAD' },
        { id: 'de', name: 'eIDAS Document', description: 'e', mandatory: false, mimeType: { id: 'm1' }, type: 'EIDAS' },
      ],
    });
    expectReq(http, 'GET', `${MANAGEMENT_V1}/mimeTypes`).flush({ content: [{ id: 'm1', value: 'application/pdf' }] });
    expectReq(http, 'GET', `${T}/tpl1/validationRules`).flush({
      content: [{ id: 'r1', ruleType: 'COMPOSITE', name: 'All', description: 'c', validSince: '2026-01-01', rules: [
        { id: 'r2', ruleType: 'EIDAS', name: 'E', description: 'e', validSince: '2026-01-01', documentTemplate: { id: 'de' },
          eidasPersonType: 'NATURAL_PERSON', eidasAttribute: { id: 'a1' }, eidasAttributeCondition: 'IS_PRESENT' },
      ] }],
    });
    expectReq(http, 'GET', `${MANAGEMENT_V1}/eidasAttributes`).flush([{ id: 'a1', humanReadableName: 'Family name', personType: 'NATURAL_PERSON' }]);
    await settle(f);
    expect(summary(await audit(f))).toEqual([]);
    const c = f.componentInstance;
    c.editDocs();
    c.editRules();
    c.editDetails();
    await settle(f);
    // The child rule is a read-only row with icon buttons until it is selected.
    expect(summary(await audit(f))).toEqual([]);
    expect(expectSelectNamesMatchLabels(f.nativeElement)).toBe(4);
    c.selectRule('r2');
    await settle(f);
    expect(summary(await audit(f))).toEqual([]);
    expect(expectSelectNamesMatchLabels(f.nativeElement)).toBe(7);
    expectNamesStartWithVisibleText(f.nativeElement);
  });

  it('access denied page', async () => {
    configure({ auth: { realm: 'management', roles: [] } });
    const f = TestBed.createComponent(AccessDeniedComponent);
    f.detectChanges();
    expect((f.nativeElement as HTMLElement).textContent).toContain('You do not have the necessary permissions to access this page.');
    expect(summary(await audit(f))).toEqual([]);
  });
});

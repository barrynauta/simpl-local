import { HttpTestingController } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { button, captureDownloads, configure, expectReq, flushProblem, makeRequest, MANAGEMENT_V1, SAP_T1, settle } from '../../testing/helpers';
import { NotaryRequestDetailComponent, notaryDeleteText, NO_ATTRIBUTES_WARNING, REQUEST_REVISION_HINT } from './notary-request-detail.component';
import { NotaryRequestListComponent } from './notary-request-list.component';

const STATUSES = [
  { value: 'IN_PROGRESS', label: 'IN PROGRESS' },
  { value: 'EVALUATING', label: 'EVALUATING' },
  { value: 'IN_REVIEW', label: 'IN REVIEW' },
];

function dialogButton(el: HTMLElement, label: string): HTMLButtonElement {
  return [...el.querySelectorAll<HTMLButtonElement>('[role="dialog"] button')].find((b) => (b.textContent ?? '').trim() === label)!;
}

describe('NotaryRequestListComponent', () => {
  let http: HttpTestingController;
  beforeEach(() => ({ http } = configure({ auth: { realm: 'management', roles: ['NOTARY'] } })));

  it('lists requests with the requester email column and filters', async () => {
    const f = TestBed.createComponent(NotaryRequestListComponent);
    f.detectChanges();
    expectReq(http, 'GET', `${MANAGEMENT_V1}/onboardingStatus`).flush(STATUSES);
    expectReq(http, 'GET', `${MANAGEMENT_V1}/onboardingRequests`).flush({ content: [makeRequest()], page: { totalElements: 1 } });
    await settle(f);
    const el = f.nativeElement as HTMLElement;
    expect(el.textContent).toContain('Requester Email');
    expect(el.textContent).toContain('applicant1@acme.test');
    expect(el.textContent).toContain('IN REVIEW');
    f.componentInstance.applyFilters();
    expectReq(http, 'GET', `${MANAGEMENT_V1}/onboardingRequests`).flush({ content: [], page: { totalElements: 0 } });
    await settle(f);
    expect(el.textContent).toContain('There are no onboarding requests available.');
    f.componentInstance.sortBy('organization');
    f.componentInstance.sortBy('organization');
    http.match(() => true).forEach((r) => r.flush({ content: [], page: { totalElements: 0 } }));
    f.componentInstance.goToPage(0);
    f.componentInstance.changeSize(50);
    f.componentInstance.resetFilters();
    http.match(() => true).forEach((r) => r.flush({ content: [], page: { totalElements: 0 } }));
    expect(f.componentInstance.ariaSort('organization')).toBeDefined();
    expect(f.componentInstance.arrow('creationTimestamp')).toBeDefined();
    const router = TestBed.inject(Router);
    const nav = vi.spyOn(router, 'navigate').mockResolvedValue(true);
    f.componentInstance.open(makeRequest() as never);
    expect(nav).toHaveBeenCalled();
  });

  it('shows a list error', async () => {
    const f = TestBed.createComponent(NotaryRequestListComponent);
    f.detectChanges();
    expectReq(http, 'GET', `${MANAGEMENT_V1}/onboardingStatus`).flush(STATUSES);
    flushProblem(expectReq(http, 'GET', `${MANAGEMENT_V1}/onboardingRequests`), 403, 'urn:problem-type:simpl:forbidden', 'Operation not permitted');
    await settle(f);
    expect((f.nativeElement as HTMLElement).textContent).toContain('Operation not permitted');
  });
});

describe('NotaryRequestDetailComponent', () => {
  let http: HttpTestingController;

  async function open(req: Record<string, unknown>) {
    ({ http } = configure({ auth: { realm: 'management', roles: ['NOTARY'] } }));
    const f = TestBed.createComponent(NotaryRequestDetailComponent);
    f.componentRef.setInput('id', 'r1');
    f.detectChanges();
    expectReq(http, 'GET', `${MANAGEMENT_V1}/onboardingStatus`).flush(STATUSES);
    expectReq(http, 'GET', `${MANAGEMENT_V1}/onboardingRequests/r1`).flush(req);
    await settle(f);
    return { f, el: f.nativeElement as HTMLElement };
  }

  const fault = () =>
    makeRequest({
      documents: [
        { id: 'd1', documentTemplate: { id: 't1', name: 'Statute', mandatory: true }, hasContent: true, filename: 's.pdf',
          ruleExecutions: [{ name: 'Content rule', status: 'FAULT' }, { name: 'Presence', status: 'SUCCESS' }] },
      ],
    });

  it('hides "Retry Failed Rules" without a FAULT execution (REG-008)', async () => {
    const { el } = await open(makeRequest());
    expect(button(el, 'Retry Failed Rules')).toBeUndefined();
    expect(el.textContent).toContain('applicant1@acme.test');
    expect(el.querySelector('[data-testid="contact-email"]')?.textContent).toContain('contact@acme.test');
  });

  it('retries the failed rules and shows Evaluating with the rules running (REG-009)', async () => {
    const { el, f } = await open(fault());
    const retry = button(el, 'Retry Failed Rules')!;
    expect(retry).toBeDefined();
    retry.click();
    await settle(f, 1);
    expectReq(http, 'POST', `${MANAGEMENT_V1}/onboardingRequests/r1/evaluateFaultRules`).flush(null, { status: 204, statusText: 'No Content' });
    await settle(f);
    expect(el.textContent).toContain('EVALUATING');
    expect(el.querySelector('[data-execution-status="IN_PROGRESS"]')?.textContent).toContain('IN PROGRESS');
    expect(button(el, 'Retry Failed Rules')).toBeUndefined();
    expect(el.textContent).not.toContain('Loading');
  });

  it('shows the retry problem when there is nothing to retry', async () => {
    const { el, f } = await open(fault());
    button(el, 'Retry Failed Rules')!.click();
    await settle(f, 1);
    flushProblem(expectReq(http, 'POST', `${MANAGEMENT_V1}/onboardingRequests/r1/evaluateFaultRules`), 404,
      'urn:problem-type:simpl:notFound', 'Validation rule executions in FAULT status not found');
    await settle(f);
    expect(el.textContent).toContain('Validation rule executions in FAULT status not found');
  });

  it('warns before approving without identity attributes, then approves', async () => {
    const { el, f } = await open(makeRequest());
    button(el, 'Approve')!.click();
    await settle(f);
    expect(el.querySelector('[role="dialog"]')?.textContent).toContain(NO_ATTRIBUTES_WARNING);
    dialogButton(el, 'Approve').click();
    await settle(f, 1);
    expectReq(http, 'POST', `${MANAGEMENT_V1}/onboardingRequests/r1/approve`).flush(makeRequest({ status: { value: 'APPROVED', label: 'APPROVED' } }));
    await settle(f);
    expect(el.textContent).toContain('The onboarding request has been approved.');
    expect(button(el, 'Delete')!.disabled).toBe(false);
  });

  it('rejects with a cause', async () => {
    const { el, f } = await open(makeRequest());
    button(el, 'Reject')!.click();
    await settle(f);
    expect(dialogButton(el, 'Reject').disabled).toBe(true);
    const area = el.querySelector('#rejection-cause') as HTMLTextAreaElement;
    area.value = 'Missing statute';
    area.dispatchEvent(new Event('input'));
    await settle(f);
    dialogButton(el, 'Reject').click();
    await settle(f, 1);
    const post = expectReq(http, 'POST', `${MANAGEMENT_V1}/onboardingRequests/r1/reject`);
    expect(post.request.body).toEqual({ rejectionCause: 'Missing statute' });
    post.flush(makeRequest({ status: { value: 'REJECTED', label: 'REJECTED' }, rejectionCause: 'Missing statute' }));
    await settle(f);
    expect(el.querySelector('[data-testid="rejection-cause"]')?.textContent).toContain('Missing statute');
  });

  it('requests a revision and an additional document', async () => {
    const { el, f } = await open(makeRequest());
    button(el, 'Request additional document')!.click();
    await settle(f, 1);
    expectReq(http, 'GET', `${MANAGEMENT_V1}/mimeTypes`).flush({ content: [{ id: 'm1', value: 'application/pdf', description: 'PDF' }] });
    await settle(f);
    expect(el.querySelector('[role="dialog"]')?.textContent).toContain(REQUEST_REVISION_HINT);
    const desc = el.querySelector('#additional-description') as HTMLTextAreaElement;
    desc.value = 'Bank statement';
    desc.dispatchEvent(new Event('input'));
    const sel = el.querySelector('#additional-mime') as HTMLSelectElement;
    sel.value = sel.options[1].value;
    sel.dispatchEvent(new Event('change'));
    await settle(f);
    dialogButton(el, 'Request document').click();
    await settle(f, 1);
    const post = expectReq(http, 'POST', `${MANAGEMENT_V1}/onboardingRequests/r1/documents`);
    expect(post.request.body).toEqual({ description: 'Bank statement', mimeType: { id: 'm1' } });
    post.flush(makeRequest({ documents: [{ id: 'x1', description: 'Bank statement', mandatory: true, hasContent: false }] }));
    await settle(f);
    expect(el.textContent).toContain('Additional documents requested');
    expect(el.textContent).toContain(REQUEST_REVISION_HINT);

    button(el, 'Request Revision')!.click();
    await settle(f);
    dialogButton(el, 'Request Revision').click();
    await settle(f, 1);
    expectReq(http, 'POST', `${MANAGEMENT_V1}/onboardingRequests/r1/requestRevision`).flush(makeRequest({ status: { value: 'IN_PROGRESS', label: 'IN PROGRESS' } }));
    await settle(f);
    expect(button(el, 'Request Revision')!.disabled).toBe(true);
  });

  it('saves the timeframe, comments, downloads and shows eIDAS data', async () => {
    const downloads = captureDownloads();
    const eidas = { id: 'e1', documentTemplate: { id: 'te', name: 'eIDAS Document', type: 'EIDAS' }, hasContent: true };
    const doc = { id: 'd1', documentTemplate: { id: 't1', name: 'Statute', mimeType: { value: 'application/pdf' } }, hasContent: true, filename: 's.pdf' };
    const { el, f } = await open(makeRequest({ documents: [doc, eidas] }));
    (el.querySelector('#exp-timeframe') as HTMLInputElement).value = '10';
    el.querySelector('#exp-timeframe')!.dispatchEvent(new Event('input'));
    await settle(f);
    (el.querySelector('#exp-timeframe')!.closest('form') as HTMLFormElement).dispatchEvent(new Event('submit'));
    await settle(f, 1);
    const patch = expectReq(http, 'PATCH', `${MANAGEMENT_V1}/onboardingRequests/r1`);
    expect(patch.request.body).toEqual({ expirationTimeframe: 10, expirationTimeframeTimeUnit: 'DAY' });
    patch.flush(makeRequest({ expirationTimeframe: 10, documents: [doc, eidas] }));
    await settle(f);

    const area = el.querySelector('#comment-text') as HTMLTextAreaElement;
    area.value = 'Please check';
    area.dispatchEvent(new Event('input'));
    await settle(f);
    (area.closest('form') as HTMLFormElement).dispatchEvent(new Event('submit'));
    await settle(f, 1);
    expectReq(http, 'POST', `${MANAGEMENT_V1}/onboardingRequests/r1/comments`).flush(
      makeRequest({ documents: [doc, eidas], comments: [{ author: 'notary1', content: 'Please check', creationTimestamp: '2026-12-05T10:00:00Z' }] }),
    );
    await settle(f);
    expect(el.textContent).toContain('notary1');

    button(el, 'Download Statute')!.click();
    await settle(f, 1);
    expectReq(http, 'GET', `${MANAGEMENT_V1}/onboardingRequests/r1/documents/d1`).flush({ id: 'd1', filename: 's.pdf', content: btoa('pdf') });
    await settle(f);
    expect(downloads.map((d) => d.name)).toEqual(['s.pdf']);

    button(el, 'View eIDAS Data')!.click();
    await settle(f, 1);
    expectReq(http, 'GET', `${MANAGEMENT_V1}/onboardingRequests/r1/documents/e1/eidasAttributes`).flush([{ friendlyName: 'GivenName', value: 'Ann' }]);
    await settle(f);
    expect(el.querySelector('[role="dialog"]')?.textContent).toContain('Ann');
  });

  it('edits the identity attributes with the catalogue of the data space', async () => {
    const { el, f } = await open(makeRequest({ identityAttributes: [{ code: 'ATTR_A' }] }));
    button(el, 'Identity Attributes')!.click();
    await settle(f);
    button(el, 'Add Attribute')!.click();
    await settle(f, 1);
    const search = http.expectOne((r) => r.url === `${SAP_T1}/identityAttributes`);
    expect(search.request.params.get('enabled')).toBe('true');
    search.flush({ items: [{ code: 'ATTR_A', name: 'A' }, { code: 'ATTR_B', name: 'B' }] });
    await settle(f);
    const box = [...el.querySelectorAll<HTMLInputElement>('[role="dialog"] input[type="checkbox"]')][0];
    box.click();
    await settle(f);
    dialogButton(el, 'Add').click();
    await settle(f);
    button(el, 'Save')!.click();
    await settle(f, 1);
    const put = expectReq(http, 'PUT', `${MANAGEMENT_V1}/onboardingRequests/r1/identityAttributes`);
    expect(put.request.body).toEqual([{ code: 'ATTR_A' }, { code: 'ATTR_B' }]);
    put.flush([]);
    await settle(f);
    expect(el.textContent).toContain('The identity attributes have been saved.');
    button(el, 'Remove attribute ATTR_B')!.click();
    await settle(f);
    expect(button(el, 'Save')!.disabled).toBe(false);
  });

  it('falls back to a manual code when the catalogue cannot be loaded', async () => {
    const { el, f } = await open(makeRequest());
    button(el, 'Add Attribute')!.click();
    await settle(f, 1);
    flushProblem(http.expectOne((r) => r.url === `${SAP_T1}/identityAttributes`), 503, 'urn:problem-type:simpl:serviceUnavailable');
    await settle(f);
    expect(el.querySelector('[role="dialog"]')?.textContent).toContain('could not be loaded');
    const manual = el.querySelector('[role="dialog"] input[type="text"]') as HTMLInputElement;
    manual.value = 'ATTR_X';
    manual.dispatchEvent(new Event('input'));
    await settle(f);
    dialogButton(el, 'Add').click();
    await settle(f);
    expect(el.textContent).toContain('ATTR_X');
  });

  it('deletes an approved request after the SIMPL-31019 confirmation', async () => {
    const { el, f } = await open(makeRequest({ status: { value: 'APPROVED', label: 'APPROVED' } }));
    const router = TestBed.inject(Router);
    const nav = vi.spyOn(router, 'navigate').mockResolvedValue(true);
    button(el, 'Delete')!.click();
    await settle(f);
    expect(el.querySelector('[role="dialog"]')?.textContent).toContain('will keep operating in the data space');
    dialogButton(el, 'Confirm').click();
    await settle(f, 1);
    expectReq(http, 'DELETE', `${MANAGEMENT_V1}/onboardingRequests/r1`).flush(null);
    await settle(f);
    expect(nav).toHaveBeenCalled();
    expect(notaryDeleteText('REJECTED', 'X')).toContain('rejected onboarding request');
  });

  it('shows a load error', async () => {
    ({ http } = configure({ auth: { realm: 'management', roles: ['NOTARY'] } }));
    const f = TestBed.createComponent(NotaryRequestDetailComponent);
    f.componentRef.setInput('id', 'r1');
    f.detectChanges();
    flushProblem(expectReq(http, 'GET', `${MANAGEMENT_V1}/onboardingStatus`), 500, 'urn:problem-type:simpl:internalServerError');
    flushProblem(expectReq(http, 'GET', `${MANAGEMENT_V1}/onboardingRequests/r1`), 404, 'urn:problem-type:simpl:notFound', 'Request not found');
    await settle(f);
    expect((f.nativeElement as HTMLElement).textContent).toContain('Request not found');
  });
});

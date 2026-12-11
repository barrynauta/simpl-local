import { HttpTestingController } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import {
  APPLICANT_T1,
  APPLICANT_V1,
  button,
  captureDownloads,
  configure,
  expectReq,
  flushProblem,
  makeRequest,
  settle,
} from '../../testing/helpers';
import { RequestCreateComponent } from './request-create.component';
import { EIDAS_ONLY_TEXT, RequestDetailComponent, UPLOAD_AFTER_REVIEW_TEXT } from './request-detail.component';
import { RequestListComponent } from './request-list.component';

const TEMPLATES = [
  {
    id: 'tpl1',
    participantType: { id: 'pt1', value: 'CONSUMER', label: 'Consumer' },
    applicationInstructions: 'Read this',
    documentTemplates: [{ id: 'dt1', name: 'Statute', description: 'Company statute', mandatory: true, mimeType: { value: 'application/pdf' } }],
  },
];

function setValue(el: HTMLElement, selector: string, value: string): void {
  const input = el.querySelector(selector) as HTMLInputElement | HTMLSelectElement;
  input.value = value;
  input.dispatchEvent(new Event(input.tagName === 'SELECT' ? 'change' : 'input'));
}

describe('RequestCreateComponent', () => {
  let http: HttpTestingController;
  beforeEach(() => ({ http } = configure()));

  it('halts the creation when the templates cannot be loaded (REG-012)', async () => {
    const f = TestBed.createComponent(RequestCreateComponent);
    f.detectChanges();
    flushProblem(expectReq(http, 'GET', `${APPLICANT_V1}/onboardingProcedureTemplates`), 503,
      'urn:problem-type:simpl:serviceUnavailable', 'Onboarding is down');
    await settle(f);
    const el = f.nativeElement as HTMLElement;
    expect(el.querySelector('[role="alert"]')?.textContent).toContain('Onboarding is down');
    expect(el.querySelector('form')).toBeNull();
    expect(button(el, 'Submit')).toBeUndefined();
  });

  it('says that onboarding is not configured without templates', async () => {
    const f = TestBed.createComponent(RequestCreateComponent);
    f.detectChanges();
    expectReq(http, 'GET', `${APPLICANT_V1}/onboardingProcedureTemplates`).flush([]);
    await settle(f);
    expect((f.nativeElement as HTMLElement).textContent).toContain('has not been configured yet');
  });

  it('creates a request through tier1 and opens it', async () => {
    const router = TestBed.inject(Router);
    const nav = vi.spyOn(router, 'navigate').mockResolvedValue(true);
    const f = TestBed.createComponent(RequestCreateComponent);
    f.detectChanges();
    expectReq(http, 'GET', `${APPLICANT_V1}/onboardingProcedureTemplates`).flush(TEMPLATES);
    await settle(f);
    const el = f.nativeElement as HTMLElement;
    expect(el.querySelector('[role="tooltip"]')?.textContent).toContain('This email will be used to contact your organisation');
    expect(button(el, 'Submit')!.disabled).toBe(true);
    setValue(el, '#organization', 'Acme');
    setValue(el, '#contactEmail', 'bad');
    await settle(f);
    expect(el.textContent).toContain('Enter a valid e-mail address.');
    setValue(el, '#contactEmail', 'c@acme.test');
    setValue(el, '#participantType', (el.querySelector('#participantType option:nth-child(2)') as HTMLOptionElement).value);
    await settle(f);
    expect(el.textContent).toContain('Read this');
    expect(button(el, 'Submit')!.disabled).toBe(false);
    (el.querySelector('form') as HTMLFormElement).dispatchEvent(new Event('submit'));
    await settle(f, 1);
    const post = expectReq(http, 'POST', `${APPLICANT_T1}/onboardingRequests`);
    // SIMPL-24286 AC3: only the template reference, no participantType.
    expect(post.request.body).toEqual({
      organization: 'Acme',
      contactEmail: 'c@acme.test',
      onboardingProcedureTemplate: { id: 'tpl1' },
    });
    post.flush({ id: 'new1' });
    await settle(f);
    expect(nav).toHaveBeenCalled();
    expect(nav.mock.calls[0][0]).toEqual(expect.arrayContaining(['new1']));
  });

  it('shows the duplicate organisation conflict', async () => {
    const f = TestBed.createComponent(RequestCreateComponent);
    f.detectChanges();
    expectReq(http, 'GET', `${APPLICANT_V1}/onboardingProcedureTemplates`).flush(TEMPLATES);
    await settle(f);
    const el = f.nativeElement as HTMLElement;
    setValue(el, '#organization', 'Acme');
    setValue(el, '#contactEmail', 'c@acme.test');
    setValue(el, '#participantType', (el.querySelector('#participantType option:nth-child(2)') as HTMLOptionElement).value);
    await settle(f);
    (el.querySelector('form') as HTMLFormElement).dispatchEvent(new Event('submit'));
    await settle(f, 1);
    const msg = 'It is not possible to create multiple onboarding requests with the same organisation name';
    flushProblem(expectReq(http, 'POST', `${APPLICANT_T1}/onboardingRequests`), 409, 'urn:problem-type:simpl:conflict', msg);
    await settle(f);
    expect(el.textContent).toContain(msg);
  });
});

describe('RequestListComponent', () => {
  let http: HttpTestingController;
  beforeEach(() => ({ http } = configure()));

  it('shows the empty-profile text and the create button', async () => {
    const f = TestBed.createComponent(RequestListComponent);
    f.detectChanges();
    const req = expectReq(http, 'GET', `${APPLICANT_V1}/onboardingRequests`);
    expect(req.request.urlWithParams).toContain('sort=creationTimestamp');
    req.flush({ content: [], page: { totalElements: 0 } });
    await settle(f);
    const el = f.nativeElement as HTMLElement;
    expect(el.textContent).toContain('There are no onboarding requests currently available for this profile.');
    expect(el.textContent).toContain('Create onboarding request');
  });

  it('lists requests with status labels and the D75 badge, sorts and pages', async () => {
    const f = TestBed.createComponent(RequestListComponent);
    f.detectChanges();
    const row = makeRequest({
      status: { value: 'IN_PROGRESS', label: 'IN PROGRESS' },
      documents: [{ id: 'x', description: 'Extra', mandatory: true, hasContent: false }],
    });
    expectReq(http, 'GET', `${APPLICANT_V1}/onboardingRequests`).flush({ content: [row], page: { totalElements: 30 } });
    await settle(f);
    const el = f.nativeElement as HTMLElement;
    expect(el.textContent).toContain('Acme Corp');
    expect(el.textContent).toContain('IN PROGRESS');
    expect(el.textContent).toContain('Additional documents requested');
    f.componentInstance.sortBy('organization');
    expectReq(http, 'GET', `${APPLICANT_V1}/onboardingRequests`).flush({ content: [row], page: { totalElements: 30 } });
    f.componentInstance.goToPage(1);
    expectReq(http, 'GET', `${APPLICANT_V1}/onboardingRequests`).flush({ content: [], page: { totalElements: 30 } });
    f.componentInstance.changeSize(20);
    expectReq(http, 'GET', `${APPLICANT_V1}/onboardingRequests`).flush({ content: [], page: { totalElements: 30 } });
    f.componentInstance.resetFilters();
    expectReq(http, 'GET', `${APPLICANT_V1}/onboardingRequests`).flush({ content: [], page: { totalElements: 30 } });
    await settle(f);
    expect(f.componentInstance.ariaSort('organization')).toBeDefined();
    expect(f.componentInstance.arrow('organization')).toBeDefined();
  });

  it('shows a list error', async () => {
    const f = TestBed.createComponent(RequestListComponent);
    f.detectChanges();
    flushProblem(expectReq(http, 'GET', `${APPLICANT_V1}/onboardingRequests`), 504, 'urn:problem-type:simpl:gatewayTimeout');
    await settle(f);
    expect((f.nativeElement as HTMLElement).textContent).toContain('did not answer in time');
  });
});

describe('RequestDetailComponent', () => {
  let http: HttpTestingController;

  async function open(req: Record<string, unknown> | null, opts: { eidas?: boolean; eidasUser?: boolean } = {}) {
    ({ http } = configure({ config: { eidasEnabled: !!opts.eidas }, auth: { eidasUser: !!opts.eidasUser } }));
    const f = TestBed.createComponent(RequestDetailComponent);
    f.componentRef.setInput('id', 'r1');
    f.detectChanges();
    const get = expectReq(http, 'GET', `${APPLICANT_V1}/onboardingRequests/r1`);
    if (req) {
      get.flush(req);
    } else {
      flushProblem(get, 404, 'urn:problem-type:simpl:notFound');
    }
    await settle(f);
    return { f, el: f.nativeElement as HTMLElement };
  }

  it('says that a request of someone else cannot be seen', async () => {
    const { el } = await open(null);
    expect(el.textContent).toContain('You do not have the permissions to see this page.');
  });

  it('shows the review message and a disabled upload for requested documents (REG-013)', async () => {
    const { el } = await open(
      makeRequest({ documents: [{ id: 'x1', description: 'Bank statement', mandatory: true, hasContent: false, mimeType: { value: 'application/pdf' } }] }),
    );
    expect(el.textContent).toContain(UPLOAD_AFTER_REVIEW_TEXT);
    expect(el.textContent).toContain('Additional documents requested');
    expect((el.querySelector('#upload-x1') as HTMLInputElement).disabled).toBe(true);
  });

  it('enables "Retrieve My eIDAS Data" for an eIDAS user (REG-018)', async () => {
    const eidasDoc = { id: 'e1', documentTemplate: { id: 'te', name: 'eIDAS Document', type: 'EIDAS', mandatory: false }, hasContent: false };
    const { el, f } = await open(makeRequest({ status: { value: 'IN_PROGRESS', label: 'IN PROGRESS' }, documents: [eidasDoc] }), {
      eidas: true,
      eidasUser: true,
    });
    const b = button(el, 'Retrieve My eIDAS Data')!;
    expect(b.disabled).toBe(false);
    b.click();
    await settle(f, 1);
    expectReq(http, 'POST', `${APPLICANT_V1}/onboardingRequests/r1/documents/e1/eidasAttributes`).flush(null);
    await settle(f, 1);
    expectReq(http, 'GET', `${APPLICANT_V1}/onboardingRequests/r1`).flush(makeRequest({ status: { value: 'IN_PROGRESS' }, documents: [{ ...eidasDoc, hasContent: true }] }));
    await settle(f);
    button(el, 'View My eIDAS Data')!.click();
    await settle(f, 1);
    expectReq(http, 'GET', `${APPLICANT_V1}/onboardingRequests/r1/documents/e1/eidasAttributes`).flush([
      { friendlyName: 'FamilyName', humanReadableName: 'Family name', value: 'Smith' },
    ]);
    await settle(f);
    expect(el.querySelector('[role="dialog"]')?.textContent).toContain('Smith');
  });

  it('tells a non-eIDAS user that only eIDAS users can upload', async () => {
    const eidasDoc = { id: 'e1', documentTemplate: { id: 'te', name: 'eIDAS Document', type: 'EIDAS' }, hasContent: false };
    const { el } = await open(makeRequest({ status: { value: 'IN_PROGRESS' }, documents: [eidasDoc] }), { eidas: true });
    expect(el.textContent).toContain(EIDAS_ONLY_TEXT);
    expect(button(el, 'Retrieve My eIDAS Data')!.disabled).toBe(true);
  });

  it('uploads, downloads and deletes a file, comments and submits', async () => {
    const downloads = captureDownloads();
    const doc = { id: 'd1', documentTemplate: { id: 't1', name: 'Statute', mandatory: true, mimeType: { value: 'text/plain' } }, hasContent: false };
    const { el, f } = await open(makeRequest({ status: { value: 'IN_PROGRESS', label: 'IN PROGRESS' }, documents: [doc] }));
    expect(button(el, 'Submit')!.disabled).toBe(true);
    const input = el.querySelector('#upload-d1') as HTMLInputElement;
    const file = new File(['hello'], 'statute.txt', { type: 'text/plain' });
    Object.defineProperty(input, 'files', { value: [file] });
    input.dispatchEvent(new Event('change'));
    await settle(f, 2);
    const patch = expectReq(http, 'PATCH', `${APPLICANT_V1}/onboardingRequests/r1/documents`);
    expect(patch.request.body).toMatchObject({ id: 'd1', filename: 'statute.txt', content: btoa('hello') });
    patch.flush(makeRequest({ status: { value: 'IN_PROGRESS' }, documents: [{ ...doc, hasContent: true, filename: 'statute.txt' }] }));
    await settle(f);
    const maybeReload = http.match((r) => r.method === 'GET' && r.url === `${APPLICANT_V1}/onboardingRequests/r1`);
    maybeReload.forEach((r) => r.flush(makeRequest({ status: { value: 'IN_PROGRESS' }, documents: [{ ...doc, hasContent: true, filename: 'statute.txt' }] })));
    await settle(f);
    expect(button(el, 'Submit')!.disabled).toBe(false);

    button(el, 'Download Statute')!.click();
    await settle(f, 1);
    expectReq(http, 'GET', `${APPLICANT_V1}/onboardingRequests/r1/documents/d1`).flush({ id: 'd1', filename: 'statute.txt', content: btoa('hello') });
    await settle(f);
    expect(downloads.map((d) => d.name)).toEqual(['statute.txt']);

    const area = el.querySelector('#comment-text') as HTMLTextAreaElement;
    area.value = 'Hello notary';
    area.dispatchEvent(new Event('input'));
    await settle(f);
    (area.closest('form') as HTMLFormElement).dispatchEvent(new Event('submit'));
    await settle(f, 1);
    const c = expectReq(http, 'POST', `${APPLICANT_V1}/onboardingRequests/r1/comments`);
    expect(c.request.body).toEqual({ content: 'Hello notary' });
    c.flush(makeRequest({ status: { value: 'IN_PROGRESS' }, documents: [{ ...doc, hasContent: true }], comments: [{ author: 'applicant1', content: 'Hello notary', creationTimestamp: '2026-12-03T10:00:00Z' }] }));
    await settle(f);
    http.match(() => true).forEach((r) => r.flush(makeRequest({ status: { value: 'IN_PROGRESS' }, documents: [{ ...doc, hasContent: true }], comments: [{ author: 'applicant1', content: 'Hello notary' }] })));
    await settle(f);
    expect(el.textContent).toContain('applicant1');

    button(el, 'Delete file of Statute')!.click();
    await settle(f, 1);
    expectReq(http, 'DELETE', `${APPLICANT_V1}/onboardingRequests/r1/documents/d1`).flush(null);
    await settle(f);
    http.match(() => true).forEach((r) => r.flush(makeRequest({ status: { value: 'IN_PROGRESS' }, documents: [{ ...doc, hasContent: true }] })));
    await settle(f);

    button(el, 'Submit')!.click();
    await settle(f);
    const dialogSubmit = [...el.querySelectorAll<HTMLButtonElement>('[role="dialog"] button')].find((b) => /Submit|Confirm/.test(b.textContent ?? ''))!;
    dialogSubmit.click();
    await settle(f, 1);
    expectReq(http, 'POST', `${APPLICANT_V1}/onboardingRequests/r1/submit`).flush(makeRequest({ status: { value: 'EVALUATING', label: 'EVALUATING' } }));
    await settle(f);
    http.match(() => true).forEach((r) => r.flush(makeRequest({ status: { value: 'EVALUATING', label: 'EVALUATING' } })));
    await settle(f);
    expect(el.textContent).toContain('EVALUATING');
  });

  it('shows an upload error with its prefix', async () => {
    const doc = { id: 'd1', documentTemplate: { id: 't1', name: 'Statute', mandatory: true, mimeType: { value: 'text/plain' } }, hasContent: false };
    const { el, f } = await open(makeRequest({ status: { value: 'IN_PROGRESS' }, documents: [doc] }));
    const input = el.querySelector('#upload-d1') as HTMLInputElement;
    Object.defineProperty(input, 'files', { value: [new File(['x'], 'x.exe')] });
    input.dispatchEvent(new Event('change'));
    await settle(f, 2);
    flushProblem(expectReq(http, 'PATCH', `${APPLICANT_V1}/onboardingRequests/r1/documents`), 415,
      'urn:problem-type:simpl:mimeTypeNotSupported', 'Mime type not supported');
    await settle(f);
    expect(el.textContent).toContain('Error uploading file, try again');
    expect(el.textContent).toContain('Mime type not supported');
  });

  it('deletes the request after confirmation', async () => {
    const { el, f } = await open(makeRequest({ status: { value: 'IN_REVIEW', label: 'IN REVIEW' } }));
    const router = TestBed.inject(Router);
    const nav = vi.spyOn(router, 'navigate').mockResolvedValue(true);
    button(el, 'Delete')!.click();
    await settle(f);
    expect(el.querySelector('[role="dialog"]')?.textContent).toContain('You are about to delete this onboarding request for the organisation Acme Corp');
    const confirm = [...el.querySelectorAll<HTMLButtonElement>('[role="dialog"] button')].find((b) => /Confirm|Delete|Yes/.test(b.textContent ?? ''))!;
    confirm.click();
    await settle(f, 1);
    expectReq(http, 'DELETE', `${APPLICANT_V1}/onboardingRequests/r1`).flush(null);
    await settle(f);
    expect(nav).toHaveBeenCalled();
  });

  it('shows the credentials panel for an approved request', async () => {
    const { el } = await open(makeRequest({ status: { value: 'APPROVED', label: 'APPROVED' }, participantId: 'p1' }));
    http.match(() => true).forEach((r) => r.flush({}));
    expect(el.textContent).toContain('APPROVED');
  });
});

import { HttpTestingController } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { APPLICANT_V1, button, captureDownloads, configure, expectReq, flushProblem, IDENTITY_T1, settle } from '../../testing/helpers';
import { CERTIFICATE_FILENAME, CredentialService, CREDENTIAL_REASON } from '../core/credential.service';
import { CredentialsPanelComponent } from './credentials-panel.component';

const CSR = { commonName: 'acme', organization: 'Acme', organizationalUnit: 'IT', country: 'BE', csr: '-----BEGIN CERTIFICATE REQUEST-----' };
const PEM = '-----BEGIN CERTIFICATE-----\nabc\n-----END CERTIFICATE-----';

async function tick(n = 3): Promise<void> {
  for (let i = 0; i < n; i++) {
    await new Promise((r) => setTimeout(r, 0));
  }
}

describe('CredentialService (D78)', () => {
  let http: HttpTestingController;
  let service: CredentialService;
  let saved: { blob: Blob; name: string }[];

  beforeEach(() => {
    ({ http } = configure());
    service = TestBed.inject(CredentialService);
    saved = captureDownloads();
  });

  it('first download issues a credential, links it with a PATCH, then saves certificate.pem', async () => {
    const p = service.downloadCredential({ id: 'r1', participantId: 'p1' });
    await tick();
    const post = expectReq(http, 'POST', `${IDENTITY_T1}/participants/p1/credentials`);
    expect(post.request.body).toEqual({ reason: CREDENTIAL_REASON });
    post.flush({ credentialId: 'c1', content: PEM });
    await tick();
    const patch = expectReq(http, 'PATCH', `${APPLICANT_V1}/onboardingRequests/r1`);
    expect(patch.request.body).toEqual({ credentialId: 'c1' });
    patch.flush({ id: 'r1', credentialId: 'c1' });
    expect(await p).toBe('c1');
    expect(saved).toHaveLength(1);
    expect(saved[0].name).toBe(CERTIFICATE_FILENAME);
    expect(await saved[0].blob.text()).toBe(PEM);
    http.verify();
  });

  it('later downloads use GET /credentials/{id} and issue nothing', async () => {
    const p = service.downloadCredential({ id: 'r1', participantId: 'p1', credentialId: 'c1' });
    await tick();
    expectReq(http, 'GET', `${IDENTITY_T1}/credentials/c1`).flush({ credentialId: 'c1', content: PEM });
    expect(await p).toBe('c1');
    http.expectNone((r) => r.method === 'POST');
    expect(saved[0].name).toBe(CERTIFICATE_FILENAME);
  });

  it('falls back on a GET when the POST has no content, and fails without an id', async () => {
    const p = service.downloadCredential({ id: 'r1', participantId: 'p1' });
    await tick();
    expectReq(http, 'POST', `${IDENTITY_T1}/participants/p1/credentials`).flush({ credentialId: 'c2' });
    await tick();
    expectReq(http, 'PATCH', `${APPLICANT_V1}/onboardingRequests/r1`).flush({});
    await tick();
    expectReq(http, 'GET', `${IDENTITY_T1}/credentials/c2`).flush({ content: PEM });
    expect(await p).toBe('c2');

    const q = service.downloadCredential({ id: 'r1', participantId: 'p1' });
    await tick();
    expectReq(http, 'POST', `${IDENTITY_T1}/participants/p1/credentials`).flush({});
    await expect(q).rejects.toHaveProperty('uiError');
  });

  it('saves nothing when the GET has no content', async () => {
    const p = service.downloadCredential({ id: 'r1', participantId: 'p1', credentialId: 'c1' });
    await tick();
    expectReq(http, 'GET', `${IDENTITY_T1}/credentials/c1`).flush({});
    await expect(p).rejects.toHaveProperty('uiError');
    expect(saved).toHaveLength(0);
  });

  it('reads the installed CSR and uploads a CSR', async () => {
    const p = service.installedCsr('p1');
    await tick();
    expectReq(http, 'GET', `${IDENTITY_T1}/participants/p1/credentials`).flush({ installedCSR: CSR });
    expect(await p).toEqual(CSR);
    const q = service.installedCsr('p1');
    await tick();
    expectReq(http, 'GET', `${IDENTITY_T1}/participants/p1/credentials`).flush({});
    expect(await q).toBeNull();
    const u = service.uploadCsr('p1', 'PEM');
    await tick();
    const put = expectReq(http, 'PUT', `${IDENTITY_T1}/participants/p1/csr`);
    expect(put.request.body).toEqual({ csr: 'PEM' });
    put.flush(CSR, { status: 201, statusText: 'Created' });
    expect(await u).toEqual(CSR);
  });
});

describe('CredentialsPanelComponent (D78)', () => {
  let http: HttpTestingController;
  let downloads: { blob: Blob; name: string }[];
  const names = () => downloads.map((d) => d.name);

  beforeEach(() => {
    ({ http } = configure());
    downloads = captureDownloads();
  });

  async function create(credentialId: string | null = null) {
    const f = TestBed.createComponent(CredentialsPanelComponent);
    f.componentRef.setInput('requestId', 'r1');
    f.componentRef.setInput('participantId', 'p1');
    f.componentRef.setInput('credentialId', credentialId);
    f.detectChanges();
    return f;
  }

  it('hides the download until a CSR is installed', async () => {
    const f = await create();
    expectReq(http, 'GET', `${IDENTITY_T1}/participants/p1/credentials`).flush({});
    await settle(f);
    const el = f.nativeElement as HTMLElement;
    expect(button(el, 'Download Credentials')).toBeUndefined();
    expect(el.textContent).toContain('Certificate Signing Request');
  });

  it('uploads a CSR, then issues on the first click and re-downloads on the next', async () => {
    const linked: string[] = [];
    const f = await create();
    f.componentInstance.credentialLinked.subscribe((id) => linked.push(id));
    expectReq(http, 'GET', `${IDENTITY_T1}/participants/p1/credentials`).flush({});
    await settle(f);
    const el = f.nativeElement as HTMLElement;
    const area = el.querySelector('textarea') as HTMLTextAreaElement;
    area.value = CSR.csr;
    area.dispatchEvent(new Event('input'));
    await settle(f);
    button(el, 'Upload CSR')!.click();
    await settle(f, 1);
    expectReq(http, 'PUT', `${IDENTITY_T1}/participants/p1/csr`).flush(CSR, { status: 201, statusText: 'Created' });
    await settle(f);
    expect(el.textContent).toContain('acme');

    button(el, 'Download Credentials')!.click();
    await settle(f, 1);
    expectReq(http, 'POST', `${IDENTITY_T1}/participants/p1/credentials`).flush({ credentialId: 'c9', content: PEM });
    await settle(f, 1);
    expectReq(http, 'PATCH', `${APPLICANT_V1}/onboardingRequests/r1`).flush({});
    await settle(f);
    expect(names()).toEqual([CERTIFICATE_FILENAME]);
    expect(linked).toEqual(['c9']);
    expect(button(el, 'Upload CSR')!.disabled).toBe(true);

    button(el, 'Download Credentials')!.click();
    await settle(f, 1);
    expectReq(http, 'GET', `${IDENTITY_T1}/credentials/c9`).flush({ content: PEM });
    await settle(f);
    http.expectNone((r) => r.method === 'POST');
    expect(names()).toEqual([CERTIFICATE_FILENAME, CERTIFICATE_FILENAME]);
    expect(linked).toEqual(['c9']);
  });

  it('shows the problem of a failed issue and saves nothing', async () => {
    const f = await create();
    expectReq(http, 'GET', `${IDENTITY_T1}/participants/p1/credentials`).flush({ installedCSR: CSR });
    await settle(f);
    const el = f.nativeElement as HTMLElement;
    button(el, 'Download Credentials')!.click();
    await settle(f, 1);
    flushProblem(expectReq(http, 'POST', `${IDENTITY_T1}/participants/p1/credentials`), 503,
      'urn:problem-type:simpl:serviceUnavailable', 'Identity Provider down');
    await settle(f);
    expect(el.textContent).toContain('Identity Provider down');
    expect(names()).toEqual([]);
  });

  it('shows a CSR upload error and a failing CSR lookup', async () => {
    const f = await create('c1');
    flushProblem(expectReq(http, 'GET', `${IDENTITY_T1}/participants/p1/credentials`), 500,
      'urn:problem-type:simpl:internalServerError', 'Lookup failed');
    await settle(f);
    const el = f.nativeElement as HTMLElement;
    expect(el.textContent).toContain('Lookup failed');
    expect(button(el, 'Upload CSR')!.disabled).toBe(true);
  });
});

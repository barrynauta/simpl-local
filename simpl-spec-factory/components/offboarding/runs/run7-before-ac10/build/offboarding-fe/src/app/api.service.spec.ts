import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ApiService, asApiError } from './api.service';
import { AuthService, SESSION } from './auth.service';
import { authInterceptor } from './auth.interceptor';
import { APP_CONFIG, DEFAULT_CONFIG, REREAD_TIMEOUT_MS, UI_TIMEOUT_MS } from './config';
import { session } from './testing';
import { TimeoutError } from 'rxjs';
import { HttpErrorResponse } from '@angular/common/http';

function setup(timeouts = { ui: 75_000, reread: 15_000 }) {
  TestBed.configureTestingModule({
    providers: [
      provideHttpClient(withInterceptors([authInterceptor])),
      provideHttpClientTesting(),
      { provide: APP_CONFIG, useValue: DEFAULT_CONFIG },
      { provide: SESSION, useValue: session() },
      { provide: UI_TIMEOUT_MS, useValue: timeouts.ui },
      { provide: REREAD_TIMEOUT_MS, useValue: timeouts.reread },
    ],
  });
  return { api: TestBed.inject(ApiService), http: TestBed.inject(HttpTestingController) };
}
const flush = () => new Promise((r) => setTimeout(r, 0));

describe('ApiService', () => {
  afterEach(() => TestBed.inject(HttpTestingController).verify());

  it('lists participants with statuses once per value and page minus 1 (A32, C15)', async () => {
    const { api, http } = setup();
    api.listParticipants(['ACTIVE', 'OFFBOARDED'], 2).subscribe();
    await flush();
    const req = http.expectOne((r) => r.url === '/tier1/v2/participants');
    expect(req.request.params.getAll('statuses')).toEqual(['ACTIVE', 'OFFBOARDED']);
    expect(req.request.params.get('page')).toBe('1');
    expect(req.request.params.get('pageSize')).toBe('10');
    req.flush({ items: [], total: 0 });
  });

  it('sends the bearer token and a correlation id on both bases, and not on other urls', async () => {
    const { api, http } = setup();
    api.getParticipant('p-1').subscribe();
    await flush();
    const own = http.expectOne('/tier1/v2/participants/p-1');
    expect(own.request.headers.get('Authorization')).toBe('Bearer tok');
    expect(own.request.headers.get('X-Correlation-Id')).toBeTruthy();
    own.flush({});
    api.offboard('p-1', 'a reason that is long enough').subscribe();
    await flush();
    const offb = http.expectOne('/v1/participants/p-1/offboardings');
    expect(offb.request.method).toBe('POST');
    expect(offb.request.body).toEqual({ reason: 'a reason that is long enough' });
    expect(offb.request.headers.get('Authorization')).toBe('Bearer tok');
    offb.flush({});
    TestBed.inject(HttpClient).get('/config.json').subscribe();
    const other = http.expectOne('/config.json');
    expect(other.request.headers.has('Authorization')).toBe(false);
    other.flush({});
  });

  it('calls the forced request operations of the contract', async () => {
    const { api, http } = setup();
    api.createForcedRequest('p', 'r'.repeat(20)).subscribe();
    api.listPendingForcedRequests('p').subscribe((items) => expect(items).toEqual([{ id: 'x' }]));
    api.confirmForcedRequest('p', 'q').subscribe();
    api.cancelForcedRequest('p', 'q').subscribe();
    api.getOffboarding('p', 'o').subscribe();
    await flush();
    http.expectOne({ method: 'POST', url: '/v1/participants/p/forcedOffboardingRequests' }).flush({});
    const list = http.expectOne((r) => r.url === '/v1/participants/p/forcedOffboardingRequests' && r.method === 'GET');
    expect(list.request.params.get('states')).toBe('PENDING');
    list.flush({ items: [{ id: 'x' }] });
    http.expectOne({ method: 'POST', url: '/v1/participants/p/forcedOffboardingRequests/q/confirmation' }).flush({});
    http.expectOne({ method: 'POST', url: '/v1/participants/p/forcedOffboardingRequests/q/cancellation' }).flush({});
    http.expectOne({ method: 'GET', url: '/v1/participants/p/offboardings/o' }).flush({});
  });

  it('calls the credential operations of the Identity Provider', async () => {
    const { api, http } = setup();
    api.setCredentialStatus('c1', 'REVOKED', 'why').subscribe();
    api.renewCredential('p', 'why').subscribe();
    await flush();
    const patch = http.expectOne({ method: 'PATCH', url: '/tier1/v2/credentials/c1' });
    expect(patch.request.body).toEqual({ status: 'REVOKED', reason: 'why' });
    patch.flush({});
    http.expectOne({ method: 'POST', url: '/tier1/v2/participants/p/credentials' }).flush({});
  });

  it('gives up on the off-boarding call after the UI limit (U4)', async () => {
    jest.useFakeTimers();
    try {
      const { api, http } = setup({ ui: 75_000, reread: 15_000 });
      let error: unknown;
      api.offboard('p', 'r'.repeat(20)).subscribe({ error: (e) => (error = e) });
      await jest.advanceTimersByTimeAsync(0);
      const req = http.expectOne('/v1/participants/p/offboardings');
      await jest.advanceTimersByTimeAsync(74_999);
      expect(error).toBeUndefined();
      await jest.advanceTimersByTimeAsync(1);
      expect(error).toBeInstanceOf(TimeoutError);
      expect(req.cancelled).toBe(true);
    } finally {
      jest.useRealTimers();
    }
  });

  it('gives up on the participant read after an error after its own limit', async () => {
    jest.useFakeTimers();
    try {
      const { api, http } = setup({ ui: 75_000, reread: 100 });
      let error: unknown;
      api.rereadParticipant('p').subscribe({ error: (e) => (error = e) });
      await jest.advanceTimersByTimeAsync(0);
      http.expectOne('/tier1/v2/participants/p');
      await jest.advanceTimersByTimeAsync(100);
      expect(error).toBeInstanceOf(TimeoutError);
    } finally {
      jest.useRealTimers();
    }
  });

  it('refreshes via the session before the call', async () => {
    const { api, http } = setup();
    const auth = TestBed.inject(AuthService);
    const spy = jest.spyOn(auth, 'freshToken');
    api.getParticipant('p').subscribe();
    await flush();
    http.expectOne('/tier1/v2/participants/p').flush({});
    expect(spy).toHaveBeenCalled();
  });
});

describe('asApiError', () => {
  it('turns failures into API errors', () => {
    expect(asApiError(new TimeoutError())).toEqual({ status: 0, code: null, timedOut: true });
    expect(asApiError(new Error('x'))).toEqual({ status: 0, code: null });
    const http = new HttpErrorResponse({
      status: 409,
      error: { type: 'urn:problem-type:simpl:offboarding:resourceInUse', instance: 'urn:uuid:1' },
    });
    expect(asApiError(http)).toMatchObject({ status: 409, code: 'resourceInUse', instance: 'urn:uuid:1' });
    expect(asApiError(new HttpErrorResponse({ status: 502, error: '<html>' }))).toMatchObject({
      status: 502,
      code: null,
    });
  });
});

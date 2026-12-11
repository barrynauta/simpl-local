import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ApiService, authInterceptor } from './api.service';
import { AuthService } from './auth.service';
import { setConfig } from './config';
import { leaveGuard } from './routes';
import { RunningService } from './running.service';

describe('ApiService', () => {
  let http: HttpTestingController;
  let api: ApiService;
  beforeEach(() => {
    setConfig({ keycloakUrl: '', realm: 'simpl', clientId: 'offboarding-ui', apiBase: '/v1', idpBase: '/tier1/v2' });
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        { provide: AuthService, useValue: { token: () => Promise.resolve('tok') } },
      ],
    });
    http = TestBed.inject(HttpTestingController);
    api = TestBed.inject(ApiService);
  });
  afterEach(() => http.verify());

  const flush = async (url: string | ((r: { url: string }) => boolean)) => {
    await new Promise((r) => setTimeout(r, 0));
    return http.expectOne(url as never);
  };

  it('lists participants with the published paging and one statuses parameter per value', async () => {
    api.listParticipants(['ACTIVE', 'OFFBOARDING'], 2).subscribe();
    const r = await flush((x) => x.url === '/tier1/v2/participants');
    expect(r.request.params.get('page')).toBe('2');
    expect(r.request.params.get('pageSize')).toBe('10');
    expect(r.request.params.getAll('statuses')).toEqual(['ACTIVE', 'OFFBOARDING']);
    expect(r.request.headers.get('Authorization')).toBe('Bearer tok');
    r.flush({});
  });

  it('calls the Offboarding operations on /v1', async () => {
    const calls: [() => unknown, string, string][] = [
      [() => api.offboard('p', 'why'), 'POST', '/v1/participants/p/offboardings'],
      [() => api.getOffboarding('p', 'o'), 'GET', '/v1/participants/p/offboardings/o'],
      [() => api.createForcedRequest('p', 'why'), 'POST', '/v1/participants/p/forcedOffboardingRequests'],
      [() => api.confirmForced('p', 'r'), 'POST', '/v1/participants/p/forcedOffboardingRequests/r/confirmation'],
      [() => api.cancelForced('p', 'r'), 'POST', '/v1/participants/p/forcedOffboardingRequests/r/cancellation'],
      [() => api.getParticipant('p'), 'GET', '/tier1/v2/participants/p'],
      [() => api.updateCredential('c', 'REVOKED', 'why'), 'PATCH', '/tier1/v2/credentials/c'],
      [() => api.createCredential('p'), 'POST', '/tier1/v2/participants/p/credentials'],
    ];
    for (const [fn, method, url] of calls) {
      (fn() as { subscribe: () => void }).subscribe();
      const r = await flush(url);
      expect(r.request.method).toBe(method);
      r.flush({});
    }
    api.listPendingForced('p').subscribe();
    const r = await flush((x) => x.url === '/v1/participants/p/forcedOffboardingRequests');
    expect(r.request.params.get('states')).toBe('PENDING');
    r.flush({ items: [] });
  });
});

describe('leaveGuard', () => {
  it('asks before in-app navigation while an off-boarding runs', () => {
    const running = TestBed.inject(RunningService);
    const confirm = jest.spyOn(window, 'confirm').mockReturnValue(false);
    expect(TestBed.runInInjectionContext(() => leaveGuard({} as never, {} as never, {} as never, {} as never))).toBe(
      true
    );
    running.running.set(true);
    expect(TestBed.runInInjectionContext(() => leaveGuard({} as never, {} as never, {} as never, {} as never))).toBe(
      false
    );
    expect(confirm).toHaveBeenCalledWith(expect.stringContaining('An off-boarding is running'));
    const ev = new Event('beforeunload', { cancelable: true });
    window.dispatchEvent(ev);
    expect(ev.defaultPrevented).toBe(true);
    running.running.set(false);
  });
});

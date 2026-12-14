import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import Keycloak from 'keycloak-js';
import { ApiService } from './api.service';
import { AuthService } from './auth.service';
import { APP_CONFIG, DEFAULT_CONFIG, loadConfig } from './config';
import { correlationInterceptor } from './correlation.interceptor';
import { ListStateService } from './list-state.service';
import { isValidReason } from './models';
import { RunningService, leaveGuard } from './running.service';
import { TextsService } from './texts.service';
import { bearerConditions } from '../app.config';

describe('TextsService', () => {
  const texts = new TextsService();
  it('fills placeholders and keeps unknown ones', () => {
    expect(texts.t('offb.confirm.title', { organization: 'ACME' })).toBe('Off-board ACME?');
    expect(texts.t('offb.confirm.title')).toBe('Off-board {organization}?');
    expect(texts.t('no.such.key')).toBe('no.such.key');
    expect(texts.has('participants.list.title')).toBe(true);
    expect(texts.t('participants.action.renew')).toBe('Renew');
  });
});

describe('reason rule', () => {
  it('needs 20 to 2000 characters and not only spaces', () => {
    expect(isValidReason('')).toBe(false);
    expect(isValidReason('short reason')).toBe(false);
    expect(isValidReason(' '.repeat(25))).toBe(false);
    expect(isValidReason('a'.repeat(20))).toBe(true);
    expect(isValidReason('a'.repeat(2001))).toBe(false);
  });
});

describe('loadConfig', () => {
  it('merges config.json over the defaults', async () => {
    const fetcher = jest.fn().mockResolvedValue({
      ok: true,
      json: () => Promise.resolve({ keycloakUrl: 'http://kc:8080', realm: ' ', apiBase: 42 }),
    });
    const config = await loadConfig(fetcher as unknown as typeof fetch);
    expect(config).toEqual({ ...DEFAULT_CONFIG, keycloakUrl: 'http://kc:8080' });
  });

  it('falls back to the defaults when the file is missing or broken', async () => {
    expect(await loadConfig(jest.fn().mockResolvedValue({ ok: false }) as unknown as typeof fetch)).toEqual(
      DEFAULT_CONFIG,
    );
    expect(await loadConfig(jest.fn().mockRejectedValue(new Error('x')) as unknown as typeof fetch)).toEqual(
      DEFAULT_CONFIG,
    );
  });
});

describe('bearer conditions', () => {
  it('match the two API bases only', () => {
    const [api, idp] = bearerConditions(DEFAULT_CONFIG);
    expect(api.urlPattern.test('/v1/participants/x/offboardings')).toBe(true);
    expect(idp.urlPattern.test('/tier1/v2/participants?page=0')).toBe(true);
    expect(api.urlPattern.test('http://evil.example/v1/x')).toBe(false);
    expect(idp.urlPattern.test('/v10/x')).toBe(false);
  });
});

describe('AuthService', () => {
  function withToken(token: unknown): AuthService {
    const keycloak = { tokenParsed: token, login: jest.fn().mockResolvedValue(undefined) };
    TestBed.resetTestingModule();
    TestBed.configureTestingModule({ providers: [AuthService, { provide: Keycloak, useValue: keycloak }] });
    return TestBed.inject(AuthService);
  }

  it('reads IATTR_M from the realm roles', () => {
    const auth = withToken({ sub: 's1', preferred_username: 'operator1', realm_access: { roles: ['IATTR_M'] } });
    expect(auth.canManage()).toBe(true);
    expect(auth.identities()).toEqual(['s1', 'operator1']);
    expect(auth.userName()).toBe('operator1');
    expect(auth.roleLabel()).toBe('IATTR_M');
  });

  it('reads IATTR_M as a client role of offboarding-be (E114)', () => {
    const auth = withToken({ sub: 's2', resource_access: { 'offboarding-be': { roles: ['IATTR_M'] } } });
    expect(auth.canManage()).toBe(true);
  });

  it('gives a read-only user no manage right', () => {
    const auth = withToken({ name: 'Nora Notary', realm_access: { roles: ['offline_access', 'NOTARY'] } });
    expect(auth.canManage()).toBe(false);
    expect(auth.roleLabel()).toBe('NOTARY');
    expect(auth.userName()).toBe('Nora Notary');
  });

  it('works without a token and sends the user to the Keycloak login', () => {
    const auth = withToken(undefined);
    expect(auth.roles()).toEqual([]);
    expect(auth.roleLabel()).toBe('');
    expect(auth.userName()).toBe('');
    auth.login();
    const keycloak = TestBed.inject(Keycloak) as unknown as { login: jest.Mock };
    expect(keycloak.login).toHaveBeenCalled();
  });
});

describe('RunningService and leave guard', () => {
  let service: RunningService;
  beforeEach(() => {
    TestBed.resetTestingModule();
    service = TestBed.inject(RunningService);
  });

  it('lets navigation go when nothing runs', () => {
    expect(TestBed.runInInjectionContext(() => leaveGuard(null, null as never, null as never, null as never))).toBe(
      true,
    );
  });

  it('asks with the leave warning while an off-boarding runs (U3, m32)', () => {
    service.running.set(true);
    const confirm = jest.spyOn(window, 'confirm').mockReturnValue(false);
    expect(service.confirmLeave()).toBe(false);
    expect(confirm).toHaveBeenCalledWith(
      'An off-boarding is running. If you leave this page, you will not see its result. Leave anyway?',
    );
    confirm.mockRestore();
  });

  it('makes the browser ask before reload while running', () => {
    const event = new Event('beforeunload', { cancelable: true }) as BeforeUnloadEvent;
    service.onBeforeUnload(event);
    expect(event.defaultPrevented).toBe(false);
    service.running.set(true);
    service.onBeforeUnload(event);
    expect(event.defaultPrevented).toBe(true);
  });
});

describe('ListStateService', () => {
  it('keeps the list query for the back link', () => {
    const state = new ListStateService();
    state.save({ statuses: ['OFFBOARDED'], page: 2 });
    expect(new ListStateService().query()).toEqual({ statuses: ['OFFBOARDED'], page: 2 });
    sessionStorage.setItem('offboarding-fe.list-query', '{broken');
    expect(state.query()).toEqual({});
  });
});

describe('ApiService and correlation id', () => {
  let api: ApiService;
  let http: HttpTestingController;
  beforeEach(() => {
    TestBed.resetTestingModule();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([correlationInterceptor])),
        provideHttpClientTesting(),
        { provide: APP_CONFIG, useValue: { ...DEFAULT_CONFIG, apiBase: '/v1/', idpBase: '/tier1/v2' } },
      ],
    });
    api = TestBed.inject(ApiService);
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => http.verify());

  it('lists participants with paging and statuses', () => {
    api.listParticipants(['OFFBOARDING', 'OFFBOARDED'], 1).subscribe();
    const req = http.expectOne((r) => r.url === '/tier1/v2/participants');
    expect(req.request.params.get('page')).toBe('1');
    expect(req.request.params.get('pageSize')).toBe('10');
    expect(req.request.params.getAll('statuses')).toEqual(['OFFBOARDING', 'OFFBOARDED']);
    expect(req.request.headers.get('X-Correlation-Id')).toBeTruthy();
    req.flush({ items: [] });
  });

  it('calls every operation on its path', () => {
    api.getParticipant('p1').subscribe();
    http.expectOne('/tier1/v2/participants/p1').flush({});
    api.updateCredential('c1', 'SUSPENDED').subscribe();
    const patch = http.expectOne('/tier1/v2/credentials/c1');
    expect(patch.request.method).toBe('PATCH');
    expect(patch.request.body.status).toBe('SUSPENDED');
    patch.flush({});
    api.renewCredential('p1').subscribe();
    http.expectOne('/tier1/v2/participants/p1/credentials').flush({});
    api.offboard('p1', 'r'.repeat(20)).subscribe();
    const post = http.expectOne('/v1/participants/p1/offboardings');
    expect(post.request.body).toEqual({ reason: 'r'.repeat(20) });
    post.flush({});
    api.getOffboarding('p1', 'o1').subscribe();
    http.expectOne('/v1/participants/p1/offboardings/o1').flush({});
    api.listForcedRequests('p1').subscribe();
    http.expectOne('/v1/participants/p1/forcedOffboardingRequests?states=PENDING').flush({ items: [] });
    api.createForcedRequest('p1', 'r'.repeat(20)).subscribe();
    http.expectOne('/v1/participants/p1/forcedOffboardingRequests').flush({});
    api.confirmForcedRequest('p1', 'q1').subscribe();
    const confirm = http.expectOne('/v1/participants/p1/forcedOffboardingRequests/q1/confirmation');
    expect(confirm.request.body).toBeNull();
    confirm.flush({});
    api.cancelForcedRequest('p1', 'q1').subscribe();
    http.expectOne('/v1/participants/p1/forcedOffboardingRequests/q1/cancellation').flush({});
  });

  it('keeps a correlation id that is already set', () => {
    TestBed.inject(HttpClient)
      .get('/v1/x', { headers: { 'X-Correlation-Id': 'given' } })
      .subscribe();
    expect(http.expectOne('/v1/x').request.headers.get('X-Correlation-Id')).toBe('given');
  });
});

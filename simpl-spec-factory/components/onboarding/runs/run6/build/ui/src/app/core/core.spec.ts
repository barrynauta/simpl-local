import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { authStub, TEST_CONFIG } from '../../testing/helpers';
import { requireRealm, requireRole } from './auth.guards';
import { realmForUrl, authInterceptor } from './auth.interceptor';
import { AuthService, KeycloakLike, realmForPath } from './auth.service';
import { apiBases, APP_CONFIG, DEFAULT_CONFIG, loadRuntimeConfig, normaliseConfig, parseBoolean } from './config';

describe('config', () => {
  it('normalises the env var keys and trims trailing slashes', () => {
    const c = normaliseConfig({
      EIDAS_ENABLED: 'true',
      KEYCLOAK_URL: 'http://kc/auth/',
      API_URL: 'http://localhost:8394/',
      APPLICANT_API_PREFIX: '',
      MANAGEMENT_API_PREFIX: '',
      IDENTITY_API_PREFIX: '',
      SAP_API_PREFIX: '',
      REQUEST_TIMEOUT_MS: '5000',
    });
    expect(c.eidasEnabled).toBe(true);
    expect(c.keycloakUrl).toBe('http://kc/auth');
    expect(c.requestTimeoutMs).toBe(5000);
    expect(apiBases(c).applicantV1).toBe('http://localhost:8394/v1');
    expect(apiBases(c).managementV1).toBe('http://localhost:8394/v1');
    expect(apiBases(c).identityTier1).toBe('http://localhost:8394/tier1/v2');
  });

  it('keeps defaults for missing or bad values', () => {
    const c = normaliseConfig({ REQUEST_TIMEOUT_MS: 'x', EIDAS_ENABLED: 'maybe' });
    expect(c).toEqual(DEFAULT_CONFIG);
    expect(apiBases(c).applicantTier1).toBe('http://localhost:8396/onboardingApplicantApi/tier1/v2');
    expect(apiBases(c).sapTier1).toBe('http://localhost:8396/sapApi/tier1/v2');
  });

  it('parses booleans', () => {
    expect(parseBoolean(true, false)).toBe(true);
    expect(parseBoolean('YES', false)).toBe(true);
    expect(parseBoolean('0', true)).toBe(false);
    expect(parseBoolean(3, true)).toBe(true);
  });

  it('loads config.json without cache and falls back on errors', async () => {
    const ok = vi.fn(async () => new Response(JSON.stringify({ EIDAS_ENABLED: 'true' }), { status: 200 }));
    expect((await loadRuntimeConfig(ok as unknown as typeof fetch)).eidasEnabled).toBe(true);
    expect(ok).toHaveBeenCalledWith('assets/config.json', { cache: 'no-store' });
    const missing = vi.fn(async () => new Response('', { status: 404 }));
    expect(await loadRuntimeConfig(missing as unknown as typeof fetch)).toEqual(DEFAULT_CONFIG);
    const broken = vi.fn(async () => {
      throw new Error('down');
    });
    expect(await loadRuntimeConfig(broken as unknown as typeof fetch)).toEqual(DEFAULT_CONFIG);
  });
});

describe('realmForPath', () => {
  it('maps the areas', () => {
    expect(realmForPath('/onboarding/administration/x')).toBe('management');
    expect(realmForPath('/onboarding/application/onboarding-requests')).toBe('applicant');
    expect(realmForPath('/onboarding/application/info/')).toBeNull();
    expect(realmForPath('/')).toBeNull();
  });
});

describe('realmForUrl', () => {
  const c = TEST_CONFIG;
  it('chooses the realm by gateway prefix', () => {
    expect(realmForUrl(`${c.apiUrl}/onboardingManagementApi/v1/x`, c, 'applicant')).toBe('management');
    expect(realmForUrl(`${c.apiUrl}/sapApi/tier1/v2/identityAttributes`, c, 'applicant')).toBe('management');
    expect(realmForUrl(`${c.apiUrl}/onboardingApplicantApi/v1/x`, c, 'management')).toBe('applicant');
    expect(realmForUrl(`${c.apiUrl}/identityApplicantApi/tier1/v2/credentials/1`, c, 'management')).toBe('applicant');
  });

  it('uses the active realm with empty prefixes and ignores other origins', () => {
    const direct = { ...c, applicantApiPrefix: '', managementApiPrefix: '', identityApiPrefix: '', sapApiPrefix: '' };
    expect(realmForUrl(`${c.apiUrl}/v1/onboardingRequests`, direct, 'management')).toBe('management');
    expect(realmForUrl('http://elsewhere/v1', c, 'applicant')).toBeNull();
  });
});

describe('authInterceptor', () => {
  it('adds the bearer token of the realm and leaves other origins alone', async () => {
    const auth = authStub({ realm: 'applicant' });
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        { provide: APP_CONFIG, useValue: TEST_CONFIG },
        { provide: AuthService, useValue: auth },
      ],
    });
    const http = TestBed.inject(HttpClient);
    const mock = TestBed.inject(HttpTestingController);
    const p = firstValueFrom(http.get(`${TEST_CONFIG.apiUrl}/onboardingManagementApi/v1/onboardingRequests`));
    await new Promise((r) => setTimeout(r, 0));
    const req = mock.expectOne(`${TEST_CONFIG.apiUrl}/onboardingManagementApi/v1/onboardingRequests`);
    expect(req.request.headers.get('Authorization')).toBe('Bearer token');
    expect(auth.token).toHaveBeenCalledWith('management');
    req.flush({ ok: true });
    await p;
    const q = firstValueFrom(http.get('http://other/x'));
    const other = mock.expectOne('http://other/x');
    expect(other.request.headers.has('Authorization')).toBe(false);
    other.flush({});
    await q;
  });
});

function fakeKeycloak(claims: Record<string, unknown>, authenticated = true) {
  const kc: KeycloakLike & { initOptions?: Record<string, unknown> } = {
    authenticated: false,
    token: 'abc',
    tokenParsed: claims,
    idTokenParsed: {},
    init: vi.fn(async (o: Record<string, unknown>) => {
      kc.initOptions = o;
      kc.authenticated = authenticated;
      return authenticated;
    }),
    login: vi.fn(async () => undefined),
    logout: vi.fn(async () => undefined),
    updateToken: vi.fn(async () => true),
  };
  return kc;
}

describe('AuthService', () => {
  it('initialises with PKCE S256 once per realm and reads roles and claims', async () => {
    const kc = fakeKeycloak({
      'client-roles': ['NOTARY'],
      realm_access: { roles: ['T2IAA_M'] },
      preferred_username: 'notary1',
      idp: 'eidas',
    });
    const factory = vi.fn(() => kc);
    const auth = new AuthService(DEFAULT_CONFIG, factory);
    expect(auth.isAuthenticated('management')).toBe(false);
    expect(await auth.init('management', true)).toBe(true);
    await auth.init('management', true);
    expect(kc.init).toHaveBeenCalledTimes(1);
    expect(kc.initOptions).toMatchObject({ pkceMethod: 'S256', onLoad: 'login-required', checkLoginIframe: false });
    expect(factory).toHaveBeenCalledWith({ url: DEFAULT_CONFIG.keycloakUrl, realm: 'authority', clientId: 'frontend-cli' });
    expect(auth.activeRealm()).toBe('management');
    expect(auth.roles('management').sort()).toEqual(['NOTARY', 'T2IAA_M']);
    expect(auth.hasRole('management', 'NOTARY')).toBe(true);
    expect(auth.username()).toBe('notary1');
    expect(await auth.token('management')).toBe('abc');
    expect(await auth.token('applicant')).toBeUndefined();
    expect(auth.realmName('applicant')).toBe('onboarding');
  });

  it('reads string client roles and the eIDAS idp claim', async () => {
    const kc = fakeKeycloak({ 'client-roles': 'APPLICANT other', idp: 'EIDAS' });
    const auth = new AuthService(DEFAULT_CONFIG, () => kc);
    await auth.init('applicant', false);
    expect(auth.roles('applicant')).toEqual(['APPLICANT', 'other']);
    expect(auth.isEidasUser()).toBe(true);
    expect(auth.username(null)).toBe('');
  });

  it('logs in and out', async () => {
    const kc = fakeKeycloak({}, false);
    const auth = new AuthService(DEFAULT_CONFIG, () => kc);
    await auth.login('applicant', 'http://ui/x');
    expect(kc.login).toHaveBeenCalledWith({ redirectUri: 'http://ui/x' });
    expect(auth.isEidasUser()).toBe(false);
    const kc2 = fakeKeycloak({});
    const auth2 = new AuthService(DEFAULT_CONFIG, () => kc2);
    await auth2.init('applicant', false);
    await auth2.logout();
    expect(kc2.logout).toHaveBeenCalled();
  });

  it('treats a failing init as not authenticated', async () => {
    const kc = fakeKeycloak({});
    kc.init = vi.fn(async () => {
      throw new Error('kc down');
    });
    const auth = new AuthService(DEFAULT_CONFIG, () => kc);
    expect(await auth.init('applicant', false)).toBe(false);
  });
});

@Component({ template: 'ok' })
class OkComponent {}

@Component({ template: 'denied' })
class DeniedComponent {}

describe('guards', () => {
  async function navigate(auth: ReturnType<typeof authStub>, url: string): Promise<string> {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([
          {
            path: 'admin',
            canMatch: [requireRealm('management')],
            children: [
              { path: 'templates', canMatch: [requireRole('T2IAA_M')], component: OkComponent },
              { path: '**', component: DeniedComponent },
            ],
          },
        ]),
        { provide: AuthService, useValue: auth },
      ],
    });
    const router = TestBed.inject(Router);
    await router.navigateByUrl(url).catch(() => false);
    return router.url;
  }

  it('lets a user with the role through', async () => {
    const auth = authStub({ roles: ['T2IAA_M'], realm: null });
    expect(await navigate(auth, '/admin/templates')).toBe('/admin/templates');
    expect(auth.activeRealm()).toBe('management');
  });

  it('keeps the URL and falls through to Access denied without the role', async () => {
    const auth = authStub({ roles: ['NOTARY'] });
    expect(await navigate(auth, '/admin/templates')).toBe('/admin/templates');
  });

  it('starts the login without a session', async () => {
    const auth = authStub({ authenticated: false });
    await navigate(auth, '/admin/templates');
    expect(auth.login).toHaveBeenCalledWith('management', expect.stringContaining('/admin/templates'));
  });
});

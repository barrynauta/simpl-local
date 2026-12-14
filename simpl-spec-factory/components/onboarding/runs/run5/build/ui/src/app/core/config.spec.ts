import { DEFAULT_CONFIG, loadRuntimeConfig, parseConfig } from './config';

function response(body: unknown, ok = true): Response {
  return { ok, json: () => Promise.resolve(body) } as unknown as Response;
}

describe('parseConfig', () => {
  it('gives the defaults for an empty or invalid source', () => {
    expect(parseConfig({}, false)).toEqual(DEFAULT_CONFIG);
    expect(parseConfig(null, false)).toEqual(DEFAULT_CONFIG);
    expect(parseConfig('nonsense', false)).toEqual(DEFAULT_CONFIG);
  });

  it('reads every key and trims trailing slashes from URLs', () => {
    const config = parseConfig(
      {
        eidasEnabled: true,
        keycloakUrl: 'https://kc.example/auth/',
        applicantRealm: 'r1',
        managementRealm: 'r2',
        keycloakClientId: 'c',
        applicantApiUrl: 'https://api.example/a//',
        managementApiUrl: 'https://api.example/m',
        idpApiUrl: 'https://api.example/i',
        sapApiUrl: 'https://api.example/s',
        uiBaseUrl: 'https://ui.example/',
        requestTimeoutMs: 5000,
      },
      false,
    );
    expect(config).toEqual({
      eidasEnabled: true,
      keycloakUrl: 'https://kc.example/auth',
      applicantRealm: 'r1',
      managementRealm: 'r2',
      keycloakClientId: 'c',
      applicantApiUrl: 'https://api.example/a',
      managementApiUrl: 'https://api.example/m',
      idpApiUrl: 'https://api.example/i',
      sapApiUrl: 'https://api.example/s',
      uiBaseUrl: 'https://ui.example',
      requestTimeoutMs: 5000,
    });
  });

  it('accepts eidasEnabled as a string and ignores other values', () => {
    expect(parseConfig({ eidasEnabled: 'TRUE' }, false).eidasEnabled).toBe(true);
    expect(parseConfig({ eidasEnabled: ' false ' }, false).eidasEnabled).toBe(false);
    expect(parseConfig({ eidasEnabled: 'yes' }, false).eidasEnabled).toBe(false);
  });

  it('accepts a numeric string timeout and rejects invalid ones', () => {
    expect(parseConfig({ requestTimeoutMs: '1500' }, false).requestTimeoutMs).toBe(1500);
    expect(parseConfig({ requestTimeoutMs: -3 }, false).requestTimeoutMs).toBe(30000);
    expect(parseConfig({ requestTimeoutMs: 'abc' }, false).requestTimeoutMs).toBe(30000);
  });

  it('drops blank strings', () => {
    expect(parseConfig({ applicantRealm: '  ' }, false).applicantRealm).toBe('onboarding');
  });

  it('never keeps testAuth when the build does not allow it', () => {
    expect(parseConfig({ testAuth: { username: 'x', roles: ['NOTARY'] } }, false).testAuth).toBeUndefined();
  });

  it('keeps testAuth in the e2e build, with safe defaults', () => {
    const config = parseConfig({ testAuth: { roles: ['NOTARY', 7] } }, true);
    expect(config.testAuth).toEqual({ username: 'test-user', roles: ['NOTARY'], idp: undefined, token: 'test-token' });
  });
});

describe('loadRuntimeConfig', () => {
  it('fetches /config.json without cache', async () => {
    const fetchFn = vi.fn((): Promise<Response> => Promise.resolve(response({ applicantRealm: 'x' })));
    const config = await loadRuntimeConfig(fetchFn, false);
    expect(fetchFn).toHaveBeenCalledWith('/config.json', { cache: 'no-store' });
    expect(config.applicantRealm).toBe('x');
  });

  it('falls back to the defaults on a non-OK answer', async () => {
    expect(await loadRuntimeConfig(() => Promise.resolve(response({}, false)), false)).toEqual(DEFAULT_CONFIG);
  });

  it('falls back to the defaults when the fetch fails', async () => {
    expect(await loadRuntimeConfig(() => Promise.reject(new Error('offline')), false)).toEqual(DEFAULT_CONFIG);
  });

  it('falls back to the defaults on invalid JSON', async () => {
    const bad = { ok: true, json: () => Promise.reject(new SyntaxError('bad')) } as unknown as Response;
    expect(await loadRuntimeConfig(() => Promise.resolve(bad), false)).toEqual(DEFAULT_CONFIG);
  });
});

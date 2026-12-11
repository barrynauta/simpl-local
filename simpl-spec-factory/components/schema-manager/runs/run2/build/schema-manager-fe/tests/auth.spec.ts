import { beforeEach, describe, expect, it, vi } from 'vitest';

const ctor = vi.fn();
const kc = {
  init: vi.fn(async () => true),
  updateToken: vi.fn(async () => true),
  login: vi.fn(async () => undefined),
  logout: vi.fn(async () => undefined),
  token: 'jwt',
  tokenParsed: { realm_access: { roles: ['GA_SCHEMA_ADMIN'] }, preferred_username: 'ga-admin' } as unknown,
};

import type Keycloak from 'keycloak-js';
import { canWrite, initKeycloak, session } from '../src/auth';

const create = (options: unknown) => {
  ctor(options);
  return kc as unknown as Keycloak;
};
import { DEFAULT_CONFIG } from '../src/config';

describe('keycloak session', () => {
  beforeEach(() => {
    kc.updateToken.mockReset().mockResolvedValue(true);
    kc.login.mockClear();
  });

  it('logs in with PKCE S256 and reads the realm roles', async () => {
    const value = await initKeycloak(DEFAULT_CONFIG, create);
    expect(ctor).toHaveBeenCalledWith({
      url: 'http://localhost:8293',
      realm: 'simpl',
      clientId: 'schema-manager-ui',
    });
    expect(kc.init).toHaveBeenCalledWith({
      onLoad: 'login-required',
      pkceMethod: 'S256',
      checkLoginIframe: false,
    });
    expect(session()).toBe(value);
    expect(value.roles()).toEqual(['GA_SCHEMA_ADMIN']);
    expect(value.username()).toBe('ga-admin');
    expect(canWrite()).toBe(true);
    expect(await value.token()).toBe('jwt');
    value.login();
    value.logout();
    expect(kc.logout).toHaveBeenCalled();
  });

  it('sends the user to login when the token cannot be refreshed', async () => {
    const value = await initKeycloak(DEFAULT_CONFIG, create);
    kc.updateToken.mockRejectedValue(new Error('expired'));
    expect(await value.token()).toBeUndefined();
    expect(kc.login).toHaveBeenCalled();
  });

  it('has no roles without a parsed token', async () => {
    const value = await initKeycloak(DEFAULT_CONFIG, create);
    kc.tokenParsed = undefined;
    expect(value.roles()).toEqual([]);
    expect(value.username()).toBe('');
  });
});

import Keycloak from 'keycloak-js';
import { reactive } from 'vue';
import { config } from './config';

const STORE = 'onboarding-fe.tokens';
const DEFAULT_ROLES = new Set(['offline_access', 'uma_authorization']);

let kc: Keycloak | null = null;

export const session = reactive({
  authenticated: false,
  username: '',
  roles: [] as string[],
  authProvider: 'SIMPL_AUTH',
});

function sync(): void {
  if (!kc || !kc.authenticated || !kc.tokenParsed) {
    session.authenticated = false;
    session.username = '';
    session.roles = [];
    session.authProvider = 'SIMPL_AUTH';
    return;
  }
  const t = kc.tokenParsed as Record<string, unknown>;
  const realmAccess = (t.realm_access ?? {}) as { roles?: string[] };
  session.authenticated = true;
  session.username = String(t.preferred_username ?? '');
  session.roles = (realmAccess.roles ?? []).filter(
    (r) => !DEFAULT_ROLES.has(r) && !r.startsWith('default-roles-'),
  );
  session.authProvider = String(t.authProvider ?? 'SIMPL_AUTH');
  sessionStorage.setItem(
    STORE,
    JSON.stringify({ token: kc.token, refreshToken: kc.refreshToken, idToken: kc.idToken }),
  );
}

export async function initAuth(): Promise<void> {
  kc = new Keycloak({
    url: config.keycloakUrl,
    realm: config.keycloakRealm,
    clientId: config.keycloakClientId,
  });
  kc.onAuthSuccess = sync;
  kc.onAuthRefreshSuccess = sync;
  kc.onAuthLogout = () => {
    sessionStorage.removeItem(STORE);
    sync();
  };
  kc.onTokenExpired = () => {
    void refresh(30);
  };
  let stored: { token?: string; refreshToken?: string; idToken?: string } = {};
  try {
    stored = JSON.parse(sessionStorage.getItem(STORE) ?? '{}');
  } catch {
    stored = {};
  }
  try {
    await kc.init({
      pkceMethod: 'S256',
      checkLoginIframe: false,
      token: stored.token,
      refreshToken: stored.refreshToken,
      idToken: stored.idToken,
    });
  } catch {
    sessionStorage.removeItem(STORE);
  }
  if (kc.authenticated && kc.isTokenExpired(5)) {
    try {
      await kc.updateToken(-1);
    } catch {
      sessionStorage.removeItem(STORE);
      kc.clearToken();
    }
  }
  sync();
  window.setInterval(() => {
    if (kc?.authenticated) void refresh(60);
  }, 20000);
}

async function refresh(minValidity: number): Promise<void> {
  if (!kc?.authenticated) return;
  try {
    await kc.updateToken(minValidity);
  } catch {
    sessionStorage.removeItem(STORE);
    kc.clearToken();
  }
  sync();
}

/** A fresh access token, or null without a session. */
export async function accessToken(): Promise<string | null> {
  if (!kc?.authenticated) return null;
  await refresh(30);
  return kc.token ?? null;
}

/** Forces a refresh, used after create because the server may just have granted APPLICANT (decision D14). */
export async function forceRefresh(): Promise<void> {
  await refresh(-1);
}

export function login(redirectPath?: string): Promise<void> {
  const target = window.location.origin + (redirectPath ?? window.location.pathname + window.location.search);
  return kc!.login({ redirectUri: target });
}

export function logout(): Promise<void> {
  sessionStorage.removeItem(STORE);
  return kc!.logout({ redirectUri: window.location.origin + '/' });
}

export const hasRole = (role: string): boolean => session.roles.includes(role);
export const isNotary = (): boolean => hasRole('NOTARY');
export const isManager = (): boolean => hasRole('T2IAA_M');
export const isApplicant = (): boolean => hasRole('APPLICANT');
/** No role of the realm at all (decision D14: may create a request). */
export const hasNoRole = (): boolean => session.roles.length === 0;
export const mayUseApplicantPages = (): boolean => isApplicant() || hasNoRole();
export const isEidasSession = (): boolean => session.authProvider === 'EIDAS';

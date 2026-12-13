import Keycloak, { type KeycloakConfig } from 'keycloak-js';
import type { RuntimeConfig } from './config';

export const ADMIN_ROLE = 'GA_SCHEMA_ADMIN';
export const VIEWER_ROLE = 'GA_SCHEMA_VIEWER';

/** The signed-in user as the UI needs it. */
export interface Session {
  token(): Promise<string | undefined>;
  roles(): string[];
  username(): string;
  login(): void;
  logout(): void;
}

const anonymous: Session = {
  token: async () => undefined,
  roles: () => [],
  username: () => '',
  login: () => undefined,
  logout: () => undefined,
};

let currentSession: Session = anonymous;

export function session(): Session {
  return currentSession;
}

export function setSession(value: Session | undefined): void {
  currentSession = value ?? anonymous;
}

export function canWrite(): boolean {
  return currentSession.roles().includes(ADMIN_ROLE);
}

/** Starts the OIDC login (authorisation code with PKCE S256) and returns the session. */
export async function initKeycloak(
  cfg: RuntimeConfig,
  create: (options: KeycloakConfig) => Keycloak = (options) => new Keycloak(options),
): Promise<Session> {
  const keycloak = create({
    url: cfg.keycloakUrl,
    realm: cfg.keycloakRealm,
    clientId: cfg.keycloakClientId,
  });
  await keycloak.init({
    onLoad: 'login-required',
    pkceMethod: 'S256',
    checkLoginIframe: false,
  });
  const value: Session = {
    token: async () => {
      try {
        await keycloak.updateToken(30);
      } catch {
        await keycloak.login();
        return undefined;
      }
      return keycloak.token;
    },
    roles: () => {
      const parsed = keycloak.tokenParsed as { realm_access?: { roles?: string[] } } | undefined;
      return parsed?.realm_access?.roles ?? [];
    },
    username: () => {
      const parsed = keycloak.tokenParsed as { preferred_username?: string } | undefined;
      return parsed?.preferred_username ?? '';
    },
    login: () => void keycloak.login(),
    logout: () => void keycloak.logout({ redirectUri: window.location.origin }),
  };
  setSession(value);
  return value;
}

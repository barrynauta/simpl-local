import { signal } from '@angular/core';
import Keycloak from 'keycloak-js';
import { AppConfig } from './config';

/** The two Keycloak realms: applicants log in to `onboarding`, NOTARY and T2IAA_M users to `authority`. */
export type Realm = 'applicant' | 'management';

export const ROLE_NOTARY = 'NOTARY';
export const ROLE_TEMPLATE_MANAGER = 'T2IAA_M';
export const ROLE_APPLICANT = 'APPLICANT';

/** The subset of keycloak-js the UI uses; lets the unit tests pass a fake. */
export interface KeycloakLike {
  authenticated?: boolean;
  token?: string;
  tokenParsed?: Record<string, unknown>;
  idTokenParsed?: Record<string, unknown>;
  init(options: Record<string, unknown>): Promise<boolean>;
  login(options?: Record<string, unknown>): Promise<void>;
  logout(options?: Record<string, unknown>): Promise<void>;
  updateToken(minValidity: number): Promise<boolean>;
}

export type KeycloakFactory = (cfg: { url: string; realm: string; clientId: string }) => KeycloakLike;

export const defaultKeycloakFactory: KeycloakFactory = (cfg) => new Keycloak(cfg) as unknown as KeycloakLike;

/** Which realm a browser path belongs to; null for the public pages. */
export function realmForPath(path: string): Realm | null {
  const p = path.replace(/\/+$/, '');
  if (p.startsWith('/onboarding/administration')) {
    return 'management';
  }
  if (p === '/onboarding/application/info') {
    return null;
  }
  if (p.startsWith('/onboarding/application')) {
    return 'applicant';
  }
  return null;
}

/**
 * Keycloak sessions, one per realm, kept in memory only (threat model I3): no token is ever
 * written to localStorage or sessionStorage. keycloak-js uses the authorization code flow with PKCE (S256).
 */
/** Provided as a value (see app.config.ts), built in main.ts before bootstrap. */
export class AuthService {
  private readonly instances = new Map<Realm, KeycloakLike>();
  private readonly ready = new Map<Realm, Promise<boolean>>();
  readonly activeRealm = signal<Realm | null>(null);

  constructor(
    private readonly config: AppConfig,
    private readonly factory: KeycloakFactory = defaultKeycloakFactory,
  ) {}

  realmName(realm: Realm): string {
    return realm === 'applicant' ? this.config.keycloakRealm : this.config.keycloakManagementRealm;
  }

  private instance(realm: Realm): KeycloakLike {
    let kc = this.instances.get(realm);
    if (!kc) {
      kc = this.factory({
        url: this.config.keycloakUrl,
        realm: this.realmName(realm),
        clientId: this.config.keycloakClientId,
      });
      this.instances.set(realm, kc);
    }
    return kc;
  }

  /**
   * Initialises the realm's session. With loginRequired the browser goes to the Keycloak login page
   * when there is no session (with an SSO cookie Keycloak answers at once).
   */
  init(realm: Realm, loginRequired: boolean): Promise<boolean> {
    let p = this.ready.get(realm);
    if (!p) {
      const kc = this.instance(realm);
      p = kc
        .init({
          onLoad: loginRequired ? 'login-required' : undefined,
          pkceMethod: 'S256',
          checkLoginIframe: false,
          enableLogging: false,
        })
        .then((ok) => {
          if (ok) {
            this.activeRealm.set(realm);
          }
          return ok;
        })
        .catch(() => false);
      this.ready.set(realm, p);
    }
    return p;
  }

  isAuthenticated(realm: Realm): boolean {
    return !!this.instances.get(realm)?.authenticated;
  }

  async login(realm: Realm, redirectUri?: string): Promise<void> {
    await this.init(realm, false);
    const kc = this.instance(realm);
    await kc.login(redirectUri ? { redirectUri } : {});
  }

  async logout(): Promise<void> {
    const realm = this.activeRealm();
    const kc = realm ? this.instances.get(realm) : undefined;
    if (kc?.authenticated) {
      await kc.logout({ redirectUri: `${window.location.origin}/` });
    } else {
      window.location.assign('/');
    }
  }

  /** Returns a fresh access token of the realm (refreshed when it expires within 30 s). */
  async token(realm: Realm): Promise<string | undefined> {
    const kc = this.instances.get(realm);
    if (!kc?.authenticated) {
      return undefined;
    }
    try {
      await kc.updateToken(30);
    } catch {
      // The old token is sent; the gateway answers 401 when it is no longer valid.
    }
    return kc.token;
  }

  private claims(realm: Realm): Record<string, unknown> {
    const kc = this.instances.get(realm);
    return { ...(kc?.idTokenParsed ?? {}), ...(kc?.tokenParsed ?? {}) };
  }

  /** Roles from the claim `client-roles` (upstream mapper on frontend-cli), plus realm_access.roles. */
  roles(realm: Realm): string[] {
    const c = this.claims(realm);
    const out = new Set<string>();
    const cr = c['client-roles'];
    if (Array.isArray(cr)) {
      cr.forEach((r) => typeof r === 'string' && out.add(r));
    } else if (typeof cr === 'string') {
      cr.split(/[\s,]+/).filter(Boolean).forEach((r) => out.add(r));
    }
    const ra = c['realm_access'] as { roles?: unknown } | undefined;
    if (ra && Array.isArray(ra.roles)) {
      ra.roles.forEach((r) => typeof r === 'string' && out.add(r));
    }
    return [...out];
  }

  hasRole(realm: Realm, role: string): boolean {
    return this.roles(realm).includes(role);
  }

  username(realm: Realm | null = this.activeRealm()): string {
    if (!realm) {
      return '';
    }
    const c = this.claims(realm);
    return (c['preferred_username'] as string) ?? (c['email'] as string) ?? '';
  }

  /** An eIDAS login: claim `idp` equal to `eidas` (REG-018). */
  isEidasUser(): boolean {
    const idp = this.claims('applicant')['idp'];
    return typeof idp === 'string' && idp.toLowerCase() === 'eidas';
  }
}

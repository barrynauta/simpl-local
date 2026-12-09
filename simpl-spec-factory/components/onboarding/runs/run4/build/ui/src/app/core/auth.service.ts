import { Injectable, computed, inject, signal } from '@angular/core';
import Keycloak from 'keycloak-js';
import { RUNTIME_CONFIG, RuntimeConfig } from './runtime-config';

export type RealmKind = 'applicant' | 'management';

export const ROLE_APPLICANT = 'APPLICANT';
export const ROLE_NOTARY = 'NOTARY';
export const ROLE_MANAGER = 'T2IAA_M';

/** Query parameter put on the redirect URI so the callback is handled by the right realm. */
export const REALM_PARAM = 'kc_realm';

export interface TokenClaims {
  sub?: string;
  iss?: string;
  preferred_username?: string;
  given_name?: string;
  family_name?: string;
  email?: string;
  idp?: string;
  'client-roles'?: string[];
  [k: string]: unknown;
}

/** Realm name from an issuer URL such as http://localhost:8396/auth/realms/onboarding. */
export function realmFromIssuer(iss: string | undefined): string | undefined {
  if (!iss) return undefined;
  const m = /\/realms\/([^/?#]+)/.exec(iss);
  return m ? decodeURIComponent(m[1]) : undefined;
}

export function rolesFromClaims(c: TokenClaims | undefined): string[] {
  const r = c?.['client-roles'];
  return Array.isArray(r) ? r.filter((x): x is string => typeof x === 'string') : [];
}

/**
 * Keycloak login (Authorization Code + PKCE) through keycloak-js. Tokens stay in the memory of
 * the Keycloak instance only: no token is written to sessionStorage, localStorage or cookies by
 * this app (threat model I3). keycloak-js keeps the short-lived login state (state, nonce, PKCE
 * verifier) in localStorage between the redirect and the callback and deletes it on the callback;
 * this service also removes any leftover entry after init. No silent check-sso iframe is used.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly config: RuntimeConfig = inject(RUNTIME_CONFIG);
  private kc: Keycloak | null = null;
  private readonly claimsSig = signal<TokenClaims | null>(null);
  private realmName: string | null = null;

  readonly claims = this.claimsSig.asReadonly();
  readonly authenticated = computed(() => this.claimsSig() !== null);
  readonly roles = computed(() => rolesFromClaims(this.claimsSig() ?? undefined));
  readonly username = computed(() => this.claimsSig()?.preferred_username ?? '');
  /** eIDAS login: claim idp equal to 'eidas' (as the backend reads it). */
  readonly isEidasLogin = computed(() => (this.claimsSig()?.idp ?? '').toLowerCase() === 'eidas');

  realmNameFor(kind: RealmKind): string {
    return kind === 'management' ? this.config.keycloakManagementRealm : this.config.keycloakRealm;
  }

  /** Realm kind of the current session, from the token issuer (rule: issuer realm picks the API prefix). */
  realmKind(): RealmKind | null {
    const c = this.claimsSig();
    if (!c) return null;
    const realm = realmFromIssuer(c.iss) ?? this.realmName ?? undefined;
    if (realm === this.config.keycloakManagementRealm) return 'management';
    if (realm === this.config.keycloakRealm) return 'applicant';
    return this.realmName === this.config.keycloakManagementRealm ? 'management' : 'applicant';
  }

  hasRole(role: string): boolean {
    return this.roles().includes(role);
  }

  /** Called once before the first navigation: finishes a login callback if the URL carries one. */
  async init(): Promise<void> {
    const url = new URL(window.location.href);
    const realmParam = url.searchParams.get(REALM_PARAM);
    const hash = url.hash ?? '';
    const isCallback = /[#&](state|code|error)=/.test(hash);
    if (!realmParam || !isCallback) return;
    const realm = realmParam === 'management' ? this.config.keycloakManagementRealm : this.config.keycloakRealm;
    try {
      const kc = this.createKeycloak(realm);
      const ok = await kc.init({
        pkceMethod: 'S256',
        checkLoginIframe: false,
        responseMode: 'fragment',
        flow: 'standard',
        enableLogging: false,
      });
      if (ok && kc.tokenParsed) {
        this.kc = kc;
        this.realmName = realm;
        this.claimsSig.set(kc.tokenParsed as TokenClaims);
        kc.onAuthRefreshSuccess = () => this.claimsSig.set((kc.tokenParsed as TokenClaims) ?? null);
        kc.onAuthLogout = () => this.clear();
        kc.onTokenExpired = () => {
          kc.updateToken(-1).catch(() => this.clear());
        };
      }
    } catch {
      this.clear();
    } finally {
      this.cleanStorage();
      url.searchParams.delete(REALM_PARAM);
      url.hash = '';
      window.history.replaceState(window.history.state, '', url.pathname + url.search);
    }
  }

  /** Starts the login in the realm of the given kind; after login the browser returns to returnPath. */
  async login(kind: RealmKind, returnPath = '/landing'): Promise<void> {
    const realm = this.realmNameFor(kind);
    const kc = this.createKeycloak(realm);
    await kc.init({ pkceMethod: 'S256', checkLoginIframe: false, responseMode: 'fragment', flow: 'standard' });
    const target = new URL(returnPath, window.location.origin);
    target.searchParams.set(REALM_PARAM, kind);
    await kc.login({ redirectUri: target.toString() });
  }

  async logout(): Promise<void> {
    const kc = this.kc;
    this.clear();
    if (kc) {
      await kc.logout({ redirectUri: window.location.origin + '/' });
    }
  }

  /** A fresh access token (refreshed when it expires within 30 s), or null without a session. */
  async getToken(): Promise<string | null> {
    if (!this.kc) return null;
    try {
      await this.kc.updateToken(30);
      this.claimsSig.set((this.kc.tokenParsed as TokenClaims) ?? null);
      return this.kc.token ?? null;
    } catch {
      this.clear();
      return null;
    }
  }

  private clear(): void {
    this.kc = null;
    this.realmName = null;
    this.claimsSig.set(null);
  }

  private createKeycloak(realm: string): Keycloak {
    return new Keycloak({ url: this.config.keycloakUrl, realm, clientId: this.config.keycloakClientId });
  }

  private cleanStorage(): void {
    try {
      for (const store of [window.localStorage, window.sessionStorage]) {
        const keys: string[] = [];
        for (let i = 0; i < store.length; i++) {
          const k = store.key(i);
          if (k && k.startsWith('kc-')) keys.push(k);
        }
        keys.forEach((k) => store.removeItem(k));
      }
    } catch {
      /* storage not available: nothing to clean */
    }
  }
}

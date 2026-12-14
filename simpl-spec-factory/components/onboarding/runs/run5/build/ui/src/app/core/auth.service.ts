import { Injectable, inject, signal } from '@angular/core';
import Keycloak from 'keycloak-js';
import { ALLOW_TEST_AUTH } from '../../environments/build-flags';
import { APP_CONFIG } from './config';
import { type RealmKind, realmForPath } from './realm';
import { type TokenClaims, idpFromClaims, rolesFromClaims, usernameFromClaims } from './token-claims';

export interface Session {
  readonly realm: RealmKind;
  readonly username: string;
  readonly roles: readonly string[];
  readonly idp?: string;
}

const TOKEN_MIN_VALIDITY_SECONDS = 30;

/**
 * Keycloak login per realm. Tokens live only in the keycloak-js instance in memory
 * (never in localStorage or sessionStorage, threat model I3).
 * One realm per page load: switching realm reloads the page on the target URL.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  readonly session = signal<Session | null>(null);
  /** Set when Keycloak cannot be reached or refuses the login. */
  readonly loginFailed = signal(false);

  private readonly config = inject(APP_CONFIG);
  private keycloak?: Keycloak;
  private testToken?: string;

  /** Runs once before the first navigation: logs in for the realm the start URL needs. */
  async initFromLocation(): Promise<void> {
    const realm = realmForPath(window.location.pathname);
    if (realm) {
      try {
        await this.login(realm);
      } catch {
        this.loginFailed.set(true);
      }
    }
  }

  /** True when a session for the realm exists. Otherwise starts a full-page login and answers false. */
  async ensureRealm(realm: RealmKind, targetUrl: string): Promise<boolean> {
    const current = this.session();
    if (current?.realm === realm) {
      return true;
    }
    if (this.isTestAuth()) {
      return this.login(realm);
    }
    // Different realm or no session yet: a fresh page load on the target URL logs in for that realm.
    window.location.assign(targetUrl);
    return false;
  }

  hasRole(role: string): boolean {
    return this.session()?.roles.includes(role) ?? false;
  }

  /** A valid access token for API calls, refreshed when it is about to expire. */
  async token(): Promise<string | null> {
    if (this.testToken !== undefined) {
      return this.testToken;
    }
    const kc = this.keycloak;
    if (!kc?.authenticated) {
      return null;
    }
    try {
      await kc.updateToken(TOKEN_MIN_VALIDITY_SECONDS);
    } catch {
      return kc.token ?? null;
    }
    return kc.token ?? null;
  }

  async logout(): Promise<void> {
    const redirectUri = `${this.config.uiBaseUrl}/`;
    this.session.set(null);
    if (this.keycloak) {
      await this.keycloak.logout({ redirectUri });
      return;
    }
    this.testToken = undefined;
    window.location.assign(redirectUri);
  }

  private isTestAuth(): boolean {
    return ALLOW_TEST_AUTH && this.config.testAuth !== undefined;
  }

  private async login(realm: RealmKind): Promise<boolean> {
    const testAuth = ALLOW_TEST_AUTH ? this.config.testAuth : undefined;
    if (testAuth) {
      this.testToken = testAuth.token ?? 'test-token';
      this.session.set({ realm, username: testAuth.username, roles: [...testAuth.roles], idp: testAuth.idp });
      return true;
    }
    const kc = new Keycloak({
      url: this.config.keycloakUrl,
      realm: realm === 'applicant' ? this.config.applicantRealm : this.config.managementRealm,
      clientId: this.config.keycloakClientId,
    });
    this.keycloak = kc;
    const authenticated = await kc.init({
      onLoad: 'login-required',
      pkceMethod: 'S256',
      checkLoginIframe: false,
      responseMode: 'fragment',
    });
    if (!authenticated) {
      return false;
    }
    const claims = kc.tokenParsed as TokenClaims | undefined;
    this.session.set({
      realm,
      username: usernameFromClaims(claims),
      roles: rolesFromClaims(claims),
      idp: idpFromClaims(claims),
    });
    return true;
  }
}

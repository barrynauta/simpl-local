import { Injectable, InjectionToken, inject } from '@angular/core';

/** The part of the Keycloak session this application uses; provided from keycloak-js in app.config.ts. */
export interface Session {
  token?: string;
  tokenParsed?: Record<string, any>;
  updateToken(minValiditySeconds: number): Promise<boolean>;
  login(options?: { redirectUri?: string }): Promise<void>;
}
export const SESSION = new InjectionToken<Session>('SESSION');

export const OPERATOR_ROLE = 'IATTR_M';
export const BACKEND_CLIENT = 'offboarding-be';
const KNOWN_ROLES = ['IATTR_M', 'NOTARY', 'T1UAR_M', 'SD_PUBLISHER'];

/** Roles of a token: realm roles and the client roles of offboarding-be (E101, E114). */
export function rolesOf(claims: Record<string, any> | undefined): string[] {
  const roles = new Set<string>();
  const realm = claims?.['realm_access']?.roles;
  if (Array.isArray(realm)) {
    realm.forEach((r) => typeof r === 'string' && roles.add(r));
  }
  const client = claims?.['resource_access']?.[BACKEND_CLIENT]?.roles;
  if (Array.isArray(client)) {
    client.forEach((r) => typeof r === 'string' && roles.add(r));
  }
  return [...roles];
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly session = inject(SESSION);

  get token(): string | undefined {
    return this.session.token;
  }

  roles(): string[] {
    return rolesOf(this.session.tokenParsed);
  }

  /** Role IATTR_M may off-board; every other user who can read the list gets the read-only view (U23). */
  isOperator(): boolean {
    return this.roles().includes(OPERATOR_ROLE);
  }

  subject(): string {
    return String(this.session.tokenParsed?.['sub'] ?? '');
  }

  userName(): string {
    const claims = this.session.tokenParsed;
    return String(claims?.['preferred_username'] ?? claims?.['name'] ?? claims?.['sub'] ?? '');
  }

  roleLabel(): string {
    const roles = this.roles();
    if (roles.includes(OPERATOR_ROLE)) {
      return OPERATOR_ROLE;
    }
    const known = roles.find((r) => KNOWN_ROLES.includes(r));
    return (
      known ??
      roles
        .filter((r) => !r.startsWith('default-roles') && r !== 'offline_access' && r !== 'uma_authorization')
        .join(', ')
    );
  }

  /** A token that is still valid for at least the next 30 seconds; the old one when the refresh fails. */
  async freshToken(): Promise<string | undefined> {
    try {
      await this.session.updateToken(30);
    } catch {
      // the session may have ended: the call goes on and the service answers 401
    }
    return this.session.token;
  }

  /** The Keycloak login, coming back to the current page (D129). */
  login(): Promise<void> {
    return this.session.login({ redirectUri: window.location.href });
  }
}

import { Injectable, inject } from '@angular/core';
import Keycloak from 'keycloak-js';

export const OFFBOARDING_AUDIENCE = 'offboarding-be';
export const OPERATOR_ROLE = 'IATTR_M';

export interface TokenClaims {
  sub?: string;
  preferred_username?: string;
  realm_access?: { roles?: string[] };
  resource_access?: Record<string, { roles?: string[] } | undefined>;
}

/** Roles of the token: realm_access.roles and resource_access['offboarding-be'].roles. */
export function rolesOf(claims: TokenClaims | undefined): string[] {
  const realm = claims?.realm_access?.roles ?? [];
  const client = claims?.resource_access?.[OFFBOARDING_AUDIENCE]?.roles ?? [];
  return Array.from(new Set([...realm, ...client]));
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly keycloak = inject(Keycloak);

  claims(): TokenClaims | undefined {
    return this.keycloak.tokenParsed as TokenClaims | undefined;
  }

  roles(): string[] {
    return rolesOf(this.claims());
  }

  isOperator(): boolean {
    return this.roles().includes(OPERATOR_ROLE);
  }

  userId(): string {
    return this.claims()?.sub ?? '';
  }

  userName(): string {
    return this.claims()?.preferred_username ?? this.userId();
  }

  /** True when the requester of a forced request is the signed-in user. */
  isSelf(requestedBy: string): boolean {
    const c = this.claims();
    return !!requestedBy && (requestedBy === c?.sub || requestedBy === c?.preferred_username);
  }

  async token(): Promise<string | undefined> {
    try {
      await this.keycloak.updateToken(30);
    } catch {
      /* the next call answers 401 and the user is sent to login from the dialog */
    }
    return this.keycloak.token;
  }

  login(): Promise<void> {
    return this.keycloak.login({ redirectUri: window.location.href });
  }
}

import { Injectable, inject } from '@angular/core';
import Keycloak from 'keycloak-js';

export const MANAGE_ROLE = 'IATTR_M';
const OFFBOARDING_CLIENT = 'offboarding-be';

interface TokenClaims {
  sub?: string;
  preferred_username?: string;
  name?: string;
  realm_access?: { roles?: string[] };
  resource_access?: Record<string, { roles?: string[] } | undefined>;
}

/** The user as the UI needs it. Roles come from realm_access.roles and the offboarding-be client roles. */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly keycloak = inject(Keycloak, { optional: true });

  protected claims(): TokenClaims {
    return (this.keycloak?.tokenParsed as TokenClaims | undefined) ?? {};
  }

  roles(): string[] {
    const claims = this.claims();
    const realm = claims.realm_access?.roles ?? [];
    const client = claims.resource_access?.[OFFBOARDING_CLIENT]?.roles ?? [];
    return Array.from(new Set([...realm, ...client]));
  }

  canManage(): boolean {
    return this.roles().includes(MANAGE_ROLE);
  }

  /** The ids the server may use for this user (requestedBy of a forced request). */
  identities(): string[] {
    const claims = this.claims();
    return [claims.sub, claims.preferred_username].filter((value): value is string => !!value);
  }

  userName(): string {
    const claims = this.claims();
    return claims.name || claims.preferred_username || claims.sub || '';
  }

  roleLabel(): string {
    const roles = this.roles();
    if (roles.includes(MANAGE_ROLE)) {
      return MANAGE_ROLE;
    }
    const shown = roles.find((role) => /^[A-Z][A-Z0-9_]+$/.test(role));
    return shown ?? '';
  }

  /** The existing login of the frontend: Keycloak (OFFB-19 AC13). */
  login(): void {
    void this.keycloak?.login({ redirectUri: window.location.href });
  }
}

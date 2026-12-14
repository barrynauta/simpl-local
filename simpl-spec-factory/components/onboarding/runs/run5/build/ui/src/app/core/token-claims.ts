/** Claims the UI reads from a Keycloak access token. */
export interface TokenClaims {
  readonly preferred_username?: unknown;
  readonly idp?: unknown;
  readonly 'client-roles'?: unknown;
  readonly realm_access?: unknown;
}

function stringList(value: unknown): string[] {
  return Array.isArray(value) ? value.filter((v): v is string => typeof v === 'string') : [];
}

/**
 * Roles from the claim 'client-roles' (list, or map of client to list),
 * with realm_access.roles as fallback, as the gateway and the backend read them.
 */
export function rolesFromClaims(claims: TokenClaims | undefined): string[] {
  if (!claims) {
    return [];
  }
  const clientRoles = claims['client-roles'];
  let roles: string[] = [];
  if (Array.isArray(clientRoles)) {
    roles = stringList(clientRoles);
  } else if (clientRoles !== null && typeof clientRoles === 'object') {
    roles = Object.values(clientRoles as Record<string, unknown>).flatMap((v) => stringList(v));
  }
  if (roles.length === 0 && claims.realm_access !== null && typeof claims.realm_access === 'object') {
    roles = stringList((claims.realm_access as { roles?: unknown }).roles);
  }
  return Array.from(new Set(roles));
}

export function usernameFromClaims(claims: TokenClaims | undefined): string {
  return typeof claims?.preferred_username === 'string' ? claims.preferred_username : '';
}

export function idpFromClaims(claims: TokenClaims | undefined): string | undefined {
  return typeof claims?.idp === 'string' ? claims.idp : undefined;
}

import { inject } from '@angular/core';
import { type CanActivateFn, RedirectCommand, Router } from '@angular/router';
import { AuthService } from './auth.service';
import type { RealmKind } from './realm';

export const ROLE_NOTARY = 'NOTARY';
export const ROLE_MANAGER = 'T2IAA_M';
export const TEMPLATES_URL = '/onboarding/administration/management/onboarding-procedures';

function accessDenied(router: Router): RedirectCommand {
  return new RedirectCommand(router.parseUrl('/access-denied'), { skipLocationChange: true });
}

/** Login for the realm of the page; with roles given, a user with none of them sees "Access denied" (D27). */
export function requireRealm(realm: RealmKind, anyOfRoles: readonly string[] = []): CanActivateFn {
  return async (_route, state) => {
    const auth = inject(AuthService);
    const router = inject(Router);
    if (auth.loginFailed()) {
      return false;
    }
    const ok = await auth.ensureRealm(realm, state.url);
    if (!ok) {
      return false;
    }
    if (anyOfRoles.length > 0 && !anyOfRoles.some((role) => auth.hasRole(role))) {
      return accessDenied(router);
    }
    return true;
  };
}

/** /onboarding/administration: NOTARY gets the request list, T2IAA_M only the template pages, others "Access denied". */
export const adminLandingGuard: CanActivateFn = async (_route, state) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (auth.loginFailed()) {
    return false;
  }
  const ok = await auth.ensureRealm('management', state.url);
  if (!ok) {
    return false;
  }
  if (auth.hasRole(ROLE_NOTARY)) {
    return true;
  }
  if (auth.hasRole(ROLE_MANAGER)) {
    return router.parseUrl(TEMPLATES_URL);
  }
  return accessDenied(router);
};

import { inject } from '@angular/core';
import { CanMatchFn, Router } from '@angular/router';
import { AuthService, Realm } from './auth.service';

/** Starts the realm's Keycloak login when the user has no session, and marks the realm as active. */
export function requireRealm(realm: Realm): CanMatchFn {
  return async () => {
    const auth = inject(AuthService);
    const router = inject(Router);
    if (!auth.isAuthenticated(realm)) {
      const ok = await auth.init(realm, false);
      if (!ok || !auth.isAuthenticated(realm)) {
        const nav = router.currentNavigation();
        const target = nav ? router.serializeUrl(nav.extractedUrl) : window.location.pathname;
        await auth.login(realm, `${window.location.origin}${target}`);
        return false;
      }
    }
    auth.activeRealm.set(realm);
    return true;
  };
}

/** Matches only when the management user has the role; otherwise the next route (Access denied) matches. */
export function requireRole(role: string): CanMatchFn {
  return () => inject(AuthService).hasRole('management', role);
}

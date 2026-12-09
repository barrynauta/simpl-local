import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService, RealmKind } from './auth.service';
import { ACCESS_DENIED, landingPath } from './domain';

/**
 * Page access by role (D27). Without a session the guard starts the Keycloak login in the realm
 * that serves the page: applicant pages in realm onboarding, management pages in realm authority.
 * With a session but without the role, the Access denied page is shown.
 */
export function roleGuard(role: string, loginRealm: RealmKind): CanActivateFn {
  return (_route, state) => {
    const auth = inject(AuthService);
    const router = inject(Router);
    if (!auth.authenticated()) {
      void auth.login(loginRealm, state.url);
      return false;
    }
    return auth.hasRole(role) ? true : router.parseUrl(ACCESS_DENIED);
  };
}

/** Redirects (after the other guards of the route passed) to a fixed path. */
export function redirectGuard(path: string): CanActivateFn {
  return () => inject(Router).parseUrl(path);
}

/** /landing: sends a logged-in user to the page of their role (D67, D27). */
export const landingGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (!auth.authenticated()) return router.parseUrl('/');
  return router.parseUrl(landingPath(auth.roles()));
};

/** The public start page sends a user who already has a session to their landing page. */
export const startPageGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  return auth.authenticated() ? router.parseUrl(landingPath(auth.roles())) : true;
};

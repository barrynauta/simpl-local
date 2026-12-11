import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { from, switchMap, timeout } from 'rxjs';
import { AuthService, Realm } from './auth.service';
import { APP_CONFIG, AppConfig } from './config';

/**
 * Which realm's token a request carries. With distinct gateway prefixes the prefix decides
 * (management prefix and the Security Attributes Provider: authority realm; applicant and identity
 * prefixes: onboarding realm). With empty prefixes (direct backend) the active area decides.
 */
export function realmForUrl(url: string, c: AppConfig, active: Realm | null): Realm | null {
  if (!url.startsWith(c.apiUrl)) {
    return null;
  }
  const rest = url.substring(c.apiUrl.length);
  const byPrefix: [string, Realm][] = (
    [
      [c.managementApiPrefix, 'management'],
      [c.sapApiPrefix, 'management'],
      [c.applicantApiPrefix, 'applicant'],
      [c.identityApiPrefix, 'applicant'],
    ] as [string, Realm][]
  )
    .filter(([p]) => p.length > 0)
    .sort((a, b) => b[0].length - a[0].length);
  for (const [prefix, realm] of byPrefix) {
    if (rest === prefix || rest.startsWith(`${prefix}/`)) {
      return realm;
    }
  }
  return active;
}

/** Adds the bearer token of the right realm to API calls and applies the request timeout. */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const config = inject(APP_CONFIG);
  const realm = realmForUrl(req.url, config, auth.activeRealm());
  if (!realm) {
    return next(req);
  }
  return from(auth.token(realm)).pipe(
    switchMap((token) => {
      const r = token ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : req;
      return next(r).pipe(timeout(config.requestTimeoutMs));
    }),
  );
};

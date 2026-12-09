import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { from, switchMap, throwError, timeout } from 'rxjs';
import { AuthService } from './auth.service';
import { RUNTIME_CONFIG, RuntimeConfig } from './runtime-config';
import { RequestTimeoutError } from './problem';

/**
 * The generated clients are configured with placeholder base paths. This interceptor maps
 * them to the configured origins at call time, so the prefix can follow the realm of the
 * session's token (onboarding realm: applicant prefix, authority realm: management prefix).
 */
export const ONBOARDING_BASE = '/__onboarding__';
export const IDP_BASE = '/__identityprovider__';

export function resolveApiUrl(url: string, cfg: RuntimeConfig, kind: 'applicant' | 'management' | null): string | null {
  if (url.startsWith(ONBOARDING_BASE)) {
    const prefix = kind === 'management' ? cfg.apiManagementPrefix : cfg.apiApplicantPrefix;
    return cfg.apiUrl + prefix + url.substring(ONBOARDING_BASE.length);
  }
  if (url.startsWith(IDP_BASE)) {
    return cfg.idpApiUrl + url.substring(IDP_BASE.length);
  }
  return null;
}

export const apiInterceptor: HttpInterceptorFn = (req, next) => {
  const cfg = inject(RUNTIME_CONFIG);
  const auth = inject(AuthService);
  const target = resolveApiUrl(req.url, cfg, auth.realmKind());
  if (target === null) {
    // Not an API call (for example a static asset): no token is ever attached.
    return next(req);
  }
  return from(auth.getToken()).pipe(
    switchMap((token) => {
      const headers = token ? req.headers.set('Authorization', `Bearer ${token}`) : req.headers;
      return next(req.clone({ url: target, headers }));
    }),
    timeout({ first: cfg.requestTimeoutMs, with: () => throwError(() => new RequestTimeoutError()) }),
  );
};

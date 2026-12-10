import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { from, switchMap } from 'rxjs';
import { AuthService } from './auth.service';
import { APP_CONFIG } from './config';

/** Sends the bearer token and a correlation id on the calls to the Offboarding API and the Identity Provider. */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const config = inject(APP_CONFIG);
  const auth = inject(AuthService);
  const own = [config.apiBase + '/', config.idpBase + '/'].some((base) => req.url.startsWith(base));
  if (!own) {
    return next(req);
  }
  return from(auth.freshToken()).pipe(
    switchMap((token) => {
      const headers: Record<string, string> = {
        'X-Correlation-Id': req.headers.get('X-Correlation-Id') ?? correlationId(),
      };
      if (token) {
        headers['Authorization'] = `Bearer ${token}`;
      }
      return next(req.clone({ setHeaders: headers }));
    }),
  );
};

export function correlationId(): string {
  return typeof crypto !== 'undefined' && 'randomUUID' in crypto
    ? crypto.randomUUID()
    : `ui-${Date.now()}-${Math.random().toString(16).slice(2)}`;
}

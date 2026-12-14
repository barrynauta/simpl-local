import { type HttpEvent, HttpErrorResponse, type HttpHandlerFn, type HttpInterceptorFn, type HttpRequest } from '@angular/common/http';
import { inject } from '@angular/core';
import { type Observable, TimeoutError, catchError, from, switchMap, throwError, timeout } from 'rxjs';
import { AuthService } from './auth.service';
import { APP_CONFIG, type AppConfig } from './config';

export function apiBases(config: AppConfig): string[] {
  return [config.applicantApiUrl, config.managementApiUrl, config.idpApiUrl, config.sapApiUrl];
}

export function isApiUrl(url: string, config: AppConfig): boolean {
  return apiBases(config).some((base) => url === base || url.startsWith(`${base}/`));
}

/**
 * Adds the bearer token to calls to the configured APIs only (never to other hosts),
 * and turns a call that takes longer than requestTimeoutMs into a 504 answer.
 */
export const authInterceptor: HttpInterceptorFn = (req: HttpRequest<unknown>, next: HttpHandlerFn): Observable<HttpEvent<unknown>> => {
  const config = inject(APP_CONFIG);
  if (!isApiUrl(req.url, config)) {
    return next(req);
  }
  const auth = inject(AuthService);
  return from(auth.token()).pipe(
    switchMap((token) => next(token ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : req)),
    timeout(config.requestTimeoutMs),
    catchError((error: unknown) => {
      if (error instanceof TimeoutError) {
        return throwError(
          () => new HttpErrorResponse({ status: 504, statusText: 'Gateway Timeout', url: req.url, error: null }),
        );
      }
      return throwError(() => error);
    }),
  );
};

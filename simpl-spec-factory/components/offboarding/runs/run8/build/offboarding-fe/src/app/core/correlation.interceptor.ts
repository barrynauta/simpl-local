import { HttpInterceptorFn } from '@angular/common/http';

function newId(): string {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return crypto.randomUUID();
  }
  return `${Date.now().toString(16)}-${Math.random().toString(16).slice(2)}`;
}

/** Every call carries an X-Correlation-Id (D127). */
export const correlationInterceptor: HttpInterceptorFn = (request, next) =>
  next(
    request.headers.has('X-Correlation-Id') ? request : request.clone({ setHeaders: { 'X-Correlation-Id': newId() } }),
  );

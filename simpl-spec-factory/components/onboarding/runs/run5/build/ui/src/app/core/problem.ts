import { HttpErrorResponse } from '@angular/common/http';

/** The decided error, ready to show: one shape for every failed call (D4). */
export interface ParsedProblem {
  readonly status: number;
  /** Last part of the problem type, for example 'badRequest'; '' when absent or about:blank. */
  readonly type: string;
  readonly title?: string;
  readonly detail?: string;
  readonly instance?: string;
  readonly traceId?: string;
  /** The text the UI shows. */
  readonly message: string;
}

export const GENERIC_MESSAGES = {
  unauthorized: 'Your session has expired. Please log in again.',
  forbidden: 'You are not authorised to perform this action.',
  unavailable: 'The service is temporarily unavailable. Please try again later.',
  unexpected: 'An unexpected error occurred.',
} as const;

/** Generic text per status, used when the body has neither detail nor title. */
export function genericMessage(status: number): string {
  switch (status) {
    case 401:
      return GENERIC_MESSAGES.unauthorized;
    case 403:
      return GENERIC_MESSAGES.forbidden;
    case 0:
    case 503:
    case 504:
      return GENERIC_MESSAGES.unavailable;
    default:
      return GENERIC_MESSAGES.unexpected;
  }
}

/**
 * 'urn:problem-type:simpl:badRequest' gives 'badRequest',
 * 'https://example.org/problems/not-found' gives 'not-found',
 * 'about:blank', '' and undefined give ''.
 */
export function problemTypeName(type: unknown): string {
  if (typeof type !== 'string') {
    return '';
  }
  const trimmed = type.trim();
  if (trimmed === '' || trimmed === 'about:blank') {
    return '';
  }
  const withoutQuery = trimmed.split(/[?#]/u)[0] ?? '';
  const parts = withoutQuery.split(/[:/]/u).filter((p) => p !== '');
  return parts.length > 0 ? (parts[parts.length - 1] ?? '') : '';
}

function textOrUndefined(value: unknown): string | undefined {
  return typeof value === 'string' && value.trim() !== '' ? value : undefined;
}

function bodyAsObject(body: unknown): Record<string, unknown> | undefined {
  if (body !== null && typeof body === 'object' && !(body instanceof Blob) && !(body instanceof ProgressEvent)) {
    return body as Record<string, unknown>;
  }
  if (typeof body === 'string' && body.trim().startsWith('{')) {
    try {
      const parsed: unknown = JSON.parse(body);
      return parsed !== null && typeof parsed === 'object' ? (parsed as Record<string, unknown>) : undefined;
    } catch {
      return undefined;
    }
  }
  return undefined;
}

/** The one problem parser used everywhere. Accepts anything a call can throw. */
export function parseProblem(error: unknown): ParsedProblem {
  let status = 0;
  let body: Record<string, unknown> | undefined;
  if (error instanceof HttpErrorResponse) {
    status = error.status;
    body = bodyAsObject(error.error);
  } else if (error !== null && typeof error === 'object' && 'status' in error) {
    const candidate = (error as { status: unknown }).status;
    status = typeof candidate === 'number' ? candidate : 0;
    body = bodyAsObject((error as { error?: unknown }).error);
  } else {
    // A thrown Error or anything else: not an HTTP answer.
    return { status: -1, type: '', message: GENERIC_MESSAGES.unexpected };
  }
  const bodyStatus = typeof body?.['status'] === 'number' ? body['status'] : undefined;
  const effectiveStatus = status === 0 && bodyStatus !== undefined ? bodyStatus : status;
  const detail = textOrUndefined(body?.['detail']);
  const title = textOrUndefined(body?.['title']);
  return {
    status: effectiveStatus,
    type: problemTypeName(body?.['type']),
    title,
    detail,
    instance: textOrUndefined(body?.['instance']),
    traceId: textOrUndefined(body?.['traceId']),
    message: detail ?? title ?? genericMessage(effectiveStatus),
  };
}

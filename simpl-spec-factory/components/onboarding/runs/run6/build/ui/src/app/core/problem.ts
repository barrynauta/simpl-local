import { HttpErrorResponse } from '@angular/common/http';

/** An error as the UI shows it. `message` is the text on screen. */
export interface UiError {
  status: number;
  /** Last segment of the problem type (for example `notFound`), or a UI key: network, timeout, unknown. */
  typeKey: string;
  title?: string;
  detail?: string;
  traceId?: string;
  message: string;
}

/** Default texts per problem type, used when the answer has neither detail nor title. Listed in README.md. */
export const DEFAULT_ERROR_TEXTS: Record<string, string> = {
  badRequest: 'The request is not valid. Please check the data and try again.',
  unauthorized: 'Your session has expired or you are not logged in. Please log in again.',
  forbidden: 'You do not have permission to perform this operation.',
  notFound: 'The requested resource was not found.',
  conflict: 'The operation conflicts with the current state of the resource.',
  payloadTooLarge: 'The file is too large to be uploaded.',
  unprocessableEntity: 'The request could not be processed.',
  mimeTypeNotSupported: 'Mime type not supported',
  internalServerError: 'An unexpected error occurred on the server. Please try again later.',
  serviceUnavailable: 'The service is temporarily unavailable. Please try again later.',
  gatewayTimeout: 'The service did not answer in time. Please try again later.',
  methodNotAllowed: 'This operation is not allowed.',
  notAcceptable: 'The requested format is not available.',
  unsupportedMediaType: 'The content type of the request is not supported.',
  badGateway: 'A service needed for this operation cannot be reached. Please try again later.',
  network: 'The service cannot be reached. Please check your connection and try again later.',
  timeout: 'The request timed out. Please try again later.',
  unknown: 'An unexpected error occurred. Please try again later.',
};

const STATUS_TO_TYPE: Record<number, string> = {
  400: 'badRequest',
  401: 'unauthorized',
  403: 'forbidden',
  404: 'notFound',
  405: 'methodNotAllowed',
  406: 'notAcceptable',
  409: 'conflict',
  413: 'payloadTooLarge',
  415: 'unsupportedMediaType',
  422: 'unprocessableEntity',
  500: 'internalServerError',
  502: 'badGateway',
  503: 'serviceUnavailable',
  504: 'gatewayTimeout',
};

/**
 * Returns the problem type name of an RFC 9457 `type`.
 * URN types (`urn:problem-type:simpl:notFound`) are split on ':' and the last segment is taken.
 * URL types (`https://example.org/problems/notFound`) give their last path segment.
 * `about:blank`, empty and missing types give null.
 */
export function parseProblemType(type: unknown): string | null {
  if (typeof type !== 'string') {
    return null;
  }
  const t = type.trim();
  if (!t || t.toLowerCase() === 'about:blank') {
    return null;
  }
  if (t.toLowerCase().startsWith('urn:')) {
    const parts = t.split(':').filter((p) => p.length > 0);
    return parts.length > 1 ? parts[parts.length - 1] : null;
  }
  if (t.includes('/')) {
    const noQuery = t.split('#')[0].split('?')[0].replace(/\/+$/, '');
    const seg = noQuery.substring(noQuery.lastIndexOf('/') + 1);
    return seg || null;
  }
  if (t.includes(':')) {
    const parts = t.split(':').filter((p) => p.length > 0);
    return parts[parts.length - 1] || null;
  }
  return t;
}

export function typeKeyForStatus(status: number): string {
  if (status === 0) {
    return 'network';
  }
  if (STATUS_TO_TYPE[status]) {
    return STATUS_TO_TYPE[status];
  }
  if (status >= 500) {
    return 'internalServerError';
  }
  if (status >= 400) {
    return 'badRequest';
  }
  return 'unknown';
}

export function defaultTextFor(typeKey: string, status = 0): string {
  return (
    DEFAULT_ERROR_TEXTS[typeKey] ??
    DEFAULT_ERROR_TEXTS[typeKeyForStatus(status)] ??
    DEFAULT_ERROR_TEXTS['unknown']
  );
}

function nonEmpty(v: unknown): string | undefined {
  return typeof v === 'string' && v.trim().length > 0 ? v : undefined;
}

function parseBody(body: unknown): Record<string, unknown> | null {
  if (body && typeof body === 'object' && !(body instanceof Blob) && !(body instanceof ArrayBuffer)) {
    return body as Record<string, unknown>;
  }
  if (typeof body === 'string' && body.trim().startsWith('{')) {
    try {
      const parsed = JSON.parse(body);
      return parsed && typeof parsed === 'object' ? (parsed as Record<string, unknown>) : null;
    } catch {
      return null;
    }
  }
  return null;
}

/** Builds a UiError from a problem body and an HTTP status. */
export function fromProblem(status: number, body: unknown): UiError {
  const p = parseBody(body);
  const parsedType = p ? parseProblemType(p['type']) : null;
  const typeKey = parsedType ?? typeKeyForStatus(status);
  const detail = p ? nonEmpty(p['detail']) : undefined;
  // Only take a title from a problem-like body: a plain gateway body has no RFC 9457 members.
  const title = p ? nonEmpty(p['title']) : undefined;
  const traceId = p ? nonEmpty(p['traceId']) : undefined;
  return {
    status,
    typeKey,
    title,
    detail,
    traceId,
    message: detail ?? title ?? defaultTextFor(typeKey, status),
  };
}

/** Converts anything thrown by an API call into the error the UI shows. */
export function toUiError(err: unknown): UiError {
  if (err && typeof err === 'object' && (err as { name?: string }).name === 'TimeoutError') {
    return { status: 0, typeKey: 'timeout', message: DEFAULT_ERROR_TEXTS['timeout'] };
  }
  if (err instanceof HttpErrorResponse) {
    if (err.status === 0) {
      return { status: 0, typeKey: 'network', message: DEFAULT_ERROR_TEXTS['network'] };
    }
    return fromProblem(err.status, err.error);
  }
  if (err && typeof err === 'object' && 'uiError' in err) {
    return (err as { uiError: UiError }).uiError;
  }
  return { status: 0, typeKey: 'unknown', message: DEFAULT_ERROR_TEXTS['unknown'] };
}

/** A UI-side error with a fixed text (for example a failed precondition in the browser). */
export function localError(message: string): UiError {
  return { status: 0, typeKey: 'unknown', message };
}

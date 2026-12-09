import { HttpErrorResponse } from '@angular/common/http';

/**
 * Error answers of the backend (decision D4, D62): application/problem+json
 * {type, title, status, detail, instance, traceId?}. type is a URN such as
 * urn:problem-type:simpl:notFound (last segment after ':'), a URL (last segment after '/'),
 * or about:blank (Spring defaults for 405 and 406). The body may be missing.
 */
export type ProblemName =
  | 'badRequest'
  | 'unauthorized'
  | 'forbidden'
  | 'notFound'
  | 'methodNotAllowed'
  | 'notAcceptable'
  | 'conflict'
  | 'payloadTooLarge'
  | 'unsupportedMediaType'
  | 'unprocessableEntity'
  | 'internalServerError'
  | 'serviceUnavailable'
  | 'gatewayTimeout'
  | 'networkError'
  | 'timeout'
  | 'unknown';

/** Decided fixed texts, shown when the answer has no detail (listed in README.md). */
export const PROBLEM_TEXTS: Record<ProblemName, string> = {
  badRequest: 'The request is not valid. Check the data you entered and try again.',
  unauthorized: 'Your session has expired or you are not logged in. Please log in again.',
  forbidden: 'You do not have the necessary permissions to perform this operation.',
  notFound: 'The requested item was not found. It may have been deleted.',
  methodNotAllowed: 'This operation is not allowed.',
  notAcceptable: 'The server cannot answer in a format this page understands.',
  conflict: 'The operation conflicts with the current state of the item. Reload the page and try again.',
  payloadTooLarge: 'The file or data you sent is too large.',
  unsupportedMediaType: 'The file type or data format is not supported.',
  unprocessableEntity: 'The data could not be processed. Check the values you entered.',
  internalServerError: 'An unexpected error occurred on the server. Please try again later.',
  serviceUnavailable: 'The service is currently unavailable. Please try again later.',
  gatewayTimeout: 'The service did not answer in time. Please try again later.',
  networkError: 'The service is currently unavailable. Please try again later.',
  timeout: 'The service did not answer in time. Please try again later.',
  unknown: 'An unexpected error occurred. Please try again later.',
};

const STATUS_TO_NAME: Record<number, ProblemName> = {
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
  502: 'serviceUnavailable',
  503: 'serviceUnavailable',
  504: 'gatewayTimeout',
};

const KNOWN = new Set<string>(Object.keys(PROBLEM_TEXTS));

export interface ParsedProblem {
  name: ProblemName;
  status: number;
  /** The raw last segment of type, when present. */
  typeSegment?: string;
  title?: string;
  detail?: string;
  traceId?: string;
  /** The text to show to the user. */
  message: string;
}

/** Last segment of a problem type: URN split on ':', URL split on '/'. */
export function problemTypeSegment(type: unknown): string | undefined {
  if (typeof type !== 'string') return undefined;
  const t = type.trim();
  if (!t || t === 'about:blank') return undefined;
  let seg: string;
  if (/^[a-z][a-z0-9+.-]*:\/\//i.test(t)) {
    const noQuery = t.split(/[?#]/)[0].replace(/\/+$/, '');
    seg = noQuery.substring(noQuery.lastIndexOf('/') + 1);
  } else if (t.includes(':')) {
    seg = t.substring(t.lastIndexOf(':') + 1);
  } else {
    seg = t.substring(t.lastIndexOf('/') + 1);
  }
  return seg || undefined;
}

function bodyObject(body: unknown): Record<string, unknown> | null {
  if (!body) return null;
  if (typeof body === 'string') {
    try {
      const parsed = JSON.parse(body);
      return parsed && typeof parsed === 'object' ? (parsed as Record<string, unknown>) : null;
    } catch {
      return null;
    }
  }
  if (body instanceof ArrayBuffer || (typeof Blob !== 'undefined' && body instanceof Blob)) return null;
  return typeof body === 'object' ? (body as Record<string, unknown>) : null;
}

/** Builds the user-facing problem from an HTTP status and (optional) problem body. */
export function parseProblemBody(status: number, body: unknown): ParsedProblem {
  const b = bodyObject(body);
  const seg = problemTypeSegment(b?.['type']);
  let name: ProblemName;
  if (seg && KNOWN.has(seg) && seg !== 'networkError' && seg !== 'timeout' && seg !== 'unknown') {
    name = seg as ProblemName;
  } else {
    name = STATUS_TO_NAME[status] ?? (status >= 500 ? 'internalServerError' : status >= 400 ? 'badRequest' : 'unknown');
  }
  const detail = typeof b?.['detail'] === 'string' && (b['detail'] as string).trim() ? (b['detail'] as string) : undefined;
  const title = typeof b?.['title'] === 'string' ? (b['title'] as string) : undefined;
  const traceId = typeof b?.['traceId'] === 'string' ? (b['traceId'] as string) : undefined;
  const bodyStatus = typeof b?.['status'] === 'number' ? (b['status'] as number) : undefined;
  return {
    name,
    status: status || bodyStatus || 0,
    typeSegment: seg,
    title,
    detail,
    traceId,
    message: detail ?? PROBLEM_TEXTS[name],
  };
}

/** Marker error thrown by the API interceptor when the time limit is reached. */
export class RequestTimeoutError extends Error {
  constructor() {
    super('timeout');
    this.name = 'RequestTimeoutError';
  }
}

/** Turns any error of an API call into the problem to show. Never returns an empty message. */
export function toProblem(err: unknown): ParsedProblem {
  if (err instanceof RequestTimeoutError || (err as { name?: string })?.name === 'TimeoutError') {
    return { name: 'timeout', status: 0, message: PROBLEM_TEXTS.timeout };
  }
  if (err instanceof HttpErrorResponse) {
    if (err.status === 0) {
      return { name: 'networkError', status: 0, message: PROBLEM_TEXTS.networkError };
    }
    return parseProblemBody(err.status, err.error);
  }
  const maybe = err as { status?: unknown; error?: unknown } | null;
  if (maybe && typeof maybe.status === 'number') {
    if (maybe.status === 0) return { name: 'networkError', status: 0, message: PROBLEM_TEXTS.networkError };
    return parseProblemBody(maybe.status, maybe.error);
  }
  return { name: 'unknown', status: 0, message: PROBLEM_TEXTS.unknown };
}

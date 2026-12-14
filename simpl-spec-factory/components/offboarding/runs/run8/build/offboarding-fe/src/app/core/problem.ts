import { HttpErrorResponse } from '@angular/common/http';
import { TimeoutError } from 'rxjs';

/** Status each problem type of the contract is given with (offboarding-v1.yaml). */
export const PROBLEM_STATUS: Record<string, number> = {
  invalidInput: 400,
  authenticationRequired: 401,
  accessDenied: 403,
  resourceNotFound: 404,
  methodNotAllowed: 405,
  notAcceptable: 406,
  invalidState: 409,
  resourceInUse: 409,
  sameOperator: 409,
  payloadTooLarge: 413,
  unsupportedMediaType: 415,
  internalError: 500,
  dependencyUnavailable: 503,
};

/** Types with a text of their own. methodNotAllowed has none and shows the unexpected-answer text (P5, A31). */
const OWN_TEXT = new Set(Object.keys(PROBLEM_STATUS).filter((code) => code !== 'methodNotAllowed'));

export type Failure = { kind: 'noAnswer' } | { kind: 'answer'; status: number; code?: string; instance?: string };

/** The code of a problem type: the part after the last ':' (URN) or '/' (URL). */
export function problemCode(type: unknown): string | undefined {
  if (typeof type !== 'string' || type.trim() === '') {
    return undefined;
  }
  const parts = type.trim().split(/[:/]/);
  const last = parts[parts.length - 1];
  return last === '' ? undefined : last;
}

export function classify(error: unknown): Failure {
  if (error instanceof TimeoutError) {
    return { kind: 'noAnswer' };
  }
  if (error instanceof HttpErrorResponse) {
    if (error.status === 0) {
      return { kind: 'noAnswer' };
    }
    let body: unknown = error.error;
    if (typeof body === 'string') {
      try {
        body = JSON.parse(body);
      } catch {
        body = undefined;
      }
    }
    const problem = body && typeof body === 'object' ? (body as Record<string, unknown>) : {};
    const instance = typeof problem['instance'] === 'string' ? (problem['instance'] as string) : undefined;
    return { kind: 'answer', status: error.status, code: problemCode(problem['type']), instance };
  }
  return { kind: 'noAnswer' };
}

/**
 * The known code of an answer, or undefined when the UI does not know the answer:
 * no problem body, an unknown type, or a type that does not belong to the status (C29).
 */
export function knownCode(failure: Failure): string | undefined {
  if (failure.kind !== 'answer' || !failure.code) {
    return undefined;
  }
  if (!OWN_TEXT.has(failure.code) || PROBLEM_STATUS[failure.code] !== failure.status) {
    return undefined;
  }
  return failure.code;
}

export type ErrorContext = 'offboard' | 'forcedRequest' | 'forcedReview';

export interface ReRead {
  status?: string;
  isAuthority?: boolean;
}

/** The text key of an error state (SCREENS D1.7 and D2 errors). The detail of the problem is never used. */
export function errorTextKey(failure: Failure, context: ErrorContext, reRead?: ReRead): string {
  if (failure.kind === 'noAnswer') {
    return 'offb.error.noAnswer';
  }
  const code = knownCode(failure);
  if (!code) {
    return 'offb.error.unknown';
  }
  if (code === 'invalidState') {
    if (context === 'forcedRequest') {
      return 'offb.error.invalidState.notForceable';
    }
    if (context === 'forcedReview') {
      return 'offb.error.invalidState.forcedNotPending';
    }
    if (reRead?.status === 'OFFBOARDED') {
      return 'offb.error.invalidState.offboarded';
    }
    if (reRead?.isAuthority === true) {
      return 'offb.error.invalidState.authority';
    }
    return 'offb.error.invalidState';
  }
  if (code === 'resourceInUse' && context !== 'offboard') {
    return 'offb.error.resourceInUse.forced';
  }
  return `offb.error.${code}`;
}

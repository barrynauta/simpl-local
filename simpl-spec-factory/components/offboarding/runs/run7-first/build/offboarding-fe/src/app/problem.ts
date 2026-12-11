import { ParticipantStatus } from './models';

export const PROBLEM_CODES = [
  'invalidInput',
  'authenticationRequired',
  'accessDenied',
  'resourceNotFound',
  'notAcceptable',
  'methodNotAllowed',
  'invalidState',
  'resourceInUse',
  'sameOperator',
  'payloadTooLarge',
  'unsupportedMediaType',
  'internalError',
  'dependencyUnavailable',
] as const;
export type ProblemCode = (typeof PROBLEM_CODES)[number];

/** The flow an error belongs to: D1 (off-boarding) or D2 (forced request and its review). */
export type ErrorFlow = 'offboard' | 'forcedRequest' | 'forcedReview';

export interface ApiError {
  status: number;
  code: ProblemCode | null;
  instance?: string;
  timedOut?: boolean;
}

export interface Reread {
  status?: ParticipantStatus;
  isAuthority?: boolean;
}

/** The problem type is a URN: take its last part (P5). Anything else is unknown. */
export function problemCode(body: unknown): ProblemCode | null {
  if (!body || typeof body !== 'object') {
    return null;
  }
  const type = (body as { type?: unknown }).type;
  if (typeof type !== 'string') {
    return null;
  }
  const last = type.split(':').pop() ?? '';
  return (PROBLEM_CODES as readonly string[]).includes(last) ? (last as ProblemCode) : null;
}

export function problemInstance(body: unknown): string | undefined {
  if (body && typeof body === 'object') {
    const instance = (body as { instance?: unknown }).instance;
    if (typeof instance === 'string' && instance.length > 0) {
      return instance;
    }
  }
  return undefined;
}

export function toApiError(status: number, body: unknown, timedOut = false): ApiError {
  return { status, code: problemCode(body), instance: problemInstance(body), timedOut };
}

/**
 * The text key of an error answer. The problem type decides, not the status (P5, C29): a 400 or 406 whose type is
 * not invalidInput or notAcceptable, an unknown type and methodNotAllowed all give offb.error.unknown.
 * A missing answer (status 0, or the 75 second limit) gives offb.error.noAnswer.
 */
export function errorTextKey(error: ApiError, flow: ErrorFlow = 'offboard', reread: Reread = {}): string {
  if (error.timedOut || error.status === 0) {
    return 'offb.error.noAnswer';
  }
  if (error.status === 400) {
    return error.code === 'invalidInput' ? 'offb.error.invalidInput' : 'offb.error.unknown';
  }
  if (error.status === 406) {
    return error.code === 'notAcceptable' ? 'offb.error.notAcceptable' : 'offb.error.unknown';
  }
  switch (error.code) {
    case 'invalidInput':
      return 'offb.error.invalidInput';
    case 'notAcceptable':
      return 'offb.error.notAcceptable';
    case 'authenticationRequired':
      return 'offb.error.authenticationRequired';
    case 'accessDenied':
      return 'offb.error.accessDenied';
    case 'resourceNotFound':
      return 'offb.error.resourceNotFound';
    case 'sameOperator':
      return 'offb.error.sameOperator';
    case 'payloadTooLarge':
      return 'offb.error.payloadTooLarge';
    case 'unsupportedMediaType':
      return 'offb.error.unsupportedMediaType';
    case 'internalError':
      return 'offb.error.internalError';
    case 'dependencyUnavailable':
      return 'offb.error.dependencyUnavailable';
    case 'resourceInUse':
      return flow === 'offboard' ? 'offb.error.resourceInUse' : 'offb.error.resourceInUse.forced';
    case 'invalidState':
      return invalidStateKey(flow, reread);
    default:
      return 'offb.error.unknown';
  }
}

/** 409 invalidState: the text is chosen from the participant read again, never from the problem detail (U5, AC16). */
export function invalidStateKey(flow: ErrorFlow, reread: Reread): string {
  if (flow === 'forcedRequest') {
    return 'offb.error.invalidState.notForceable';
  }
  if (flow === 'forcedReview') {
    return 'offb.error.invalidState.forcedNotPending';
  }
  if (reread.status === 'OFFBOARDED') {
    return 'offb.error.invalidState.offboarded';
  }
  if (reread.isAuthority === true) {
    return 'offb.error.invalidState.authority';
  }
  return 'offb.error.invalidState';
}

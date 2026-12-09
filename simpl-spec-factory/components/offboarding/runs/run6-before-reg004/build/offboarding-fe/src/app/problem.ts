/** Problem types of the Offboarding contract (offboarding-v1.yaml). */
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

/** The code of a problem type: after the last ':' of a URN, or the last path segment of a URL. */
export function problemCode(body: unknown): string | null {
  const raw = body && typeof body === 'object' ? (body as { type?: unknown }).type : null;
  if (typeof raw !== 'string' || !raw.trim()) {
    return null;
  }
  const s = raw.trim();
  const code = /^[a-z][a-z0-9+.-]*:\/\//i.test(s) ? s.split('/').filter(Boolean).pop() : s.split(':').pop();
  return code ? code : null;
}

export function isKnownProblemCode(code: string | null): code is ProblemCode {
  return code !== null && (PROBLEM_CODES as readonly string[]).includes(code);
}

export type Operation = 'offboard' | 'forcedCreate' | 'forcedConfirm' | 'forcedCancel';

export interface ErrorContext {
  operation: Operation;
  /** The participant as read again after the error. */
  status?: string;
  isAuthority?: boolean;
}

/** Text key for an error. The type decides, not the status (P5, C29). */
export function errorKey(code: string | null, ctx: ErrorContext): string {
  if (!isKnownProblemCode(code)) {
    return 'offb.error.unknown';
  }
  const forced = ctx.operation !== 'offboard';
  switch (code) {
    case 'invalidInput':
      return 'offb.error.invalidInput';
    case 'authenticationRequired':
      return 'offb.error.authenticationRequired';
    case 'accessDenied':
      return 'offb.error.accessDenied';
    case 'resourceNotFound':
      return 'offb.error.resourceNotFound';
    case 'notAcceptable':
      return 'offb.error.notAcceptable';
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
      return forced ? 'offb.error.resourceInUse.forced' : 'offb.error.resourceInUse';
    case 'invalidState':
      if (ctx.operation === 'forcedCreate') {
        return 'offb.error.invalidState.notForceable';
      }
      if (forced) {
        return 'offb.error.invalidState.forcedNotPending';
      }
      if (ctx.status === 'OFFBOARDED') {
        return 'offb.error.invalidState.offboarded';
      }
      if (ctx.isAuthority === true) {
        return 'offb.error.invalidState.authority';
      }
      return 'offb.error.invalidState';
    default:
      return 'offb.error.unknown';
  }
}

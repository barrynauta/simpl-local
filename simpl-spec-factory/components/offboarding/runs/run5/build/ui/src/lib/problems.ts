// Problem answers (RFC 9457). The text is chosen from the problem type, never from title or detail (P5).

export const PROBLEM_TYPES = [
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
] as const

export type ProblemType = (typeof PROBLEM_TYPES)[number]

/** The HTTP status each decided problem type comes with (offboarding-v1.yaml). */
export const PROBLEM_STATUS: Record<ProblemType, number> = {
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
}

/**
 * The last part of a problem type: 'urn:problem-type:simpl:offboarding:invalidState' gives 'invalidState'
 * (split on ':'), 'https://example.org/problems/invalidState' gives 'invalidState' (split on '/').
 */
export function parseProblemType(type: unknown): string | null {
  if (typeof type !== 'string') return null
  let value = type.trim()
  if (!value) return null
  if (/^urn:/i.test(value)) {
    const parts = value.split(':')
    return parts[parts.length - 1] || null
  }
  value = value.split(/[?#]/)[0].replace(/\/+$/, '')
  const parts = value.split('/')
  return parts[parts.length - 1] || null
}

export function isKnownProblemType(type: string | null): type is ProblemType {
  return !!type && (PROBLEM_TYPES as readonly string[]).includes(type)
}

/** Where the error happened: the off-boarding (D1), the forced request (D2.1), or its review (D2.3, D2.4). */
export type ErrorContext = 'offboard' | 'request' | 'review'

export interface RereadParticipant {
  status?: string
  isAuthority?: boolean
}

/**
 * The text key for an error answer (SCREENS D1.7 and D2 errors, P5, C29). A type the UI does not know, an
 * answer without a problem body, a known status with an unknown type, or a type that does not belong to
 * the status gives the unexpected-answer text. methodNotAllowed has no text of its own (P5).
 */
export function errorTextKey(
  type: string | null,
  status: number,
  context: ErrorContext,
  reread?: RereadParticipant | null,
): string {
  if (!isKnownProblemType(type) || PROBLEM_STATUS[type] !== status) return 'offb.error.unknown'
  switch (type) {
    case 'methodNotAllowed':
      return 'offb.error.unknown'
    case 'invalidState':
      if (context === 'request') return 'offb.error.invalidState.notForceable'
      if (context === 'review') return 'offb.error.invalidState.forcedNotPending'
      if (reread?.status === 'OFFBOARDED') return 'offb.error.invalidState.offboarded'
      if (reread?.isAuthority === true) return 'offb.error.invalidState.authority'
      return 'offb.error.invalidState'
    case 'resourceInUse':
      return context === 'offboard' ? 'offb.error.resourceInUse' : 'offb.error.resourceInUse.forced'
    default:
      return `offb.error.${type}`
  }
}

/** Problem types of the Offboarding contract and the status each one belongs to. */
const TYPE_STATUS: Record<string, number> = {
  invalidInput: 400,
  authenticationRequired: 401,
  accessDenied: 403,
  resourceNotFound: 404,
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
 * The last part of a problem type: after the last ':' of a URN, or after the last '/' of a URL.
 * Returns null when there is nothing usable.
 */
export function problemTypeOf(type: unknown): string | null {
  if (typeof type !== 'string') return null
  let s = type.trim().replace(/[?#].*$/, '').replace(/\/+$/, '')
  if (!s) return null
  s = s.slice(s.lastIndexOf('/') + 1)
  s = s.slice(s.lastIndexOf(':') + 1)
  return s || null
}

export type ProblemContext = 'offboard' | 'forcedCreate' | 'forcedDecide'

export interface RereadHint {
  status?: string
  isAuthority?: boolean
}

/**
 * The text key for an error answer. The type decides, but only together with its own status:
 * a known status with another or an unknown type gives the unexpected-answer text (C29).
 */
export function errorTextKey(
  status: number,
  rawType: unknown,
  ctx: ProblemContext = 'offboard',
  reread: RereadHint | null = null,
): string {
  const type = problemTypeOf(rawType)
  if (!type || TYPE_STATUS[type] !== status) return 'offb.error.unknown'
  switch (type) {
    case 'invalidState':
      if (ctx === 'forcedCreate') return 'offb.error.invalidState.notForceable'
      if (ctx === 'forcedDecide') return 'offb.error.invalidState.forcedNotPending'
      if (reread?.status === 'OFFBOARDED') return 'offb.error.invalidState.offboarded'
      if (reread?.isAuthority === true) return 'offb.error.invalidState.authority'
      return 'offb.error.invalidState'
    case 'resourceInUse':
      return ctx === 'offboard' ? 'offb.error.resourceInUse' : 'offb.error.resourceInUse.forced'
    case 'sameOperator':
      return ctx === 'forcedDecide' ? 'offb.error.sameOperator' : 'offb.error.unknown'
    default:
      return `offb.error.${type}`
  }
}

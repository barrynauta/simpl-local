/**
 * Problem answers (RFC 9457) of the Offboarding API. The type is a URN, urn:problem-type:simpl:offboarding:<type>,
 * read by splitting on ':' (decision D4); the text shown is chosen from the type, checked against the HTTP status
 * (PATTERNS P5, C29). Anything else is an unknown answer.
 */
export const PROBLEM_PREFIX = ['urn', 'problem-type', 'simpl', 'offboarding']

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
}

export interface Problem {
  type: string
  slug: string
  title?: string
  status?: number
  detail?: string
  instance?: string
}

/** The problem type of an answer body, or null when the body is not an Offboarding problem. */
export function parseProblem(body: unknown): Problem | null {
  if (!body || typeof body !== 'object') return null
  const b = body as Record<string, unknown>
  if (typeof b.type !== 'string') return null
  const parts = b.type.split(':')
  if (parts.length !== 5) return null
  for (let i = 0; i < PROBLEM_PREFIX.length; i++) {
    if (parts[i] !== PROBLEM_PREFIX[i]) return null
  }
  const slug = parts[4]
  if (!(slug in PROBLEM_STATUS)) return null
  return {
    type: b.type,
    slug,
    title: typeof b.title === 'string' ? b.title : undefined,
    status: typeof b.status === 'number' ? b.status : undefined,
    detail: typeof b.detail === 'string' ? b.detail : undefined,
    instance: typeof b.instance === 'string' ? b.instance : undefined,
  }
}

export type Operation = 'offboard' | 'forcedRequest' | 'forcedConfirm' | 'forcedCancel'

export interface ReRead {
  status?: string
  isAuthority?: boolean
}

/** The text key for an error answer (SCREENS D1.7 and D2 errors). status null means no answer. */
export function errorKey(op: Operation, status: number | null, problem: Problem | null, reRead?: ReRead | null): string {
  if (status === null) return 'offb.error.noAnswer'
  if (!problem || PROBLEM_STATUS[problem.slug] !== status) return 'offb.error.unknown'
  const forced = op !== 'offboard'
  switch (problem.slug) {
    case 'invalidInput':
      return 'offb.error.invalidInput'
    case 'authenticationRequired':
      return 'offb.error.authenticationRequired'
    case 'accessDenied':
      return 'offb.error.accessDenied'
    case 'resourceNotFound':
      return 'offb.error.resourceNotFound'
    case 'notAcceptable':
      return 'offb.error.notAcceptable'
    case 'payloadTooLarge':
      return 'offb.error.payloadTooLarge'
    case 'unsupportedMediaType':
      return 'offb.error.unsupportedMediaType'
    case 'internalError':
      return 'offb.error.internalError'
    case 'dependencyUnavailable':
      return 'offb.error.dependencyUnavailable'
    case 'sameOperator':
      return 'offb.error.sameOperator'
    case 'resourceInUse':
      return forced ? 'offb.error.resourceInUse.forced' : 'offb.error.resourceInUse'
    case 'invalidState':
      if (op === 'forcedRequest') return 'offb.error.invalidState.notForceable'
      if (forced) return 'offb.error.invalidState.forcedNotPending'
      if (reRead?.status === 'OFFBOARDED') return 'offb.error.invalidState.offboarded'
      if (reRead?.isAuthority === true) return 'offb.error.invalidState.authority'
      return 'offb.error.invalidState'
    default:
      return 'offb.error.unknown'
  }
}

/** A 400 that refused the reason sends the operator back to the form (D1.7 first row). */
export function reasonRefused(status: number | null, problem: Problem | null): boolean {
  return status === 400 && problem?.slug === 'invalidInput' && /reason/i.test(problem.detail ?? '')
}

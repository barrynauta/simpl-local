import { ApiError, NoAnswerError } from './http'

export type Operation = 'offboard' | 'forcedCreate' | 'forcedConfirm' | 'forcedCancel'

export interface Reread {
  status?: string
  isAuthority?: boolean
}

export interface ErrorContext {
  operation: Operation
  reread?: Reread | null
}

/** Statuses a type is tied to when the contract says the status matters (C29). */
const STRICT: Record<string, number> = { invalidInput: 400, notAcceptable: 406 }

const KNOWN = [
  'invalidInput',
  'authenticationRequired',
  'accessDenied',
  'resourceNotFound',
  'notAcceptable',
  'invalidState',
  'resourceInUse',
  'sameOperator',
  'payloadTooLarge',
  'unsupportedMediaType',
  'internalError',
  'dependencyUnavailable',
]

export function errorTextKey(err: unknown, ctx: ErrorContext): string {
  if (err instanceof NoAnswerError) return 'offb.error.noAnswer'
  if (!(err instanceof ApiError) || !err.problemType) return 'offb.error.unknown'
  const [base, variant] = err.problemType.split('.', 2)
  if (!KNOWN.includes(base)) return 'offb.error.unknown'
  if (STRICT[base] !== undefined && STRICT[base] !== err.status) return 'offb.error.unknown'
  if ((err.status === 400 || err.status === 406) && STRICT[base] !== err.status) return 'offb.error.unknown'
  switch (base) {
    case 'invalidState': {
      if (variant && ['offboarded', 'authority', 'forcedNotPending', 'notForceable'].includes(variant)) {
        return `offb.error.invalidState.${variant}`
      }
      if (ctx.operation === 'forcedCreate') return 'offb.error.invalidState.notForceable'
      if (ctx.operation === 'forcedConfirm' || ctx.operation === 'forcedCancel') return 'offb.error.invalidState.forcedNotPending'
      if (ctx.reread?.status === 'OFFBOARDED') return 'offb.error.invalidState.offboarded'
      if (ctx.reread?.isAuthority === true) return 'offb.error.invalidState.authority'
      return 'offb.error.invalidState'
    }
    case 'resourceInUse':
      return variant === 'forced' || ctx.operation !== 'offboard' ? 'offb.error.resourceInUse.forced' : 'offb.error.resourceInUse'
    default:
      return `offb.error.${base}`
  }
}

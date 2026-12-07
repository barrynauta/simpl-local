import { describe, expect, it } from 'vitest'
import { ApiError, NoAnswerError, parseProblemType } from '../src/api/http'
import { errorTextKey } from '../src/api/errors'
import { t } from '../src/texts'
import { parsePage, parseStatuses } from '../src/filter'

describe('problem type parser', () => {
  it('takes the part after the last colon of a URN', () => {
    expect(parseProblemType('urn:problem-type:simpl:offboarding:invalidState')).toBe('invalidState')
  })
  it('takes the part after the last slash of a URL', () => {
    expect(parseProblemType('https://example.org/problems/offboarding/resourceInUse')).toBe('resourceInUse')
    expect(parseProblemType('https://example.org/problems/internalError/')).toBe('internalError')
    expect(parseProblemType('/problems/accessDenied')).toBe('accessDenied')
  })
  it('keeps variants and bare names, rejects junk', () => {
    expect(parseProblemType('urn:problem-type:simpl:offboarding:invalidState.offboarded')).toBe('invalidState.offboarded')
    expect(parseProblemType('sameOperator')).toBe('sameOperator')
    expect(parseProblemType('')).toBeNull()
    expect(parseProblemType(undefined)).toBeNull()
    expect(parseProblemType(42)).toBeNull()
  })
})

const U = (type: string, status: number) => new ApiError(status, parseProblemType(`urn:problem-type:simpl:offboarding:${type}`))

describe('error text mapping, one per problem type of the contract', () => {
  const cases: [string, number, string][] = [
    ['invalidInput', 400, 'offb.error.invalidInput'],
    ['authenticationRequired', 401, 'offb.error.authenticationRequired'],
    ['accessDenied', 403, 'offb.error.accessDenied'],
    ['resourceNotFound', 404, 'offb.error.resourceNotFound'],
    ['notAcceptable', 406, 'offb.error.notAcceptable'],
    ['methodNotAllowed', 405, 'offb.error.unknown'],
    ['invalidState', 409, 'offb.error.invalidState'],
    ['invalidState.offboarded', 409, 'offb.error.invalidState.offboarded'],
    ['invalidState.authority', 409, 'offb.error.invalidState.authority'],
    ['invalidState.forcedNotPending', 409, 'offb.error.invalidState.forcedNotPending'],
    ['invalidState.notForceable', 409, 'offb.error.invalidState.notForceable'],
    ['resourceInUse', 409, 'offb.error.resourceInUse'],
    ['resourceInUse.forced', 409, 'offb.error.resourceInUse.forced'],
    ['sameOperator', 409, 'offb.error.sameOperator'],
    ['payloadTooLarge', 413, 'offb.error.payloadTooLarge'],
    ['unsupportedMediaType', 415, 'offb.error.unsupportedMediaType'],
    ['internalError', 500, 'offb.error.internalError'],
    ['dependencyUnavailable', 503, 'offb.error.dependencyUnavailable'],
  ]
  for (const [type, status, key] of cases) {
    it(`${status} ${type} shows ${key}`, () => {
      expect(errorTextKey(U(type, status), { operation: 'offboard' })).toBe(key)
      expect(t(key, { organization: 'Acme' })).not.toBe(key)
    })
  }
  it('chooses the invalidState text from the participant read again', () => {
    expect(errorTextKey(U('invalidState', 409), { operation: 'offboard', reread: { status: 'OFFBOARDED' } })).toBe('offb.error.invalidState.offboarded')
    expect(errorTextKey(U('invalidState', 409), { operation: 'offboard', reread: { status: 'ACTIVE', isAuthority: true } })).toBe('offb.error.invalidState.authority')
    expect(errorTextKey(U('invalidState', 409), { operation: 'offboard', reread: { status: 'ACTIVE' } })).toBe('offb.error.invalidState')
  })
  it('chooses the invalidState and resourceInUse text by forced operation', () => {
    expect(errorTextKey(U('invalidState', 409), { operation: 'forcedCreate' })).toBe('offb.error.invalidState.notForceable')
    expect(errorTextKey(U('invalidState', 409), { operation: 'forcedConfirm' })).toBe('offb.error.invalidState.forcedNotPending')
    expect(errorTextKey(U('invalidState', 409), { operation: 'forcedCancel' })).toBe('offb.error.invalidState.forcedNotPending')
    expect(errorTextKey(U('resourceInUse', 409), { operation: 'forcedConfirm' })).toBe('offb.error.resourceInUse.forced')
  })
  it('uses the unexpected-answer text when status and type do not fit (C29)', () => {
    expect(errorTextKey(U('internalError', 400), { operation: 'offboard' })).toBe('offb.error.unknown')
    expect(errorTextKey(U('invalidInput', 406), { operation: 'offboard' })).toBe('offb.error.unknown')
    expect(errorTextKey(U('somethingNew', 500), { operation: 'offboard' })).toBe('offb.error.unknown')
    expect(errorTextKey(new ApiError(502, null), { operation: 'offboard' })).toBe('offb.error.unknown')
    expect(errorTextKey(new Error('x'), { operation: 'offboard' })).toBe('offb.error.unknown')
  })
  it('maps no answer', () => {
    expect(errorTextKey(new NoAnswerError(), { operation: 'offboard' })).toBe('offb.error.noAnswer')
  })
})

describe('statuses filter parsing', () => {
  it('accepts repeated and comma separated values', () => {
    expect(parseStatuses(['ACTIVE', 'OFFBOARDED'])).toEqual({ valid: ['ACTIVE', 'OFFBOARDED'], dropped: false })
    expect(parseStatuses('ACTIVE,OFFBOARDING')).toEqual({ valid: ['ACTIVE', 'OFFBOARDING'], dropped: false })
    expect(parseStatuses(['ACTIVE,OFFBOARDING', 'OFFBOARDED'])).toEqual({ valid: ['ACTIVE', 'OFFBOARDING', 'OFFBOARDED'], dropped: false })
  })
  it('drops unknown values and says so', () => {
    expect(parseStatuses('SUSPENDED')).toEqual({ valid: [], dropped: true })
    expect(parseStatuses('ACTIVE,SUSPENDED')).toEqual({ valid: ['ACTIVE'], dropped: true })
    expect(parseStatuses('active')).toEqual({ valid: [], dropped: true })
  })
  it('handles nothing and duplicates', () => {
    expect(parseStatuses(undefined)).toEqual({ valid: [], dropped: false })
    expect(parseStatuses('')).toEqual({ valid: [], dropped: false })
    expect(parseStatuses('ACTIVE,ACTIVE').valid).toEqual(['ACTIVE'])
  })
  it('reads the page from 1', () => {
    expect(parsePage('3')).toBe(3)
    expect(parsePage(undefined)).toBe(1)
    expect(parsePage('0')).toBe(1)
    expect(parsePage('x')).toBe(1)
    expect(parsePage(['2'])).toBe(2)
  })
})

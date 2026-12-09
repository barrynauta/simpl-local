import { describe, expect, it } from 'vitest'
import { errorTextKey, parseProblemType, PROBLEM_STATUS, PROBLEM_TYPES } from '../src/lib/problems'
import { hasText } from '../src/lib/texts'

describe('parseProblemType', () => {
  it('takes the last part of a URN (split on colon)', () => {
    expect(parseProblemType('urn:problem-type:simpl:offboarding:invalidState')).toBe('invalidState')
    expect(parseProblemType('urn:problem-type:simpl:offboarding:sameOperator')).toBe('sameOperator')
  })
  it('takes the last path segment of a URL (split on slash)', () => {
    expect(parseProblemType('https://problems.example.org/simpl/offboarding/resourceInUse')).toBe('resourceInUse')
    expect(parseProblemType('https://problems.example.org/simpl/offboarding/resourceInUse/')).toBe('resourceInUse')
    expect(parseProblemType('/problems/accessDenied?x=1')).toBe('accessDenied')
  })
  it('gives null for a missing or empty type', () => {
    expect(parseProblemType(undefined)).toBeNull()
    expect(parseProblemType('')).toBeNull()
    expect(parseProblemType(42)).toBeNull()
    expect(parseProblemType('about:blank')).toBe('about:blank')
  })
})

describe('errorTextKey', () => {
  it('has a decided text for every problem type that has one', () => {
    for (const type of PROBLEM_TYPES) {
      const key = errorTextKey(type, PROBLEM_STATUS[type], 'offboard')
      expect(hasText(key), key).toBe(true)
    }
  })
  it('methodNotAllowed uses the unexpected-answer text (P5)', () => {
    expect(errorTextKey('methodNotAllowed', 405, 'offboard')).toBe('offb.error.unknown')
  })
  it('a known status with an unknown type or without a body is unexpected (C29)', () => {
    expect(errorTextKey('somethingElse', 400, 'offboard')).toBe('offb.error.unknown')
    expect(errorTextKey(null, 409, 'offboard')).toBe('offb.error.unknown')
    expect(errorTextKey('notAcceptable', 400, 'offboard')).toBe('offb.error.unknown')
    expect(errorTextKey('invalidInput', 406, 'offboard')).toBe('offb.error.unknown')
    expect(errorTextKey(null, 502, 'offboard')).toBe('offb.error.unknown')
  })
  it('chooses the invalidState text from the participant read again (U5)', () => {
    expect(errorTextKey('invalidState', 409, 'offboard', { status: 'OFFBOARDED' })).toBe('offb.error.invalidState.offboarded')
    expect(errorTextKey('invalidState', 409, 'offboard', { status: 'ACTIVE', isAuthority: true })).toBe('offb.error.invalidState.authority')
    expect(errorTextKey('invalidState', 409, 'offboard', { status: 'ACTIVE', isAuthority: false })).toBe('offb.error.invalidState')
    expect(errorTextKey('invalidState', 409, 'offboard', null)).toBe('offb.error.invalidState')
  })
  it('uses the forced texts in D2', () => {
    expect(errorTextKey('invalidState', 409, 'request')).toBe('offb.error.invalidState.notForceable')
    expect(errorTextKey('invalidState', 409, 'review')).toBe('offb.error.invalidState.forcedNotPending')
    expect(errorTextKey('resourceInUse', 409, 'review')).toBe('offb.error.resourceInUse.forced')
    expect(errorTextKey('resourceInUse', 409, 'request')).toBe('offb.error.resourceInUse.forced')
    expect(errorTextKey('sameOperator', 409, 'review')).toBe('offb.error.sameOperator')
  })
})

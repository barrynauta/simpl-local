import { beforeAll, describe, expect, it } from 'vitest'
import { readFileSync } from 'node:fs'
import { errorKey, parseProblem, reasonRefused } from '../src/lib/problems'
import { setTexts, t } from '../src/lib/texts'

const texts = JSON.parse(readFileSync('public/texts.json', 'utf8'))
const org = { organization: 'ACME Corp' }

function problem(slug: string, status: number, extra: Record<string, unknown> = {}) {
  return parseProblem({ type: `urn:problem-type:simpl:offboarding:${slug}`, title: slug, status, detail: 'd', instance: 'urn:uuid:1', ...extra })
}

function shown(op: Parameters<typeof errorKey>[0], status: number | null, slug: string | null, reRead?: { status?: string; isAuthority?: boolean }) {
  return t(errorKey(op, status, slug === null ? null : problem(slug, status ?? 0), reRead), org)
}

beforeAll(() => setTexts(texts))

describe('problem URN parsing', () => {
  it('splits the type on colons and keeps the last part', () => {
    const p = parseProblem({ type: 'urn:problem-type:simpl:offboarding:resourceInUse', status: 409, instance: 'x' })
    expect(p?.slug).toBe('resourceInUse')
    expect(p?.instance).toBe('x')
  })
  it('refuses other namespaces, other lengths and unknown types', () => {
    expect(parseProblem({ type: 'urn:problem-type:simpl:identityProvider:invalidState' })).toBeNull()
    expect(parseProblem({ type: 'urn:problem-type:simpl:offboarding' })).toBeNull()
    expect(parseProblem({ type: 'urn:problem-type:simpl:offboarding:invalidState:extra' })).toBeNull()
    expect(parseProblem({ type: 'urn:problem-type:simpl:offboarding:somethingNew' })).toBeNull()
    expect(parseProblem({ type: 'https://example.org/problem' })).toBeNull()
    expect(parseProblem('text')).toBeNull()
    expect(parseProblem(null)).toBeNull()
  })
})

describe('decided text per problem type (SCREENS D1.7, D2 errors)', () => {
  it('invalidInput', () => expect(shown('offboard', 400, 'invalidInput')).toBe(texts['offb.error.invalidInput']))
  it('invalidInput about the reason goes back to the form', () =>
    expect(reasonRefused(400, problem('invalidInput', 400, { detail: 'The reason is too short' }))).toBe(true))
  it('authenticationRequired', () => expect(shown('offboard', 401, 'authenticationRequired')).toBe(texts['offb.error.authenticationRequired']))
  it('accessDenied', () => expect(shown('offboard', 403, 'accessDenied')).toBe(texts['offb.error.accessDenied']))
  it('resourceNotFound', () => expect(shown('offboard', 404, 'resourceNotFound')).toBe(texts['offb.error.resourceNotFound']))
  it('methodNotAllowed is not expected from the UI and shows the unknown text', () =>
    expect(shown('offboard', 405, 'methodNotAllowed')).toBe(texts['offb.error.unknown']))
  it('notAcceptable', () => expect(shown('offboard', 406, 'notAcceptable')).toBe(texts['offb.error.notAcceptable']))
  it('invalidState, re-read Offboarded', () =>
    expect(shown('offboard', 409, 'invalidState', { status: 'OFFBOARDED' })).toBe(t('offb.error.invalidState.offboarded', org)))
  it('invalidState, re-read authority', () =>
    expect(shown('offboard', 409, 'invalidState', { status: 'ACTIVE', isAuthority: true })).toBe(t('offb.error.invalidState.authority', org)))
  it('invalidState, otherwise', () =>
    expect(shown('offboard', 409, 'invalidState', { status: 'ACTIVE', isAuthority: false })).toBe(t('offb.error.invalidState', org)))
  it('invalidState on a forced request', () =>
    expect(shown('forcedRequest', 409, 'invalidState')).toBe(t('offb.error.invalidState.notForceable', org)))
  it('invalidState on a confirmation or cancellation', () => {
    expect(shown('forcedConfirm', 409, 'invalidState')).toBe(t('offb.error.invalidState.forcedNotPending', org))
    expect(shown('forcedCancel', 409, 'invalidState')).toBe(t('offb.error.invalidState.forcedNotPending', org))
  })
  it('resourceInUse', () => expect(shown('offboard', 409, 'resourceInUse')).toBe(t('offb.error.resourceInUse', org)))
  it('resourceInUse on the forced operations', () =>
    expect(shown('forcedRequest', 409, 'resourceInUse')).toBe(t('offb.error.resourceInUse.forced', org)))
  it('sameOperator', () => expect(shown('forcedConfirm', 409, 'sameOperator')).toBe(t('offb.error.sameOperator', org)))
  it('payloadTooLarge', () => expect(shown('offboard', 413, 'payloadTooLarge')).toBe(texts['offb.error.payloadTooLarge']))
  it('unsupportedMediaType', () => expect(shown('offboard', 415, 'unsupportedMediaType')).toBe(texts['offb.error.unsupportedMediaType']))
  it('internalError', () => expect(shown('offboard', 500, 'internalError')).toBe(texts['offb.error.internalError']))
  it('dependencyUnavailable', () => expect(shown('offboard', 503, 'dependencyUnavailable')).toBe(texts['offb.error.dependencyUnavailable']))
  it('a type that does not match the status is unknown (C29)', () => {
    expect(t(errorKey('offboard', 400, problem('notAcceptable', 406)), org)).toBe(texts['offb.error.unknown'])
    expect(t(errorKey('offboard', 502, null), org)).toBe(texts['offb.error.unknown'])
  })
  it('no answer', () => expect(shown('offboard', null, null)).toBe(texts['offb.error.noAnswer']))
})

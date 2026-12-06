import { describe, expect, it, vi, beforeEach, afterEach } from 'vitest'
import { problemTypeOf, errorTextKey } from '../src/problem'
import { parsePage, parseStatusesParam, offboardAction, credentialReasonKey, pickCredential, pageCount } from '../src/rules'
import { t, hasText, fmtDate } from '../src/texts'
import { applyClaims, decodeToken, rolesOf, session } from '../src/auth'
import * as api from '../src/api'
import type { Participant } from '../src/types'

const URN = 'urn:problem-type:simpl:offboarding:'

describe('problem type parser', () => {
  it('takes the last segment of a URN split on ":"', () => {
    expect(problemTypeOf(URN + 'invalidState')).toBe('invalidState')
  })
  it('takes the last segment of a URL split on "/"', () => {
    expect(problemTypeOf('https://example.org/problems/offboarding/resourceInUse')).toBe('resourceInUse')
    expect(problemTypeOf('https://example.org/problems/offboarding/resourceInUse/')).toBe('resourceInUse')
    expect(problemTypeOf('https://example.org/problems/accessDenied#x')).toBe('accessDenied')
  })
  it('handles a bare word and unusable values', () => {
    expect(problemTypeOf('internalError')).toBe('internalError')
    expect(problemTypeOf('')).toBeNull()
    expect(problemTypeOf(undefined)).toBeNull()
    expect(problemTypeOf(42)).toBeNull()
  })
})

describe('text key per problem type of the contract', () => {
  const table: Array<[string, number, string]> = [
    ['invalidInput', 400, 'offb.error.invalidInput'],
    ['authenticationRequired', 401, 'offb.error.authenticationRequired'],
    ['accessDenied', 403, 'offb.error.accessDenied'],
    ['resourceNotFound', 404, 'offb.error.resourceNotFound'],
    ['notAcceptable', 406, 'offb.error.notAcceptable'],
    ['methodNotAllowed', 405, 'offb.error.unknown'],
    ['invalidState', 409, 'offb.error.invalidState'],
    ['resourceInUse', 409, 'offb.error.resourceInUse'],
    ['payloadTooLarge', 413, 'offb.error.payloadTooLarge'],
    ['unsupportedMediaType', 415, 'offb.error.unsupportedMediaType'],
    ['internalError', 500, 'offb.error.internalError'],
    ['dependencyUnavailable', 503, 'offb.error.dependencyUnavailable'],
  ]
  it.each(table)('%s (%i)', (type, status, key) => {
    expect(errorTextKey(status, URN + type)).toBe(key)
    expect(hasText(key)).toBe(true)
  })
  it('sameOperator belongs to the forced decision only', () => {
    expect(errorTextKey(409, URN + 'sameOperator', 'forcedDecide')).toBe('offb.error.sameOperator')
    expect(errorTextKey(409, URN + 'sameOperator', 'offboard')).toBe('offb.error.unknown')
  })
  it('unknown types, other statuses and missing types give the unexpected-answer text (C29)', () => {
    expect(errorTextKey(500, URN + 'somethingNew')).toBe('offb.error.unknown')
    expect(errorTextKey(400, URN + 'internalError')).toBe('offb.error.unknown')
    expect(errorTextKey(406, URN + 'invalidInput')).toBe('offb.error.unknown')
    expect(errorTextKey(404, undefined)).toBe('offb.error.unknown')
    expect(errorTextKey(418, URN + 'invalidInput')).toBe('offb.error.unknown')
  })
  it('chooses the 409 invalidState text from the participant read again (U5)', () => {
    expect(errorTextKey(409, URN + 'invalidState', 'offboard', { status: 'OFFBOARDED' })).toBe('offb.error.invalidState.offboarded')
    expect(errorTextKey(409, URN + 'invalidState', 'offboard', { status: 'ACTIVE', isAuthority: true })).toBe('offb.error.invalidState.authority')
    expect(errorTextKey(409, URN + 'invalidState', 'offboard', { status: 'ACTIVE' })).toBe('offb.error.invalidState')
    expect(errorTextKey(409, URN + 'invalidState', 'offboard', null)).toBe('offb.error.invalidState')
  })
  it('has forced-request variants', () => {
    expect(errorTextKey(409, URN + 'invalidState', 'forcedCreate')).toBe('offb.error.invalidState.notForceable')
    expect(errorTextKey(409, URN + 'invalidState', 'forcedDecide')).toBe('offb.error.invalidState.forcedNotPending')
    expect(errorTextKey(409, URN + 'resourceInUse', 'forcedCreate')).toBe('offb.error.resourceInUse.forced')
  })
})

describe('status filter in the page address (U9)', () => {
  it('keeps known values, in order, without duplicates', () => {
    expect(parseStatusesParam(['OFFBOARDING', 'OFFBOARDED', 'OFFBOARDING'])).toEqual({ valid: ['OFFBOARDING', 'OFFBOARDED'], dropped: [] })
  })
  it('accepts a single value and a comma list', () => {
    expect(parseStatusesParam('ACTIVE').valid).toEqual(['ACTIVE'])
    expect(parseStatusesParam('ACTIVE,OFFBOARDED').valid).toEqual(['ACTIVE', 'OFFBOARDED'])
  })
  it('drops unknown values and reports them', () => {
    expect(parseStatusesParam(['SUSPENDED', 'ACTIVE', 'active'])).toEqual({ valid: ['ACTIVE'], dropped: ['SUSPENDED', 'active'] })
  })
  it('handles missing and odd input', () => {
    expect(parseStatusesParam(undefined)).toEqual({ valid: [], dropped: [] })
    expect(parseStatusesParam([null, ''])).toEqual({ valid: [], dropped: [] })
  })
  it('parses the page, counted from 1', () => {
    expect(parsePage('2')).toBe(2)
    expect(parsePage(['3'])).toBe(3)
    expect(parsePage('0')).toBe(1)
    expect(parsePage('x')).toBe(1)
    expect(parsePage(undefined)).toBe(1)
    expect(pageCount(0)).toBe(1)
    expect(pageCount(21)).toBe(3)
  })
})

const base: Participant = { id: 'p1', organization: 'ACME', status: 'ACTIVE', isAuthority: false }
describe('action rules', () => {
  it('offers Off-board only to IATTR_M for an Active non-authority participant (m10, C20)', () => {
    expect(offboardAction(base, true)).toBe('offboard')
    expect(offboardAction(base, false)).toBeNull()
    expect(offboardAction({ ...base, isAuthority: true }, true)).toBeNull()
    expect(offboardAction({ ...base, isAuthority: undefined }, true)).toBeNull()
    expect(offboardAction({ ...base, status: 'OFFBOARDED' }, true)).toBeNull()
  })
  it('offers repeat off-boarding instead for Offboarding, to IATTR_M only', () => {
    expect(offboardAction({ ...base, status: 'OFFBOARDING' }, true)).toBe('repeat')
    expect(offboardAction({ ...base, status: 'OFFBOARDING' }, false)).toBeNull()
  })
  it('follows AD-06 and U8 for the credential actions', () => {
    expect(credentialReasonKey('ACTIVE', 'suspend')).toBeNull()
    expect(credentialReasonKey('OFFBOARDING', 'revoke')).toBeNull()
    for (const k of ['suspend', 'reactivate', 'renew'] as const) expect(credentialReasonKey('OFFBOARDING', k)).toBe('participants.action.disabled.offboarding')
    for (const k of ['revoke', 'suspend', 'reactivate', 'renew'] as const) expect(credentialReasonKey('OFFBOARDED', k)).toBe('participants.action.disabled.offboarded')
  })
  it('picks the credential in use', () => {
    expect(pickCredential({ ...base, agents: [{ credentialId: 'a', credentialStatus: 'REVOKED' }, { credentialId: 'b', credentialStatus: 'VALID' }] })?.credentialId).toBe('b')
    expect(pickCredential({ ...base, agents: [{ credentialId: 'a', credentialStatus: 'REVOKED' }] })?.credentialId).toBe('a')
    expect(pickCredential(base)).toBeUndefined()
  })
})

describe('texts and token claims', () => {
  it('fills placeholders and keeps unknown ones', () => {
    expect(t('offb.confirm.title', { organization: 'ACME' })).toBe('Off-board ACME?')
    expect(t('offb.confirm.title')).toBe('Off-board {organization}?')
    expect(t('no.such.key')).toBe('no.such.key')
    expect(fmtDate(undefined)).toBe('')
    expect(fmtDate('garbage')).toBe('garbage')
    expect(fmtDate('2026-12-04T10:15:34Z')).toContain('2026')
  })
  it('reads roles from realm_access and the offboarding-be client', () => {
    const claims = { sub: 'u1', preferred_username: 'operator1', realm_access: { roles: ['IATTR_M'] }, resource_access: { 'offboarding-be': { roles: ['X'] } } }
    expect(rolesOf(claims)).toEqual(['IATTR_M', 'X'])
    applyClaims(claims)
    expect(session.canOffboard).toBe(true)
    expect(session.roleLabel).toBe('IATTR_M')
    applyClaims({ sub: 'u2', realm_access: { roles: ['NOTARY'] } })
    expect(session.canOffboard).toBe(false)
    expect(session.roleLabel).toBe('NOTARY')
    expect(session.name).toBe('u2')
  })
  it('decodes a token payload and survives garbage', () => {
    const bytes = new TextEncoder().encode(JSON.stringify({ sub: 'abc', n: 'caf\u00e9' }))
    const payload = btoa(String.fromCharCode(...bytes)).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '')
    expect(decodeToken(`h.${payload}.s`).sub).toBe('abc')
    expect(decodeToken('garbage')).toEqual({})
  })
})

describe('api client', () => {
  beforeEach(() => {
    api.setTokenProvider(async () => 'TOKEN')
    api.setApiBases({ apiBase: '/v1', idpBase: '/tier1/v2' })
  })
  afterEach(() => {
    vi.useRealTimers()
    vi.unstubAllGlobals()
  })

  it('sends the bearer token, a correlation id and repeats the statuses parameter', async () => {
    const fetchMock = vi.fn().mockResolvedValue(new Response(JSON.stringify({ items: [] }), { status: 200 }))
    vi.stubGlobal('fetch', fetchMock)
    await api.listParticipants(1, 10, ['OFFBOARDING', 'OFFBOARDED'])
    const [url, init] = fetchMock.mock.calls[0]
    expect(url).toBe('/tier1/v2/participants?page=1&pageSize=10&statuses=OFFBOARDING&statuses=OFFBOARDED')
    expect(init.headers.Authorization).toBe('Bearer TOKEN')
    expect(init.headers['X-Correlation-Id']).toMatch(/[0-9a-f-]{36}/)
  })

  it('posts the reason to the off-boarding path and reads a problem answer', async () => {
    const problem = { type: URN + 'invalidState', title: 'x', status: 409, detail: 'd', instance: 'urn:uuid:1' }
    const fetchMock = vi.fn().mockResolvedValue(new Response(JSON.stringify(problem), { status: 409, headers: { 'content-type': 'application/problem+json' } }))
    vi.stubGlobal('fetch', fetchMock)
    const res = await api.offboardParticipant('p 1', 'a reason that is long enough')
    expect(fetchMock.mock.calls[0][0]).toBe('/v1/participants/p%201/offboardings')
    expect(JSON.parse(fetchMock.mock.calls[0][1].body)).toEqual({ reason: 'a reason that is long enough' })
    expect(res.status).toBe(409)
    expect(res.problem?.instance).toBe('urn:uuid:1')
  })

  it('builds the forced request calls', async () => {
    const fetchMock = vi.fn().mockImplementation(async () => new Response('', { status: 200 }))
    vi.stubGlobal('fetch', fetchMock)
    await api.listForcedOffboardingRequests('p', ['PENDING'])
    await api.confirmForcedOffboardingRequest('p', 'r')
    await api.cancelForcedOffboardingRequest('p', 'r')
    await api.createForcedOffboardingRequest('p', 'reason')
    await api.getOffboarding('p', 'o')
    await api.updateCredential('c', 'REVOKED', 'why')
    await api.createCredential('p', 'why')
    await api.getParticipant('p')
    expect(fetchMock.mock.calls.map((c) => `${c[1].method} ${c[0]}`)).toEqual([
      'GET /v1/participants/p/forcedOffboardingRequests?states=PENDING',
      'POST /v1/participants/p/forcedOffboardingRequests/r/confirmation',
      'POST /v1/participants/p/forcedOffboardingRequests/r/cancellation',
      'POST /v1/participants/p/forcedOffboardingRequests',
      'GET /v1/participants/p/offboardings/o',
      'PATCH /tier1/v2/credentials/c',
      'POST /tier1/v2/participants/p/credentials',
      'GET /tier1/v2/participants/p',
    ])
  })

  it('treats a non-JSON body as no body', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response('<html>', { status: 502 })))
    const res = await api.getParticipant('p')
    expect(res).toEqual({ status: 502, body: null, problem: null })
  })

  it('gives up after 75 seconds without an answer (U4)', async () => {
    vi.useFakeTimers()
    vi.stubGlobal(
      'fetch',
      vi.fn().mockImplementation((_u: string, init: RequestInit) => new Promise((_res, rej) => init.signal!.addEventListener('abort', () => rej(new DOMException('aborted', 'AbortError'))))),
    )
    const p = api.offboardParticipant('p', 'a reason that is long enough')
    const assertion = expect(p).rejects.toBeInstanceOf(api.NoAnswerError)
    await vi.advanceTimersByTimeAsync(74_999)
    let settled = false
    p.catch(() => (settled = true))
    await Promise.resolve()
    expect(settled).toBe(false)
    await vi.advanceTimersByTimeAsync(2)
    await assertion
    expect(api.OFFBOARD_TIMEOUT_MS).toBe(75_000)
  })

  it('reports a network error as no answer (dependency down)', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('Failed to fetch')))
    await expect(api.getParticipant('p')).rejects.toBeInstanceOf(api.NoAnswerError)
  })
})

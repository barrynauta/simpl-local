import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import PrimeVue from 'primevue/config'
import OffboardFlow from '../src/components/OffboardFlow.vue'
import { t } from '../src/texts'
import { app } from '../src/state'
import { calls, login, mockFetch, P, participant, problem, type Reply } from './helpers'

const REASON = 'Participant asked to leave the data space, case GA-2026-114.'
const OFFB = `/v1/participants/${P}/offboardings`
const PART = `/tier1/v2/participants/${P}`
const org = { id: P, organization: 'Acme', status: 'ACTIVE' }

function mountFlow(props: Record<string, unknown> = { participant: org, mode: 'confirm' }) {
  return mount(OffboardFlow, { props: props as never, attachTo: document.body, global: { plugins: [[PrimeVue, { unstyled: true }]] } })
}
const tid = (w: ReturnType<typeof mountFlow>, id: string) => w.find(`[data-testid="${id}"]`)

async function confirmWith(w: ReturnType<typeof mountFlow>) {
  await tid(w, 'reason-input').setValue(REASON)
  await tid(w, 'submit').trigger('submit')
  await flushPromises()
}

function offboarding(result: string, over: Record<string, unknown> = {}) {
  return {
    id: 'aaaaaaaa-0000-0000-0000-000000000001',
    participant: { id: P, status: result === 'COMPLETED' || result === 'FORCED' ? 'OFFBOARDED' : result === 'INTERRUPTED' ? 'OFFBOARDING' : 'ACTIVE' },
    result,
    checks: [
      { check: 'ACTIVE_CONTRACTS', outcome: 'PASSED' },
      { check: 'ACTIVE_RESOURCE_DESCRIPTIONS', outcome: 'NOT_APPLICABLE' },
    ],
    revokedCredentials: 3,
    failedRevocations: 0,
    disabledAccounts: 2,
    failedAccounts: 0,
    notification: 'QUEUED',
    ...over,
  }
}

function serve(offb: Reply, reread: Reply = { status: 200, body: participant }) {
  return mockFetch((m, path) => {
    if (m === 'POST' && path === OFFB) return offb
    if (m === 'GET' && path === PART) return reread
    return undefined
  })
}

beforeEach(() => {
  login()
  app.running = false
  document.body.innerHTML = ''
})
afterEach(() => {
  vi.useRealTimers()
  vi.unstubAllGlobals()
})

describe('confirmation (OFFB-18)', () => {
  it('shows the confirmation, makes no call, keeps submit disabled until the reason is valid, focus on Cancel', async () => {
    serve({ status: 201, body: offboarding('COMPLETED') })
    const w = mountFlow()
    await flushPromises()
    expect(calls.length).toBe(0)
    expect(w.text()).toContain(t('offb.confirm.title', { organization: 'Acme' }))
    expect(w.text()).toContain(t('offb.confirm.participantId', { participantId: P }))
    expect(document.activeElement).toBe(tid(w, 'cancel').element)
    const submit = tid(w, 'submit')
    expect(submit.attributes('disabled')).toBeDefined()
    await tid(w, 'reason-input').setValue('too short')
    await tid(w, 'reason-input').trigger('blur')
    expect(tid(w, 'reason-error').text()).toBe(t('offb.confirm.reason.error'))
    expect(tid(w, 'reason-input').attributes('aria-describedby')).toContain('reason-error')
    await tid(w, 'reason-input').setValue(' '.repeat(30))
    expect(tid(w, 'submit').attributes('disabled')).toBeDefined()
    await tid(w, 'reason-input').setValue(REASON)
    expect(tid(w, 'submit').attributes('disabled')).toBeUndefined()
    expect(calls.length).toBe(0)
    w.unmount()
  })

  it('Cancel and Escape close without a call', async () => {
    serve({ status: 201, body: offboarding('COMPLETED') })
    const w = mountFlow()
    await tid(w, 'cancel').trigger('click')
    await tid(w, 'dialog-offboard').trigger('keydown', { key: 'Escape' })
    expect(w.emitted('close')).toEqual([[{ reload: false }], [{ reload: false }]])
    expect(calls.length).toBe(0)
    w.unmount()
  })

  it('sends exactly one POST with the reason and the headers', async () => {
    serve({ status: 201, body: offboarding('COMPLETED') })
    const w = mountFlow()
    await tid(w, 'reason-input').setValue(REASON)
    const form = tid(w, 'submit')
    await form.trigger('submit')
    await form.trigger('submit')
    await flushPromises()
    const posts = calls.filter((c) => c.method === 'POST')
    expect(posts.length).toBe(1)
    expect(JSON.parse(posts[0].body!)).toEqual({ reason: REASON })
    expect(posts[0].headers.Authorization).toBe('Bearer tok')
    expect(posts[0].headers['X-Correlation-Id']).toBeTruthy()
    w.unmount()
  })

  it('shows the running state and cannot be closed while it runs', async () => {
    let release: (r: Reply) => void = () => undefined
    mockFetch((m) => (m === 'POST' ? new Promise<Reply>((r) => (release = r)) : undefined))
    const w = mountFlow()
    await tid(w, 'reason-input').setValue(REASON)
    await tid(w, 'submit').trigger('submit')
    await flushPromises()
    expect(tid(w, 'running').exists()).toBe(true)
    expect(w.text()).toContain(t('offb.running.body'))
    expect(w.text()).toContain(t('offb.running.keepOpen'))
    expect(app.running).toBe(true)
    expect(document.activeElement).toBe(tid(w, 'dialog-offboard').element)
    await tid(w, 'dialog-offboard').trigger('keydown', { key: 'Escape' })
    expect(w.emitted('close')).toBeUndefined()
    release({ status: 201, body: offboarding('COMPLETED') })
    await flushPromises()
    expect(app.running).toBe(false)
    expect(document.activeElement).toBe(tid(w, 'result-heading').element)
    w.unmount()
  })

  it('uses the repeat texts and an empty reason for a repeat', async () => {
    serve({ status: 201, body: offboarding('COMPLETED', { checks: [] }) })
    const w = mountFlow({ participant: { ...org, status: 'OFFBOARDING' }, mode: 'repeat' })
    expect(w.text()).toContain(t('offb.confirmRepeat.title', { organization: 'Acme' }))
    expect((tid(w, 'reason-input').element as HTMLTextAreaElement).value).toBe('')
    await confirmWith(w)
    expect(w.text()).toContain(t('offb.result.checks.notRun'))
    w.unmount()
  })
})

describe('result screens (OFFB-19)', () => {
  it('COMPLETED shows heading, status, counts, e-mail and reference', async () => {
    serve({ status: 201, body: offboarding('COMPLETED') })
    const w = mountFlow()
    await confirmWith(w)
    expect(tid(w, 'result-heading').text()).toBe(t('offb.result.completed.heading', { organization: 'Acme' }))
    expect(tid(w, 'status-now').text()).toBe(t('offb.result.statusNow', { status: 'Offboarded' }))
    expect(tid(w, 'revoked-count').text()).toBe(t('offb.result.revokedCredentials', { revokedCredentials: 3 }))
    expect(tid(w, 'disabled-count').text()).toBe(t('offb.result.disabledAccounts', { disabledAccounts: 2 }))
    expect(tid(w, 'notification').text()).toContain(t('offb.result.notification.QUEUED'))
    expect(tid(w, 'reference').text()).toContain('aaaaaaaa-0000-0000-0000-000000000001')
    expect(w.text()).toContain(t('offb.result.outcome.PASSED'))
    expect(tid(w, 'check-ACTIVE_RESOURCE_DESCRIPTIONS').text()).toContain(t('offb.result.outcome.NOT_APPLICABLE'))
    expect(tid(w, 'check-ACTIVE_RESOURCE_DESCRIPTIONS').text()).not.toContain(t('offb.result.outcome.FAILED', { activeCount: 1 }).split(':')[0] + ':')
    await tid(w, 'close').trigger('click')
    expect(w.emitted('close')![0]).toEqual([{ reload: true }])
    w.unmount()
  })

  it('NO_ADDRESS tells the operator to inform the participant another way', async () => {
    serve({ status: 201, body: offboarding('COMPLETED', { notification: 'NO_ADDRESS' }) })
    const w = mountFlow()
    await confirmWith(w)
    expect(tid(w, 'notification').text()).toContain(t('offb.result.notification.NO_ADDRESS'))
    w.unmount()
  })

  it('STOPPED with a failed check shows the count, no forced hint and no request button', async () => {
    serve({
      status: 201,
      body: offboarding('STOPPED', {
        checks: [
          { check: 'ACTIVE_CONTRACTS', outcome: 'FAILED', activeCount: 2 },
          { check: 'ACTIVE_RESOURCE_DESCRIPTIONS', outcome: 'FAILED', activeCount: 5 },
        ],
      }),
    })
    const w = mountFlow()
    await confirmWith(w)
    expect(tid(w, 'result-heading').text()).toBe(t('offb.result.stopped.heading'))
    expect(tid(w, 'check-ACTIVE_CONTRACTS').text()).toContain(t('offb.result.outcome.FAILED', { activeCount: 2 }))
    expect(tid(w, 'check-ACTIVE_RESOURCE_DESCRIPTIONS').text()).toContain(t('offb.result.outcome.FAILED', { activeCount: 5 }))
    expect(tid(w, 'next-failed').exists()).toBe(true)
    expect(tid(w, 'next-not-possible').exists()).toBe(false)
    expect(tid(w, 'forced-hint').exists()).toBe(false)
    expect(tid(w, 'request-forced').exists()).toBe(false)
    expect(tid(w, 'status-now').text()).toContain('Active')
    w.unmount()
  })

  it('STOPPED with only NOT_POSSIBLE shows help, the forced hint and the request button', async () => {
    serve({
      status: 201,
      body: offboarding('STOPPED', {
        checks: [
          { check: 'ACTIVE_CONTRACTS', outcome: 'NOT_POSSIBLE' },
          { check: 'ACTIVE_RESOURCE_DESCRIPTIONS', outcome: 'NOT_APPLICABLE' },
        ],
      }),
    })
    const w = mountFlow()
    await confirmWith(w)
    expect(tid(w, 'check-ACTIVE_CONTRACTS').text()).toContain(t('offb.result.outcome.NOT_POSSIBLE'))
    expect(tid(w, 'check-help-ACTIVE_CONTRACTS').text()).toBe(t('offb.result.outcome.NOT_POSSIBLE.help.ACTIVE_CONTRACTS'))
    expect(tid(w, 'check-help-ACTIVE_RESOURCE_DESCRIPTIONS').text()).toBe(t('offb.result.outcome.NOT_APPLICABLE.help.ACTIVE_RESOURCE_DESCRIPTIONS'))
    expect(tid(w, 'next-not-possible').exists()).toBe(true)
    expect(tid(w, 'next-failed').exists()).toBe(false)
    expect(tid(w, 'forced-hint').text()).toBe(t('offb.result.stopped.forcedHint'))
    expect(tid(w, 'request-forced').exists()).toBe(true)
    w.unmount()
  })

  it('STOPPED with one FAILED and one NOT_POSSIBLE shows both next texts and no forced offer', async () => {
    serve({
      status: 201,
      body: offboarding('STOPPED', {
        checks: [
          { check: 'ACTIVE_CONTRACTS', outcome: 'FAILED', activeCount: 1 },
          { check: 'ACTIVE_RESOURCE_DESCRIPTIONS', outcome: 'NOT_POSSIBLE' },
        ],
      }),
    })
    const w = mountFlow()
    await confirmWith(w)
    expect(tid(w, 'next-failed').exists()).toBe(true)
    expect(tid(w, 'next-not-possible').exists()).toBe(true)
    expect(tid(w, 'forced-hint').exists()).toBe(false)
    expect(tid(w, 'request-forced').exists()).toBe(false)
    w.unmount()
  })

  it('INTERRUPTED shows Offboarding, failed counts and a repeat that asks again', async () => {
    serve({ status: 201, body: offboarding('INTERRUPTED', { failedRevocations: 2, failedAccounts: 1, notification: 'NOT_APPLICABLE' }) })
    const w = mountFlow()
    await confirmWith(w)
    expect(tid(w, 'result-heading').text()).toBe(t('offb.result.interrupted.heading'))
    expect(tid(w, 'status-now').text()).toContain('Offboarding')
    expect(tid(w, 'failed-revocations').text()).toBe(t('offb.result.failedRevocations', { failedRevocations: 2 }))
    expect(tid(w, 'failed-accounts').text()).toBe(t('offb.result.failedAccounts', { failedAccounts: 1 }))
    expect(tid(w, 'notification').exists()).toBe(false)
    const before = calls.filter((c) => c.method === 'POST').length
    await tid(w, 'repeat').trigger('click')
    expect(w.text()).toContain(t('offb.confirmRepeat.title', { organization: 'Acme' }))
    expect((tid(w, 'reason-input').element as HTMLTextAreaElement).value).toBe('')
    expect(calls.filter((c) => c.method === 'POST').length).toBe(before)
    w.unmount()
  })

  it('FORCED shows who asked, who confirmed and the reason', async () => {
    serve({
      status: 201,
      body: offboarding('FORCED', {
        checks: [{ check: 'ACTIVE_CONTRACTS', outcome: 'NOT_POSSIBLE' }],
        forcedRequest: { id: 'r1', requestedBy: 'anna', confirmedBy: 'bob', reason: 'Agent is gone for good, see case 7.' },
      }),
    })
    const w = mountFlow()
    await confirmWith(w)
    expect(tid(w, 'result-heading').text()).toBe(t('offb.result.forced.heading', { organization: 'Acme' }))
    expect(tid(w, 'forced-who').text()).toContain(t('offb.forced.requestedBy', { requestedBy: 'anna' }))
    expect(tid(w, 'forced-who').text()).toContain(t('offb.forced.confirmedBy', { confirmedBy: 'bob' }))
    expect(tid(w, 'forced-who').text()).toContain(t('offb.forced.reason', { reason: 'Agent is gone for good, see case 7.' }))
    expect(tid(w, 'check-ACTIVE_CONTRACTS').text()).toContain(t('offb.result.outcome.NOT_POSSIBLE'))
    w.unmount()
  })
})

describe('error screens (OFFB-19 AC8 to AC17)', () => {
  const table: [string, number, string][] = [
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
    ['sameOperator', 409, 'offb.error.sameOperator'],
    ['brandNewType', 500, 'offb.error.unknown'],
  ]
  for (const [type, status, key] of table) {
    it(`${status} ${type} shows the text of ${key}`, async () => {
      serve(problem(type, status))
      const w = mountFlow()
      await confirmWith(w)
      expect(tid(w, 'error-text').text()).toBe(t(key, { organization: 'Acme' }))
      expect(tid(w, 'error-reference').text()).toBe(t('offb.error.reference', { instance: 'urn:uuid:11111111-1111-1111-1111-111111111111' }))
      expect(calls.filter((c) => c.method === 'POST').length).toBe(1)
      if (status === 401 || status === 404) expect(calls.some((c) => c.method === 'GET')).toBe(false)
      else expect(tid(w, 'status-now').text()).toBe(t('offb.result.statusNow', { status: 'Active' }))
      expect(document.activeElement).toBe(tid(w, 'result-heading').element)
      w.unmount()
    })
  }

  it('409 invalidState picks its text from the participant read again', async () => {
    serve(problem('invalidState', 409), { status: 200, body: { ...participant, status: 'OFFBOARDED' } })
    let w = mountFlow()
    await confirmWith(w)
    expect(tid(w, 'error-text').text()).toBe(t('offb.error.invalidState.offboarded', { organization: 'Acme' }))
    w.unmount()
    serve(problem('invalidState', 409), { status: 200, body: { ...participant, isAuthority: true } })
    w = mountFlow()
    await confirmWith(w)
    expect(tid(w, 'error-text').text()).toBe(t('offb.error.invalidState.authority', { organization: 'Acme' }))
    w.unmount()
  })

  it('a 400 with another problem type and an answer without a problem body show the unexpected-answer text', async () => {
    serve(problem('internalError', 400))
    let w = mountFlow()
    await confirmWith(w)
    expect(tid(w, 'error-text').text()).toBe(t('offb.error.unknown'))
    w.unmount()
    serve({ status: 502, body: 'Bad gateway' })
    w = mountFlow()
    await confirmWith(w)
    expect(tid(w, 'error-text').text()).toBe(t('offb.error.unknown'))
    w.unmount()
  })

  it('503 reading Offboarding offers repeat; the status that cannot be read says so', async () => {
    serve(problem('dependencyUnavailable', 503), { status: 200, body: { ...participant, status: 'OFFBOARDING' } })
    let w = mountFlow()
    await confirmWith(w)
    expect(tid(w, 'error-text').text()).toBe(t('offb.error.dependencyUnavailable'))
    expect(tid(w, 'status-now').text()).toContain('Offboarding')
    await tid(w, 'repeat').trigger('click')
    expect(w.text()).toContain(t('offb.confirmRepeat.title', { organization: 'Acme' }))
    expect(calls.filter((c) => c.method === 'POST').length).toBe(1)
    w.unmount()
    serve(problem('dependencyUnavailable', 503), { status: 503, body: '' })
    w = mountFlow()
    await confirmWith(w)
    expect(tid(w, 'status-unreadable').text()).toBe(t('participants.status.unreadable', { organization: 'Acme' }))
    w.unmount()
  })

  it('401 leads Close to the Keycloak login, 404 closes as gone', async () => {
    serve(problem('authenticationRequired', 401))
    let w = mountFlow()
    await confirmWith(w)
    expect(tid(w, 'status-now').exists()).toBe(false)
    await tid(w, 'close').trigger('click')
    expect(w.emitted('close')![0]).toEqual([{ reload: true, gone: false, login: true }])
    w.unmount()
    serve(problem('resourceNotFound', 404))
    w = mountFlow()
    await confirmWith(w)
    await tid(w, 'close').trigger('click')
    expect(w.emitted('close')![0]).toEqual([{ reload: true, gone: true, login: false }])
    w.unmount()
  })

  it('shows the no-answer text after 75 seconds, reads the status again and never retries', async () => {
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
    mockFetch((m, path, init) => {
      if (m === 'POST')
        return new Promise<Reply>((_r, reject) => init.signal?.addEventListener('abort', () => reject(new DOMException('aborted', 'AbortError'))))
      if (path === PART) return { status: 200, body: participant }
      return undefined
    })
    const w = mountFlow()
    await tid(w, 'reason-input').setValue(REASON)
    await tid(w, 'submit').trigger('submit')
    await vi.advanceTimersByTimeAsync(74_000)
    expect(tid(w, 'running').exists()).toBe(true)
    await vi.advanceTimersByTimeAsync(1_500)
    await flushPromises()
    expect(tid(w, 'error-text').text()).toBe(t('offb.error.noAnswer'))
    expect(tid(w, 'status-now').exists()).toBe(true)
    await vi.advanceTimersByTimeAsync(120_000)
    expect(calls.filter((c) => c.method === 'POST').length).toBe(1)
    w.unmount()
  })

  it('a connection failure also gives the no-answer text', async () => {
    mockFetch(() => {
      throw new TypeError('network')
    })
    const w = mountFlow()
    await confirmWith(w)
    expect(tid(w, 'error-text').text()).toBe(t('offb.error.noAnswer'))
    expect(tid(w, 'status-unreadable').exists()).toBe(true)
    w.unmount()
  })
})

describe('forced off-boarding (OFFB-27)', () => {
  const stopped = offboarding('STOPPED', { checks: [{ check: 'ACTIVE_CONTRACTS', outcome: 'NOT_POSSIBLE' }] })
  const pending = {
    id: 'bbbbbbbb-0000-0000-0000-000000000002',
    participantId: P,
    state: 'PENDING',
    reason: 'Their agent was shut down for good, ticket 55.',
    basedOnOffboardingId: 'aaaaaaaa-0000-0000-0000-000000000009',
    requestedBy: 'anna',
    requestedAt: '2026-12-01T10:00:00Z',
    expiresAt: '2026-12-04T10:00:00Z',
  }

  it('requests a forced off-boarding from a stopped result and shows when it expires', async () => {
    mockFetch((m, path) => {
      if (path === OFFB) return { status: 201, body: stopped }
      if (m === 'POST' && path === `/v1/participants/${P}/forcedOffboardingRequests`) return { status: 201, body: pending }
      return undefined
    })
    const w = mountFlow()
    await confirmWith(w)
    await tid(w, 'request-forced').trigger('click')
    expect(tid(w, 'dialog-forced').exists()).toBe(true)
    expect(w.text()).toContain(t('offb.forced.request.fourEyes'))
    expect(tid(w, 'check-ACTIVE_CONTRACTS').text()).toContain(t('offb.result.outcome.NOT_POSSIBLE'))
    expect(tid(w, 'submit').attributes('disabled')).toBeDefined()
    await tid(w, 'reason-input').setValue('short')
    expect(tid(w, 'submit').attributes('disabled')).toBeDefined()
    await tid(w, 'reason-input').setValue(pending.reason)
    await tid(w, 'submit').trigger('submit')
    await flushPromises()
    expect(w.text()).toContain(t('offb.forced.pending.heading'))
    expect(tid(w, 'reference').text()).toContain(pending.id)
    expect(JSON.parse(calls.find((c) => c.path.endsWith('forcedOffboardingRequests'))!.body!)).toEqual({ reason: pending.reason })
    w.unmount()
  })

  it('Cancel in the request dialog goes back to the stopped result without a call', async () => {
    mockFetch((_m, path) => (path === OFFB ? { status: 201, body: stopped } : undefined))
    const w = mountFlow()
    await confirmWith(w)
    await tid(w, 'request-forced').trigger('click')
    const n = calls.length
    await tid(w, 'cancel').trigger('click')
    expect(tid(w, 'result-heading').text()).toBe(t('offb.result.stopped.heading'))
    expect(calls.length).toBe(n)
    w.unmount()
  })

  it('another operator sees the request, the checks that could not be performed, and can confirm: FORCED result', async () => {
    mockFetch((m, path) => {
      if (m === 'GET' && path === `/v1/participants/${P}/offboardings/${pending.basedOnOffboardingId}`) return { status: 200, body: stopped }
      if (m === 'POST' && path.endsWith('/confirmation'))
        return { status: 201, body: offboarding('FORCED', { forcedRequest: { id: pending.id, requestedBy: 'anna', confirmedBy: 'operator1', reason: pending.reason } }) }
      return undefined
    })
    const w = mountFlow({ participant: org, mode: 'review', request: pending })
    await flushPromises()
    expect(document.activeElement).toBe(tid(w, 'close').element)
    expect(w.text()).toContain(pending.reason)
    expect(w.text()).toContain('anna')
    expect(tid(w, 'forced-expires').exists()).toBe(true)
    expect(tid(w, 'check-ACTIVE_CONTRACTS').text()).toContain(t('offb.result.outcome.NOT_POSSIBLE'))
    expect(tid(w, 'confirm-forced').exists()).toBe(true)
    await tid(w, 'confirm-forced').trigger('click')
    await flushPromises()
    expect(tid(w, 'result-heading').text()).toBe(t('offb.result.forced.heading', { organization: 'Acme' }))
    expect(calls.filter((c) => c.path.endsWith('/confirmation')).length).toBe(1)
    w.unmount()
  })

  it('the requester gets no confirm button and the own-request text', async () => {
    mockFetch(() => undefined)
    const w = mountFlow({ participant: org, mode: 'review', request: { ...pending, requestedBy: 'op-1' } })
    await flushPromises()
    expect(tid(w, 'own-request').text()).toBe(t('offb.forced.review.ownRequest'))
    expect(tid(w, 'confirm-forced').exists()).toBe(false)
    expect(tid(w, 'cancel-request').exists()).toBe(true)
    w.unmount()
  })

  it('cancelling a request shows the cancelled text', async () => {
    mockFetch((m, path) => (m === 'POST' && path.endsWith('/cancellation') ? { status: 200, body: { ...pending, state: 'CANCELLED' } } : undefined))
    const w = mountFlow({ participant: org, mode: 'review', request: pending })
    await tid(w, 'cancel-request').trigger('click')
    await flushPromises()
    expect(tid(w, 'result-heading').text()).toBe(t('offb.forced.cancelled'))
    w.unmount()
  })

  const forcedErrors: [string, string, 'confirm' | 'cancel' | 'create', string][] = [
    ['sameOperator', 'confirm', 'confirm', 'offb.error.sameOperator'],
    ['invalidState', 'confirm', 'confirm', 'offb.error.invalidState.forcedNotPending'],
    ['invalidState', 'cancel', 'cancel', 'offb.error.invalidState.forcedNotPending'],
    ['resourceInUse', 'confirm', 'confirm', 'offb.error.resourceInUse.forced'],
  ]
  for (const [type, , op, key] of forcedErrors) {
    it(`${op} answering 409 ${type} shows ${key} and reads the status again`, async () => {
      mockFetch((m, path) => {
        if (m === 'POST' && (path.endsWith('/confirmation') || path.endsWith('/cancellation'))) return problem(type, 409)
        if (path === PART) return { status: 200, body: participant }
        return undefined
      })
      const w = mountFlow({ participant: org, mode: 'review', request: pending })
      await tid(w, op === 'confirm' ? 'confirm-forced' : 'cancel-request').trigger('click')
      await flushPromises()
      expect(tid(w, 'error-text').text()).toBe(t(key, { organization: 'Acme' }))
      expect(tid(w, 'status-now').exists()).toBe(true)
      w.unmount()
    })
  }

  it('creating a request that is not forceable shows its text', async () => {
    mockFetch((m, path) => {
      if (path === OFFB) return { status: 201, body: stopped }
      if (m === 'POST') return problem('invalidState', 409)
      if (path === PART) return { status: 200, body: participant }
      return undefined
    })
    const w = mountFlow()
    await confirmWith(w)
    await tid(w, 'request-forced').trigger('click')
    await tid(w, 'reason-input').setValue(pending.reason)
    await tid(w, 'submit').trigger('submit')
    await flushPromises()
    expect(tid(w, 'error-text').text()).toBe(t('offb.error.invalidState.notForceable'))
    w.unmount()
  })
})

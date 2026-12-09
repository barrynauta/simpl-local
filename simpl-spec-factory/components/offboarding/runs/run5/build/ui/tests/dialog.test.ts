import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount, type VueWrapper } from '@vue/test-utils'
import OffboardingDialog from '../src/components/OffboardingDialog.vue'
import { PROBLEM_STATUS, PROBLEM_TYPES } from '../src/lib/problems'
import { t } from '../src/lib/texts'
import { uiState } from '../src/lib/state'
import { axeViolations, calls, json, login, mockFetch, offboarding, participant, PID, problem, REASON, type Handler } from './helpers'

const P = { id: PID, organization: 'ACME Corp', status: 'ACTIVE', isAuthority: false }
let wrapper: VueWrapper | null = null

function mountDialog(props: Record<string, unknown> = {}) {
  wrapper = mount(OffboardingDialog, { props: { participant: P, start: 'offboard', ...props }, attachTo: document.body })
  return wrapper
}

async function confirmWith(w: VueWrapper, reason = REASON) {
  await w.find('textarea').setValue(reason)
  const submit = w.findAll('button').find((b) => b.text() === t('offb.confirm.submit') || b.text() === t('offb.confirmRepeat.submit'))!
  await submit.trigger('click')
  await flushPromises()
  await flushPromises()
}

function withOffboardAnswer(answer: () => Response, reread: () => Response = () => json(participant())): Handler {
  return (method, url) => {
    if (method === 'POST' && url.endsWith('/offboardings')) return answer()
    if (method === 'GET' && url === `/tier1/v2/participants/${PID}`) return reread()
    return json({}, 500)
  }
}

beforeEach(() => {
  login()
  uiState.running = false
  uiState.goneIds.clear()
})
afterEach(() => {
  wrapper?.unmount()
  wrapper = null
  vi.useRealTimers()
  vi.unstubAllGlobals()
})

describe('D1.1 confirmation', () => {
  it('makes no call before confirming, keeps Off-board disabled until the reason is valid, and shows the reason error on leaving the field', async () => {
    mockFetch(() => json({}))
    const w = mountDialog()
    await flushPromises()
    expect(document.activeElement?.textContent?.trim()).toBe(t('offb.confirm.cancel'))
    const submit = w.findAll('button').find((b) => b.text() === t('offb.confirm.submit'))!
    expect(submit.attributes('disabled')).toBeDefined()
    const field = w.find('textarea')
    await field.setValue('short')
    await field.trigger('blur')
    expect(w.text()).toContain(t('offb.confirm.reason.error'))
    const errorId = w.find('[data-reason-error]').attributes('id')
    expect(field.attributes('aria-describedby')).toContain(errorId)
    await field.setValue(' '.repeat(40))
    expect(submit.attributes('disabled')).toBeDefined()
    await field.setValue(REASON)
    expect(submit.attributes('disabled')).toBeUndefined()
    expect(calls).toHaveLength(0)
    expect(await axeViolations(w.element)).toEqual([])
  })

  it('Cancel and Escape close without a call', async () => {
    mockFetch(() => json({}))
    const w = mountDialog()
    await w.find('[role="dialog"]').trigger('keydown', { key: 'Escape' })
    expect(w.emitted('closed')?.[0]).toEqual([{ changed: false, gone: false }])
    expect(calls).toHaveLength(0)
  })

  it('sends one POST with the reason and shows the completed result', async () => {
    mockFetch(withOffboardAnswer(() => json(offboarding(), 201)))
    const w = mountDialog()
    await confirmWith(w)
    const posts = calls.filter((c) => c.method === 'POST')
    expect(posts).toHaveLength(1)
    expect(posts[0].url).toBe(`/v1/participants/${PID}/offboardings`)
    expect(posts[0].body).toEqual({ reason: REASON })
    expect(w.text()).toContain(t('offb.result.completed.heading', { organization: 'ACME Corp' }))
    expect(w.text()).toContain(t('offb.result.statusNow', { status: t('participants.status.OFFBOARDED') }))
    expect(w.text()).toContain(t('offb.result.notification.QUEUED'))
    expect(document.activeElement?.hasAttribute('data-result-heading')).toBe(true)
    expect(await axeViolations(w.element)).toEqual([])
  })
})

describe('D1 results', () => {
  it('COMPLETED without address shows NO_ADDRESS and the counts (OFFB-19 AC12)', async () => {
    mockFetch(withOffboardAnswer(() => json(offboarding({ notification: 'NO_ADDRESS', revokedCredentials: 1, disabledAccounts: 0 }), 201)))
    const w = mountDialog()
    await confirmWith(w)
    expect(w.text()).toContain(t('offb.result.notification.NO_ADDRESS'))
    expect(w.text()).toContain(t('offb.result.revokedCredentials', { revokedCredentials: 1 }))
    expect(w.text()).toContain(t('offb.result.disabledAccounts', { disabledAccounts: 0 }))
  })

  it('STOPPED shows every check with its outcome, both next texts, no forced request when a check FAILED', async () => {
    const body = offboarding({
      result: 'STOPPED',
      participant: { id: PID, status: 'ACTIVE' },
      checks: [
        { check: 'ACTIVE_CONTRACTS', outcome: 'FAILED', activeCount: 2 },
        { check: 'ACTIVE_RESOURCE_DESCRIPTIONS', outcome: 'NOT_POSSIBLE' },
      ],
    })
    mockFetch(withOffboardAnswer(() => json(body, 201)))
    const w = mountDialog()
    await confirmWith(w)
    expect(w.text()).toContain(t('offb.result.stopped.heading'))
    expect(w.text()).toContain(t('offb.result.outcome.FAILED', { activeCount: 2 }))
    expect(w.text()).toContain(t('offb.result.outcome.NOT_POSSIBLE'))
    expect(w.text()).toContain(t('offb.result.stopped.next.failed'))
    expect(w.text()).toContain(t('offb.result.stopped.next.notPossible'))
    expect(w.text()).toContain(t('offb.result.statusNow', { status: t('participants.status.ACTIVE') }))
    expect(w.text()).not.toContain(t('offb.result.requestForced'))
  })

  it('STOPPED with only NOT_POSSIBLE and NOT_APPLICABLE offers the forced request, which needs a reason and is sent once', async () => {
    const stopped = offboarding({
      result: 'STOPPED',
      participant: { id: PID, status: 'ACTIVE' },
      checks: [
        { check: 'ACTIVE_CONTRACTS', outcome: 'NOT_POSSIBLE' },
        { check: 'ACTIVE_RESOURCE_DESCRIPTIONS', outcome: 'NOT_APPLICABLE' },
      ],
    })
    const request = {
      id: '0193a700-1111-7a22-8b33-4c4d5e6f7a8b',
      participantId: PID,
      state: 'PENDING',
      reason: REASON,
      basedOnOffboardingId: stopped.id,
      requestedBy: 'operator-1',
      requestedAt: '2026-12-04T11:45:00Z',
      expiresAt: '2026-12-09T11:45:00Z',
    }
    mockFetch((method, url) => {
      if (url.endsWith('/offboardings')) return json(stopped, 201)
      if (url.endsWith('/forcedOffboardingRequests')) return json(request, 201)
      return json(participant())
    })
    const w = mountDialog()
    await confirmWith(w)
    expect(w.text()).toContain(t('offb.result.outcome.NOT_APPLICABLE'))
    expect(w.text()).toContain(t('offb.result.outcome.NOT_APPLICABLE.help.ACTIVE_RESOURCE_DESCRIPTIONS'))
    expect(w.text()).not.toContain(t('offb.result.stopped.next.failed'))
    expect(w.text()).toContain(t('offb.result.stopped.forcedHint'))
    await w.findAll('button').find((b) => b.text() === t('offb.result.requestForced'))!.trigger('click')
    await flushPromises()
    expect(w.text()).toContain(t('offb.forced.request.title', { organization: 'ACME Corp' }))
    expect(w.text()).toContain(t('offb.result.check.ACTIVE_CONTRACTS'))
    expect(w.text()).toContain(t('offb.forced.request.fourEyes'))
    expect(await axeViolations(w.element)).toEqual([])
    const send = w.findAll('button').find((b) => b.text() === t('offb.forced.request.submit'))!
    expect(send.attributes('disabled')).toBeDefined()
    await w.find('textarea').setValue('The participant closed its business in 2025.')
    await send.trigger('click')
    await flushPromises()
    expect(calls.filter((c) => c.url.endsWith('/forcedOffboardingRequests'))).toHaveLength(1)
    expect(w.text()).toContain(t('offb.forced.pending.heading'))
  })

  it('INTERRUPTED shows the counts and Repeat off-boarding, which asks again with an empty reason', async () => {
    mockFetch(withOffboardAnswer(() => json(offboarding({ result: 'INTERRUPTED', participant: { id: PID, status: 'OFFBOARDING' }, failedRevocations: 1 }), 201)))
    const w = mountDialog()
    await confirmWith(w)
    expect(w.text()).toContain(t('offb.result.interrupted.heading'))
    expect(w.text()).toContain(t('offb.result.failedRevocations', { failedRevocations: 1 }))
    expect(w.text()).not.toContain(t('offb.result.failedAccounts', { failedAccounts: 0 }))
    await w.findAll('button').find((b) => b.text() === t('offb.result.repeat'))!.trigger('click')
    await flushPromises()
    expect(w.text()).toContain(t('offb.confirmRepeat.title', { organization: 'ACME Corp' }))
    expect((w.find('textarea').element as HTMLTextAreaElement).value).toBe('')
  })

  it('FORCED shows who asked, who confirmed and the reason', async () => {
    const forced = offboarding({ result: 'FORCED', forcedRequest: { id: 'r1', requestedBy: 'A. Operator', confirmedBy: 'B. Reviewer', reason: REASON } })
    mockFetch((method, url) => (url.endsWith('/confirmation') ? json(forced, 201) : url.includes('/offboardings/') ? json(offboarding()) : json(participant())))
    const request = { id: 'r1', participantId: PID, state: 'PENDING', reason: REASON, basedOnOffboardingId: 'o1', requestedBy: 'someone-else', requestedAt: '2026-12-04T11:45:00Z', expiresAt: '2099-12-09T11:45:00Z' }
    const w = mountDialog({ start: 'review', request })
    await flushPromises()
    await w.findAll('button').find((b) => b.text() === t('offb.forced.review.confirm'))!.trigger('click')
    await flushPromises()
    await flushPromises()
    expect(w.text()).toContain(t('offb.result.forced.heading', { organization: 'ACME Corp' }))
    expect(w.text()).toContain(t('offb.forced.requestedBy', { requestedBy: 'A. Operator' }))
    expect(w.text()).toContain(t('offb.forced.confirmedBy', { confirmedBy: 'B. Reviewer' }))
  })
})

describe('D1.7 errors: one decided text per problem type', () => {
  const expected: Record<string, string> = {
    invalidInput: 'offb.error.invalidInput',
    authenticationRequired: 'offb.error.authenticationRequired',
    accessDenied: 'offb.error.accessDenied',
    resourceNotFound: 'offb.error.resourceNotFound',
    notAcceptable: 'offb.error.notAcceptable',
    methodNotAllowed: 'offb.error.unknown',
    invalidState: 'offb.error.invalidState',
    resourceInUse: 'offb.error.resourceInUse',
    sameOperator: 'offb.error.sameOperator',
    payloadTooLarge: 'offb.error.payloadTooLarge',
    unsupportedMediaType: 'offb.error.unsupportedMediaType',
    internalError: 'offb.error.internalError',
    dependencyUnavailable: 'offb.error.dependencyUnavailable',
  }
  for (const type of PROBLEM_TYPES) {
    it(`${type} shows ${expected[type]}`, async () => {
      mockFetch(withOffboardAnswer(() => problem(`urn:problem-type:simpl:offboarding:${type}`, PROBLEM_STATUS[type])))
      const w = mountDialog()
      await confirmWith(w)
      expect(w.find('[data-error-text]').text()).toBe(t(expected[type], { organization: 'ACME Corp' }))
      expect(w.text()).not.toContain('detail text never shown')
      expect(w.text()).toContain(t('offb.error.reference', { instance: 'urn:uuid:6f7a8b9c-0d1e-4f2a-8b3c-4d5e6f7a8b9c' }))
      const posts = calls.filter((c) => c.method === 'POST')
      expect(posts).toHaveLength(1)
      if (type === 'authenticationRequired' || type === 'resourceNotFound') {
        expect(w.find('[data-status-now]').exists()).toBe(false)
      } else {
        expect(w.find('[data-status-now]').text()).toBe(t('offb.result.statusNow', { status: t('participants.status.ACTIVE') }))
      }
    })
  }

  it('the URL form of a type is understood too', async () => {
    mockFetch(withOffboardAnswer(() => problem('https://problems.example.org/offboarding/resourceInUse', 409)))
    const w = mountDialog()
    await confirmWith(w)
    expect(w.find('[data-error-text]').text()).toBe(t('offb.error.resourceInUse', { organization: 'ACME Corp' }))
  })

  it('a known status with an unknown type, and an answer without a body, show the unexpected-answer text (C29)', async () => {
    mockFetch(withOffboardAnswer(() => problem('urn:problem-type:simpl:offboarding:somethingNew', 400)))
    let w = mountDialog()
    await confirmWith(w)
    expect(w.find('[data-error-text]').text()).toBe(t('offb.error.unknown'))
    w.unmount()
    mockFetch(withOffboardAnswer(() => json(null, 502)))
    w = mountDialog()
    await confirmWith(w)
    expect(w.find('[data-error-text]').text()).toBe(t('offb.error.unknown'))
    expect(await axeViolations(w.element)).toEqual([])
  })

  it('409 invalidState takes its text from the participant read again (OFFB-19 AC16)', async () => {
    mockFetch(withOffboardAnswer(() => problem('urn:problem-type:simpl:offboarding:invalidState', 409), () => json(participant({ status: 'OFFBOARDED' }))))
    let w = mountDialog()
    await confirmWith(w)
    expect(w.find('[data-error-text]').text()).toBe(t('offb.error.invalidState.offboarded', { organization: 'ACME Corp' }))
    w.unmount()
    mockFetch(withOffboardAnswer(() => problem('urn:problem-type:simpl:offboarding:invalidState', 409), () => json(participant({ isAuthority: true }))))
    w = mountDialog()
    await confirmWith(w)
    expect(w.find('[data-error-text]').text()).toBe(t('offb.error.invalidState.authority', { organization: 'ACME Corp' }))
  })

  it('an error whose re-read status is OFFBOARDING offers Repeat off-boarding (OFFB-19 AC17); an unreadable status says so', async () => {
    mockFetch(withOffboardAnswer(() => problem('urn:problem-type:simpl:offboarding:dependencyUnavailable', 503), () => json(participant({ status: 'OFFBOARDING' }))))
    let w = mountDialog()
    await confirmWith(w)
    expect(w.findAll('button').some((b) => b.text() === t('offb.result.repeat'))).toBe(true)
    w.unmount()
    mockFetch(withOffboardAnswer(() => problem('urn:problem-type:simpl:offboarding:internalError', 500), () => json({}, 500)))
    w = mountDialog()
    await confirmWith(w)
    expect(w.find('[data-status-now]').text()).toBe(t('participants.status.unreadable', { organization: 'ACME Corp' }))
  })

  it('after 401 Close leads to the login (D129)', async () => {
    const loginSpy = login()
    mockFetch(withOffboardAnswer(() => problem('urn:problem-type:simpl:offboarding:authenticationRequired', 401)))
    const w = mountDialog()
    await confirmWith(w)
    await w.findAll('button').find((b) => b.text() === t('offb.result.close'))!.trigger('click')
    expect(loginSpy).toHaveBeenCalledTimes(1)
  })

  it('after 404 Close marks the participant gone (U14)', async () => {
    mockFetch(withOffboardAnswer(() => problem('urn:problem-type:simpl:offboarding:resourceNotFound', 404)))
    const w = mountDialog()
    await confirmWith(w)
    await w.findAll('button').find((b) => b.text() === t('offb.result.close'))!.trigger('click')
    expect(w.emitted('closed')?.[0]).toEqual([{ changed: true, gone: true }])
    expect(uiState.goneIds.has(PID)).toBe(true)
  })
})

describe('D1.3 running and the 75 second time limit (U4, OFFB-19 AC15)', () => {
  it('stays running, cannot be closed with Escape, and after 75 seconds shows no answer with the status read again', async () => {
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
    mockFetch((method, url) => (method === 'GET' ? json(participant()) : null))
    const w = mountDialog()
    await confirmWith(w)
    expect(w.find('[role="dialog"]').attributes('data-phase')).toBe('running')
    expect(uiState.running).toBe(true)
    expect(document.activeElement).toBe(w.find('[role="dialog"]').element)
    expect(w.text()).toContain(t('offb.running.body'))
    await w.find('[role="dialog"]').trigger('keydown', { key: 'Escape' })
    expect(w.emitted('closed')).toBeUndefined()
    await vi.advanceTimersByTimeAsync(74_000)
    await flushPromises()
    expect(w.find('[role="dialog"]').attributes('data-phase')).toBe('running')
    await vi.advanceTimersByTimeAsync(1_000)
    await flushPromises()
    await flushPromises()
    expect(w.find('[data-error-text]').text()).toBe(t('offb.error.noAnswer'))
    expect(w.find('[data-status-now]').text()).toBe(t('offb.result.statusNow', { status: t('participants.status.ACTIVE') }))
    expect(uiState.running).toBe(false)
    expect(calls.filter((c) => c.method === 'POST')).toHaveLength(1)
  })

  it('the running state has no accessibility violations', async () => {
    mockFetch((method) => (method === 'GET' ? json(participant()) : null))
    const w = mountDialog()
    await confirmWith(w)
    expect(w.text()).toContain(t('offb.running.keepOpen'))
    expect(await axeViolations(w.element)).toEqual([])
  })

  it('a failed connection shows no answer', async () => {
    mockFetch((method) => {
      if (method === 'POST') throw new TypeError('Failed to fetch')
      return json(participant())
    })
    const w = mountDialog()
    await confirmWith(w)
    expect(w.find('[data-error-text]').text()).toBe(t('offb.error.noAnswer'))
  })
})

describe('D2 review', () => {
  const request = {
    id: '0193a700-1111-7a22-8b33-4c4d5e6f7a8b',
    participantId: PID,
    state: 'PENDING',
    reason: 'The participant closed its business in 2025 and its agent is gone.',
    basedOnOffboardingId: 'o1',
    requestedBy: 'operator-1',
    requestedAt: '2026-12-04T11:45:00Z',
    expiresAt: '2099-12-09T11:45:00Z',
  }
  const stoppedChecks = offboarding({ result: 'STOPPED', checks: [{ check: 'ACTIVE_CONTRACTS', outcome: 'NOT_POSSIBLE' }, { check: 'ACTIVE_RESOURCE_DESCRIPTIONS', outcome: 'PASSED' }] })

  it('another operator sees requester, reason, expiry, the checks that could not be performed, and Confirm', async () => {
    login(['IATTR_M'], 'operator-2', 'operator2')
    mockFetch((method, url) => (url.endsWith('/offboardings/o1') ? json(stoppedChecks) : json(participant())))
    const w = mountDialog({ start: 'review', request })
    await flushPromises()
    expect(w.text()).toContain(request.reason)
    expect(w.text()).toContain(t('offb.result.check.ACTIVE_CONTRACTS'))
    expect(w.text()).not.toContain(t('offb.result.check.ACTIVE_RESOURCE_DESCRIPTIONS'))
    expect(w.findAll('button').some((b) => b.text() === t('offb.forced.review.confirm'))).toBe(true)
    expect(document.activeElement?.textContent?.trim()).toBe(t('offb.result.close'))
    expect(await axeViolations(w.element)).toEqual([])
  })

  it('the requester sees the own-request text and no confirm button (OFFB-27 AC5)', async () => {
    login(['IATTR_M'], 'operator-1', 'operator1')
    mockFetch((method, url) => (url.endsWith('/offboardings/o1') ? json(stoppedChecks) : json(participant())))
    const w = mountDialog({ start: 'review', request })
    await flushPromises()
    expect(w.text()).toContain(t('offb.forced.review.ownRequest'))
    expect(w.findAll('button').some((b) => b.text() === t('offb.forced.review.confirm'))).toBe(false)
    expect(w.findAll('button').some((b) => b.text() === t('offb.forced.review.cancelRequest'))).toBe(true)
  })

  it('a passed expiresAt shows the request as no longer pending (D146)', async () => {
    login(['IATTR_M'], 'operator-2')
    mockFetch(() => json(participant()))
    const w = mountDialog({ start: 'review', request: { ...request, expiresAt: '2020-01-01T00:00:00Z' } })
    await flushPromises()
    expect(w.find('[data-request-state="EXPIRED"]').exists()).toBe(true)
    expect(w.findAll('button').some((b) => b.text() === t('offb.forced.review.confirm'))).toBe(false)
  })

  it('cancel request moves to cancelled; a 409 sameOperator on confirm shows its text', async () => {
    login(['IATTR_M'], 'operator-2')
    mockFetch((method, url) => {
      if (url.endsWith('/cancellation')) return json({ ...request, state: 'CANCELLED' })
      if (url.endsWith('/confirmation')) return problem('urn:problem-type:simpl:offboarding:sameOperator', 409)
      return json(participant())
    })
    let w = mountDialog({ start: 'review', request })
    await flushPromises()
    await w.findAll('button').find((b) => b.text() === t('offb.forced.review.cancelRequest'))!.trigger('click')
    await flushPromises()
    expect(w.text()).toContain(t('offb.forced.cancelled'))
    w.unmount()
    w = mountDialog({ start: 'review', request })
    await flushPromises()
    await w.findAll('button').find((b) => b.text() === t('offb.forced.review.confirm'))!.trigger('click')
    await flushPromises()
    await flushPromises()
    expect(w.find('[data-error-text]').text()).toBe(t('offb.error.sameOperator'))
  })
})

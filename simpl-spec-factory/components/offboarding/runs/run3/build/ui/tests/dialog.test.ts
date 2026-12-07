import { describe, expect, it, vi, beforeEach, afterEach } from 'vitest'
import { flushPromises, mount, type VueWrapper } from '@vue/test-utils'
import PrimeVue from 'primevue/config'

vi.mock('../src/api', async (orig) => {
  const real = await orig<typeof import('../src/api')>()
  return {
    ...real,
    offboardParticipant: vi.fn(),
    getParticipant: vi.fn(),
    getOffboarding: vi.fn(),
    createForcedOffboardingRequest: vi.fn(),
    confirmForcedOffboardingRequest: vi.fn(),
    cancelForcedOffboardingRequest: vi.fn(),
  }
})

import * as api from '../src/api'
import { NoAnswerError } from '../src/api'
import OffboardDialog from '../src/components/OffboardDialog.vue'
import { running } from '../src/guard'
import { t } from '../src/texts'

const m = <T extends (...a: any[]) => any>(f: T) => f as unknown as ReturnType<typeof vi.fn>
const URN = 'urn:problem-type:simpl:offboarding:'
const REASON = 'Participant asked to leave the data space, case GA-2026-114.'
const P = { id: 'p-1', organization: 'ACME Corp' }

let wrapper: VueWrapper | null = null
function mountDialog(props: Record<string, unknown> = {}) {
  wrapper = mount(OffboardDialog, {
    props: { participant: P, mode: 'confirm', me: 'op-1', ...props },
    global: { plugins: [[PrimeVue, { unstyled: true }]] },
    attachTo: document.body,
  })
  return wrapper
}
const tid = (id: string) => wrapper!.find(`[data-testid="${id}"]`)

async function confirmWithReason(reason = REASON) {
  await tid('reason-input').setValue(reason)
  await tid('dialog-submit').trigger('click')
  await flushPromises()
}

function problem(status: number, type: string | null, instance = 'urn:uuid:11111111-1111-1111-1111-111111111111') {
  return { status, body: type ? { type, title: 't', status, detail: 'd', instance } : null, problem: type ? { type, instance } : null }
}
function offboarding(over: Record<string, unknown> = {}) {
  return {
    id: 'att-1',
    participant: { id: 'p-1', status: 'OFFBOARDED' },
    requestedBy: 'op-1',
    requestedAt: '2026-12-04T10:00:00Z',
    finishedAt: '2026-12-04T10:00:30Z',
    result: 'COMPLETED',
    reason: REASON,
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
const created = (body: unknown) => ({ status: 201, body, problem: null })

beforeEach(() => {
  vi.clearAllMocks()
  m(api.getParticipant).mockResolvedValue({ status: 200, body: { id: 'p-1', organization: 'ACME Corp', status: 'ACTIVE', isAuthority: false }, problem: null })
})
afterEach(() => {
  wrapper?.unmount()
  wrapper = null
  document.body.innerHTML = ''
})

describe('D1.1 confirmation', () => {
  it('makes no call before confirmation and focuses Cancel', async () => {
    mountDialog()
    await flushPromises()
    expect(api.offboardParticipant).not.toHaveBeenCalled()
    expect(document.activeElement).toBe(tid('dialog-cancel').element)
    expect(tid('dialog-title').text()).toBe('Off-board ACME Corp?')
    expect(tid('participant-id').text()).toBe('Participant id: p-1')
    const dlg = tid('dialog')
    expect(dlg.attributes('role')).toBe('dialog')
    expect(dlg.attributes('aria-modal')).toBe('true')
    expect(dlg.attributes('aria-describedby')).toBe('dlg-intro dlg-final')
  })

  it('disables Off-board until the reason has 20 characters, and shows the error on leaving the field', async () => {
    mountDialog()
    const submit = tid('dialog-submit')
    expect(submit.attributes('disabled')).toBeDefined()
    await tid('reason-input').setValue('too short')
    expect(submit.attributes('disabled')).toBeDefined()
    await tid('reason-input').setValue(' '.repeat(30))
    expect(submit.attributes('disabled')).toBeDefined()
    expect(tid('reason-error').exists()).toBe(false)
    await tid('reason-input').trigger('blur')
    expect(tid('reason-error').text()).toBe(t('offb.confirm.reason.error'))
    expect(tid('reason-input').attributes('aria-describedby')).toContain('reason-error')
    await tid('reason-input').setValue(REASON)
    expect(submit.attributes('disabled')).toBeUndefined()
  })

  it('cancels without a call, by button and by Escape', async () => {
    const w = mountDialog()
    await tid('dialog-cancel').trigger('click')
    expect(w.emitted('close')![0][0]).toEqual({ reload: false, gone: false, login: false })
    await tid('dialog').trigger('keydown', { key: 'Escape' })
    expect(w.emitted('close')!.length).toBe(2)
    expect(api.offboardParticipant).not.toHaveBeenCalled()
  })

  it('shows the repeat confirmation with an empty reason field', async () => {
    mountDialog({ mode: 'repeat' })
    expect(tid('dialog-title').text()).toBe('Repeat the off-boarding of ACME Corp?')
    expect((tid('reason-input').element as HTMLTextAreaElement).value).toBe('')
    expect(tid('dialog-submit').text()).toBe('Repeat off-boarding')
  })
})

describe('running state', () => {
  it('sends one call with the reason, holds the leave guard, ignores Escape, focuses the dialog', async () => {
    let finish: (v: unknown) => void = () => {}
    m(api.offboardParticipant).mockReturnValue(new Promise((r) => (finish = r)))
    const w = mountDialog()
    await tid('reason-input').setValue(REASON)
    await tid('dialog-submit').trigger('click')
    await tid('dialog-submit').exists() && tid('dialog-submit').trigger('click')
    await flushPromises()
    expect(api.offboardParticipant).toHaveBeenCalledTimes(1)
    expect(api.offboardParticipant).toHaveBeenCalledWith('p-1', REASON)
    expect(running.value).toBe(true)
    expect(tid('running-status').text()).toBe(t('offb.running.aria'))
    expect(document.activeElement).toBe(tid('dialog').element)
    await tid('dialog').trigger('keydown', { key: 'Escape' })
    expect(w.emitted('close')).toBeUndefined()
    finish(created(offboarding()))
    await flushPromises()
    expect(running.value).toBe(false)
    expect(document.activeElement).toBe(tid('result-heading').element)
  })
})

describe('results', () => {
  it('COMPLETED with NO_ADDRESS shows the e-mail state and the counts (OFFB-19 AC1, AC12)', async () => {
    m(api.offboardParticipant).mockResolvedValue(created(offboarding({ notification: 'NO_ADDRESS' })))
    mountDialog()
    await confirmWithReason()
    expect(tid('result-heading').text()).toBe('ACME Corp is offboarded')
    expect(tid('status-now').text()).toBe('Status now: Offboarded')
    expect(tid('notification-state').text()).toBe(t('offb.result.notification.NO_ADDRESS'))
    expect(tid('revoked-credentials').text()).toBe('Credentials revoked in this attempt: 3')
    expect(tid('disabled-accounts').text()).toBe('Accounts disabled in this attempt: 2')
    expect(tid('check-ACTIVE_RESOURCE_DESCRIPTIONS').attributes('data-outcome')).toBe('NOT_APPLICABLE')
    expect(tid('check-ACTIVE_RESOURCE_DESCRIPTIONS').text()).not.toContain('Failed')
    expect(tid('reference').text()).toBe('Attempt reference: att-1')
  })

  it('STOPPED with both checks FAILED lists both with their counts (AC2, AC4, AC18)', async () => {
    m(api.offboardParticipant).mockResolvedValue(
      created(offboarding({ result: 'STOPPED', participant: { id: 'p-1', status: 'ACTIVE' }, checks: [
        { check: 'ACTIVE_CONTRACTS', outcome: 'FAILED', activeCount: 2 },
        { check: 'ACTIVE_RESOURCE_DESCRIPTIONS', outcome: 'FAILED', activeCount: 5 },
      ] })),
    )
    mountDialog()
    await confirmWithReason()
    expect(tid('result-heading').text()).toBe(t('offb.result.stopped.heading'))
    expect(tid('check-ACTIVE_CONTRACTS').text()).toContain('Failed: 2 still active')
    expect(tid('check-ACTIVE_RESOURCE_DESCRIPTIONS').text()).toContain('Failed: 5 still active')
    expect(tid('status-now').text()).toBe('Status now: Active')
    expect(tid('next-failed').exists()).toBe(true)
    expect(tid('next-not-possible').exists()).toBe(false)
    expect(tid('request-forced').exists()).toBe(false)
  })

  it('STOPPED with NOT_POSSIBLE only offers the forced request; one FAILED and one NOT_POSSIBLE gives both what-next texts', async () => {
    m(api.offboardParticipant).mockResolvedValue(
      created(offboarding({ result: 'STOPPED', participant: { id: 'p-1', status: 'ACTIVE' }, checks: [
        { check: 'ACTIVE_CONTRACTS', outcome: 'NOT_POSSIBLE' },
        { check: 'ACTIVE_RESOURCE_DESCRIPTIONS', outcome: 'NOT_APPLICABLE' },
      ] })),
    )
    mountDialog()
    await confirmWithReason()
    expect(tid('check-ACTIVE_CONTRACTS').text()).toContain(t('offb.result.outcome.NOT_POSSIBLE'))
    expect(tid('check-help').text()).toContain('An agent of the participant did not answer')
    expect(tid('next-failed').exists()).toBe(false)
    expect(tid('next-not-possible').exists()).toBe(true)
    expect(tid('forced-hint').exists()).toBe(true)
    expect(tid('request-forced').exists()).toBe(true)
    wrapper!.unmount()

    m(api.offboardParticipant).mockResolvedValue(
      created(offboarding({ result: 'STOPPED', checks: [
        { check: 'ACTIVE_CONTRACTS', outcome: 'FAILED', activeCount: 1 },
        { check: 'ACTIVE_RESOURCE_DESCRIPTIONS', outcome: 'NOT_POSSIBLE' },
      ] })),
    )
    mountDialog()
    await confirmWithReason()
    expect(tid('next-failed').exists()).toBe(true)
    expect(tid('next-not-possible').exists()).toBe(true)
    expect(tid('request-forced').exists()).toBe(false)
  })

  it('INTERRUPTED shows Offboarding, failed counts only above 0, and repeat asks again with an empty field', async () => {
    m(api.offboardParticipant).mockResolvedValue(
      created(offboarding({ result: 'INTERRUPTED', participant: { id: 'p-1', status: 'OFFBOARDING' }, checks: [], failedRevocations: 1, failedAccounts: 0, notification: 'NOT_APPLICABLE' })),
    )
    mountDialog()
    await confirmWithReason()
    expect(tid('result-heading').text()).toBe(t('offb.result.interrupted.heading'))
    expect(tid('status-now').text()).toBe('Status now: Offboarding')
    expect(tid('checks-not-run').exists()).toBe(true)
    expect(tid('failed-revocations').exists()).toBe(true)
    expect(tid('failed-accounts').exists()).toBe(false)
    expect(tid('notification').exists()).toBe(false)
    await tid('result-repeat').trigger('click')
    expect(tid('dialog-title').text()).toBe('Repeat the off-boarding of ACME Corp?')
    expect((tid('reason-input').element as HTMLTextAreaElement).value).toBe('')
    expect(api.offboardParticipant).toHaveBeenCalledTimes(1)
    await confirmWithReason()
    expect(api.offboardParticipant).toHaveBeenCalledTimes(2)
  })

  it('Close from a result asks the parent to read the screen again', async () => {
    m(api.offboardParticipant).mockResolvedValue(created(offboarding()))
    const w = mountDialog()
    await confirmWithReason()
    await tid('result-close').trigger('click')
    expect(w.emitted('close')![0][0]).toEqual({ reload: true, gone: false, login: false })
  })
})

describe('errors, one per problem type of the contract (D1.7)', () => {
  const cases: Array<[string, number, string]> = [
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
  it.each(cases)('%s (%i) shows its decided text', async (type, status, key) => {
    m(api.offboardParticipant).mockResolvedValue(problem(status, URN + type))
    mountDialog()
    await confirmWithReason()
    expect(tid('problem-message').text()).toBe(t(key, { organization: 'ACME Corp' }))
    expect(tid('error-heading').text()).toBe(t('offb.error.heading'))
    expect(tid('error-reference').text()).toBe('Reference: urn:uuid:11111111-1111-1111-1111-111111111111')
    expect(api.offboardParticipant).toHaveBeenCalledTimes(1)
    expect(document.activeElement).toBe(tid('error-heading').element)
  })

  it('sameOperator (confirm of a forced request) shows its text', async () => {
    m(api.confirmForcedOffboardingRequest).mockResolvedValue(problem(409, URN + 'sameOperator'))
    m(api.getOffboarding).mockResolvedValue({ status: 200, body: offboarding({ checks: [] }), problem: null })
    mountDialog({ mode: 'review', request: pendingRequest('someone-else') })
    await flushPromises()
    await tid('forced-confirm').trigger('click')
    await flushPromises()
    expect(tid('problem-message').text()).toBe(t('offb.error.sameOperator'))
  })

  it('re-reads the participant: status line, and repeat offered for Offboarding (AC10, AC17)', async () => {
    m(api.getParticipant).mockResolvedValue({ status: 200, body: { id: 'p-1', status: 'OFFBOARDING' }, problem: null })
    m(api.offboardParticipant).mockResolvedValue(problem(500, URN + 'internalError'))
    mountDialog()
    await confirmWithReason()
    expect(tid('status-now').text()).toBe('Status now: Offboarding')
    expect(tid('result-repeat').exists()).toBe(true)
  })

  it('says unreadable when the re-read fails', async () => {
    m(api.getParticipant).mockRejectedValue(new NoAnswerError('x'))
    m(api.offboardParticipant).mockResolvedValue(problem(503, URN + 'dependencyUnavailable'))
    mountDialog()
    await confirmWithReason()
    expect(tid('status-now').text()).toBe(t('participants.status.unreadable', { organization: 'ACME Corp' }))
    expect(tid('result-repeat').exists()).toBe(false)
  })

  it('409 invalidState text follows the participant read again (AC16)', async () => {
    m(api.offboardParticipant).mockResolvedValue(problem(409, URN + 'invalidState'))
    m(api.getParticipant).mockResolvedValue({ status: 200, body: { id: 'p-1', status: 'OFFBOARDED', isAuthority: false }, problem: null })
    mountDialog()
    await confirmWithReason()
    expect(tid('problem-message').text()).toBe(t('offb.error.invalidState.offboarded', { organization: 'ACME Corp' }))
    wrapper!.unmount()
    m(api.getParticipant).mockResolvedValue({ status: 200, body: { id: 'p-1', status: 'ACTIVE', isAuthority: true }, problem: null })
    mountDialog()
    await confirmWithReason()
    expect(tid('problem-message').text()).toBe(t('offb.error.invalidState.authority', { organization: 'ACME Corp' }))
  })

  it('a known status with an unknown type, or no problem body, shows the unexpected-answer text (C29)', async () => {
    m(api.offboardParticipant).mockResolvedValue(problem(500, URN + 'brandNew'))
    mountDialog()
    await confirmWithReason()
    expect(tid('problem-message').text()).toBe(t('offb.error.unknown'))
    wrapper!.unmount()
    m(api.offboardParticipant).mockResolvedValue(problem(400, URN + 'internalError'))
    mountDialog()
    await confirmWithReason()
    expect(tid('problem-message').text()).toBe(t('offb.error.unknown'))
    wrapper!.unmount()
    m(api.offboardParticipant).mockResolvedValue(problem(502, null))
    mountDialog()
    await confirmWithReason()
    expect(tid('problem-message').text()).toBe(t('offb.error.unknown'))
    expect(tid('error-reference').exists()).toBe(false)
  })

  it('401: no status line, no call to re-read, Close leads to the login (AC13)', async () => {
    m(api.offboardParticipant).mockResolvedValue(problem(401, URN + 'authenticationRequired'))
    const w = mountDialog()
    await confirmWithReason()
    expect(tid('status-now').exists()).toBe(false)
    expect(api.getParticipant).not.toHaveBeenCalled()
    await tid('result-close').trigger('click')
    expect(w.emitted('close')![0][0]).toEqual({ reload: true, gone: false, login: true })
  })

  it('404: no status line, Close reports that the participant is gone (AC10)', async () => {
    m(api.offboardParticipant).mockResolvedValue(problem(404, URN + 'resourceNotFound'))
    const w = mountDialog()
    await confirmWithReason()
    expect(tid('status-now').exists()).toBe(false)
    await tid('result-close').trigger('click')
    expect(w.emitted('close')![0][0]).toMatchObject({ gone: true })
  })

  it('no answer within 75 seconds, or a network error, shows the no-answer text and reads the status again (AC15)', async () => {
    m(api.offboardParticipant).mockRejectedValue(new NoAnswerError('timeout'))
    mountDialog()
    await confirmWithReason()
    expect(tid('problem-message').text()).toBe(t('offb.error.noAnswer'))
    expect(api.getParticipant).toHaveBeenCalledTimes(1)
    expect(tid('status-now').text()).toBe('Status now: Active')
    expect(api.offboardParticipant).toHaveBeenCalledTimes(1)
  })

  it('a dependency that is down (the participant read fails with a network error too) still ends in the dialog', async () => {
    m(api.offboardParticipant).mockRejectedValue(new TypeError('Failed to fetch'))
    m(api.getParticipant).mockRejectedValue(new TypeError('Failed to fetch'))
    mountDialog()
    await confirmWithReason()
    expect(tid('problem-message').text()).toBe(t('offb.error.noAnswer'))
    expect(tid('status-now').text()).toContain('could not be read')
  })

  it('a 201 without a result is an unexpected answer', async () => {
    m(api.offboardParticipant).mockResolvedValue(created({ nonsense: true }))
    mountDialog()
    await confirmWithReason()
    expect(tid('problem-message').text()).toBe(t('offb.error.unknown'))
  })

  it('Escape in an error state acts as Close', async () => {
    m(api.offboardParticipant).mockResolvedValue(problem(500, URN + 'internalError'))
    const w = mountDialog()
    await confirmWithReason()
    await tid('dialog').trigger('keydown', { key: 'Escape' })
    expect(w.emitted('close')![0][0]).toMatchObject({ reload: true })
  })
})

function pendingRequest(requestedBy: string) {
  return {
    id: 'req-1',
    participantId: 'p-1',
    state: 'PENDING',
    reason: 'The agent is gone and the participant closed its business.',
    basedOnOffboardingId: 'att-0',
    requestedBy,
    requestedAt: '2026-12-04T10:00:00Z',
    expiresAt: '2026-12-09T10:00:00Z',
  }
}

describe('forced off-boarding (D2)', () => {
  const stopped = () =>
    created(offboarding({ result: 'STOPPED', participant: { id: 'p-1', status: 'ACTIVE' }, checks: [
      { check: 'ACTIVE_CONTRACTS', outcome: 'NOT_POSSIBLE' },
      { check: 'ACTIVE_RESOURCE_DESCRIPTIONS', outcome: 'PASSED' },
    ] }))

  it('D2.1 lists the checks that could not be performed, validates the reason, sends one request, shows the expiry', async () => {
    m(api.offboardParticipant).mockResolvedValue(stopped())
    m(api.createForcedOffboardingRequest).mockResolvedValue(created(pendingRequest('op-1')))
    mountDialog()
    await confirmWithReason()
    await tid('request-forced').trigger('click')
    expect(tid('dialog-title').text()).toBe('Request a forced off-boarding of ACME Corp?')
    expect(tid('check-ACTIVE_CONTRACTS').exists()).toBe(true)
    expect(tid('check-ACTIVE_RESOURCE_DESCRIPTIONS').exists()).toBe(false)
    expect(tid('forced-send').attributes('disabled')).toBeDefined()
    await tid('reason-input').setValue('short')
    await tid('reason-input').trigger('blur')
    expect(tid('reason-error').text()).toBe(t('offb.forced.request.reason.error'))
    await tid('reason-input').setValue('The agent of the participant is gone for good.')
    await tid('forced-send').trigger('click')
    await flushPromises()
    expect(api.createForcedOffboardingRequest).toHaveBeenCalledTimes(1)
    expect(api.createForcedOffboardingRequest).toHaveBeenCalledWith('p-1', 'The agent of the participant is gone for good.')
    expect(tid('result-heading').text()).toBe(t('offb.forced.pending.heading'))
    expect(tid('forced-pending-body').text()).toContain('until')
    expect(tid('reference').text()).toBe('Request reference: req-1')
  })

  it('D2.1 Cancel goes back to the stopped result without a call', async () => {
    m(api.offboardParticipant).mockResolvedValue(stopped())
    mountDialog()
    await confirmWithReason()
    await tid('request-forced').trigger('click')
    await tid('dialog-cancel').trigger('click')
    expect(tid('result-heading').text()).toBe(t('offb.result.stopped.heading'))
    expect(api.createForcedOffboardingRequest).not.toHaveBeenCalled()
  })

  it('D2.1 errors use the forced texts', async () => {
    m(api.offboardParticipant).mockResolvedValue(stopped())
    m(api.createForcedOffboardingRequest).mockResolvedValue(problem(409, URN + 'invalidState'))
    mountDialog()
    await confirmWithReason()
    await tid('request-forced').trigger('click')
    await tid('reason-input').setValue('The agent of the participant is gone for good.')
    await tid('forced-send').trigger('click')
    await flushPromises()
    expect(tid('problem-message').text()).toBe(t('offb.error.invalidState.notForceable'))
  })

  it('D2.3 review by another operator lists the NOT_POSSIBLE checks and offers Confirm, Cancel request and Close', async () => {
    m(api.getOffboarding).mockResolvedValue({ status: 200, body: offboarding({ checks: [
      { check: 'ACTIVE_CONTRACTS', outcome: 'NOT_POSSIBLE' },
      { check: 'ACTIVE_RESOURCE_DESCRIPTIONS', outcome: 'PASSED' },
    ] }), problem: null })
    mountDialog({ mode: 'review', request: pendingRequest('op-2') })
    await flushPromises()
    expect(api.getOffboarding).toHaveBeenCalledWith('p-1', 'att-0')
    expect(tid('review-intro').text()).toContain('op-2 asked for a forced off-boarding')
    expect(tid('forced-reason').text()).toBe('Reason: The agent is gone and the participant closed its business.')
    expect(tid('review-expires').text()).toContain('The request expires on')
    expect(tid('check-ACTIVE_CONTRACTS').attributes('data-outcome')).toBe('NOT_POSSIBLE')
    expect(tid('check-ACTIVE_RESOURCE_DESCRIPTIONS').exists()).toBe(false)
    expect(tid('forced-confirm').exists()).toBe(true)
    expect(tid('forced-cancel-request').exists()).toBe(true)
    expect(document.activeElement).toBe(tid('result-close').element)
    expect(tid('dialog').attributes('aria-describedby')).toBe('dlg-effects dlg-final')
  })

  it('D2.4 the requester has no confirm button and sees the own-request text', async () => {
    m(api.getOffboarding).mockResolvedValue({ status: 404, body: null, problem: null })
    const w = mountDialog({ mode: 'review', request: pendingRequest('op-1') })
    await flushPromises()
    expect(tid('forced-confirm').exists()).toBe(false)
    expect(tid('own-request').text()).toBe(t('offb.forced.review.ownRequest'))
    expect(tid('forced-cancel-request').exists()).toBe(true)
    await tid('result-close').trigger('click')
    expect(w.emitted('close')![0][0]).toMatchObject({ reload: false })
    expect(api.confirmForcedOffboardingRequest).not.toHaveBeenCalled()
  })

  it('confirming runs, then shows the forced result with both operators, the reason and the checks (OFFB-27 AC6)', async () => {
    m(api.getOffboarding).mockRejectedValue(new NoAnswerError('x'))
    m(api.confirmForcedOffboardingRequest).mockResolvedValue(
      created(offboarding({ result: 'FORCED', notification: 'SENT', checks: [{ check: 'ACTIVE_CONTRACTS', outcome: 'NOT_POSSIBLE' }], forcedRequest: { id: 'req-1', requestedBy: 'op-1', confirmedBy: 'op-2', reason: 'The agent is gone.' } })),
    )
    mountDialog({ mode: 'review', request: pendingRequest('op-1'), me: 'op-2' })
    await flushPromises()
    await tid('forced-confirm').trigger('click')
    await flushPromises()
    expect(api.confirmForcedOffboardingRequest).toHaveBeenCalledTimes(1)
    expect(api.confirmForcedOffboardingRequest).toHaveBeenCalledWith('p-1', 'req-1')
    expect(tid('result-heading').text()).toBe('ACME Corp is offboarded (forced)')
    expect(tid('forced-requested-by').text()).toBe('Requested by: op-1')
    expect(tid('forced-confirmed-by').text()).toBe('Confirmed by: op-2')
    expect(tid('forced-reason').text()).toBe('Reason: The agent is gone.')
    expect(tid('notification-state').text()).toBe(t('offb.result.notification.SENT'))
    expect(tid('check-ACTIVE_CONTRACTS').exists()).toBe(true)
  })

  it('cancelling a request shows the cancelled text; a failed cancel shows the not-pending text', async () => {
    m(api.getOffboarding).mockResolvedValue({ status: 404, body: null, problem: null })
    m(api.cancelForcedOffboardingRequest).mockResolvedValue({ status: 200, body: { state: 'CANCELLED' }, problem: null })
    mountDialog({ mode: 'review', request: pendingRequest('op-2') })
    await flushPromises()
    await tid('forced-cancel-request').trigger('click')
    await flushPromises()
    expect(tid('result-heading').text()).toBe(t('offb.forced.cancelled'))
    wrapper!.unmount()
    m(api.cancelForcedOffboardingRequest).mockResolvedValue(problem(409, URN + 'invalidState'))
    mountDialog({ mode: 'review', request: pendingRequest('op-2') })
    await flushPromises()
    await tid('forced-cancel-request').trigger('click')
    await flushPromises()
    expect(tid('problem-message').text()).toBe(t('offb.error.invalidState.forcedNotPending'))
  })
})

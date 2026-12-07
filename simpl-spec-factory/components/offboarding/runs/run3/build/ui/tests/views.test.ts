import { describe, expect, it, vi, beforeEach, afterEach } from 'vitest'
import { flushPromises, mount, type VueWrapper } from '@vue/test-utils'
import { createMemoryHistory } from 'vue-router'
import PrimeVue from 'primevue/config'

vi.mock('../src/api', async (orig) => {
  const real = await orig<typeof import('../src/api')>()
  return {
    ...real,
    listParticipants: vi.fn(),
    getParticipant: vi.fn(),
    listForcedOffboardingRequests: vi.fn(),
    getOffboarding: vi.fn(),
    updateCredential: vi.fn(),
    createCredential: vi.fn(),
    offboardParticipant: vi.fn(),
  }
})
vi.mock('../src/auth', async (orig) => {
  const real = await orig<typeof import('../src/auth')>()
  return { ...real, login: vi.fn().mockResolvedValue(undefined) }
})

import * as api from '../src/api'
import { login, session } from '../src/auth'
import ActionButton from '../src/components/ActionButton.vue'
import App from '../src/App.vue'
import { createAppRouter } from '../src/router'
import { running } from '../src/guard'
import { t } from '../src/texts'

const m = (f: unknown) => f as ReturnType<typeof vi.fn>
const ok = (body: unknown) => ({ status: 200, body, problem: null })

function person(id: string, organization: string, status: string, extra: Record<string, unknown> = {}) {
  return {
    id,
    organization,
    status,
    isAuthority: false,
    creationTimestamp: '2025-01-20T17:32:28Z',
    statusChangeTimestamp: '2026-12-04T10:15:34Z',
    applicantEmail: `legal@${organization.toLowerCase()}.example`,
    agents: [{ credentialId: `cred-${id}`, credentialStatus: status === 'ACTIVE' ? 'VALID' : 'SUSPENDED', tier2Fqdn: 'agent.example' }],
    ...extra,
  }
}

let wrapper: VueWrapper | null = null
async function open(path: string, who: 'op' | 'notary' = 'op') {
  session.sub = 'op-1'
  session.name = who === 'op' ? 'operator1' : 'notary1'
  session.canOffboard = who === 'op'
  session.roleLabel = who === 'op' ? 'IATTR_M' : 'NOTARY'
  const router = createAppRouter(createMemoryHistory())
  router.push(path)
  await router.isReady()
  wrapper = mount(App, { global: { plugins: [router, [PrimeVue, { unstyled: true }]] }, attachTo: document.body })
  await flushPromises()
  return router
}
const tid = (id: string) => wrapper!.find(`[data-testid="${id}"]`)
const row = (id: string) => wrapper!.find(`[data-testid="participant-row-${id}"]`)

beforeEach(() => {
  vi.clearAllMocks()
  m(api.listParticipants).mockResolvedValue(
    ok({ page: 0, pageSize: 10, total: 23, items: [person('a', 'Alpha', 'ACTIVE'), person('b', 'Beta', 'OFFBOARDING'), person('c', 'Gamma', 'OFFBOARDED'), person('d', 'Delta', 'ACTIVE', { isAuthority: true }), person('e', 'Eps', 'ACTIVE', { isAuthority: undefined })] }),
  )
  m(api.getParticipant).mockResolvedValue(ok(person('a', 'Alpha', 'ACTIVE')))
  m(api.listForcedOffboardingRequests).mockResolvedValue(ok({ items: [] }))
})
afterEach(() => {
  wrapper?.unmount()
  wrapper = null
  running.value = false
  document.body.innerHTML = ''
})

describe('ActionButton: the reason of a disabled action is visible on hover and on keyboard focus (D129)', () => {
  const mk = () => mount(ActionButton, { props: { label: 'Suspend', testid: 'x', reason: 'Not available while the off-boarding is not finished.' }, attachTo: document.body })
  it('shows the reason on focus and hides it on blur', async () => {
    const w = mk()
    const tip = w.find('[role="tooltip"]')
    expect(tip.isVisible()).toBe(false)
    expect(w.find('button').attributes('aria-disabled')).toBe('true')
    expect(w.find('button').attributes('aria-describedby')).toBe(tip.attributes('id'))
    await w.find('button').trigger('focus')
    expect(tip.isVisible()).toBe(true)
    expect(tip.text()).toBe('Not available while the off-boarding is not finished.')
    await w.find('button').trigger('blur')
    expect(tip.isVisible()).toBe(false)
    w.unmount()
  })
  it('shows the reason on hover, and Escape dismisses it without moving focus', async () => {
    const w = mk()
    const tip = w.find('[role="tooltip"]')
    await w.find('span').trigger('mouseenter')
    expect(tip.isVisible()).toBe(true)
    await w.find('button').trigger('keydown', { key: 'Escape' })
    expect(tip.isVisible()).toBe(false)
    await w.find('span').trigger('mouseleave')
    await w.find('span').trigger('mouseenter')
    expect(tip.isVisible()).toBe(true)
    w.unmount()
  })
  it('does not emit when disabled and emits when enabled', async () => {
    const w = mk()
    await w.find('button').trigger('click')
    expect(w.emitted('activate')).toBeUndefined()
    await w.setProps({ reason: null })
    expect(w.find('[role="tooltip"]').exists()).toBe(false)
    await w.find('button').trigger('click')
    expect(w.emitted('activate')!.length).toBe(1)
    w.unmount()
  })
})

describe('SC1 participant list', () => {
  it('redirects / to the list and reads page 0 with the page size 10', async () => {
    const router = await open('/')
    expect(router.currentRoute.value.path).toBe('/identity-provider/participants')
    expect(api.listParticipants).toHaveBeenCalledWith(0, 10, [])
    expect(tid('app-user').text()).toBe('operator1 (IATTR_M)')
    expect(wrapper!.findAll('tbody tr').length).toBe(5)
    expect(tid('result-count').text()).toBe('23 participants')
  })

  it('shows Off-board only for Active non-authority rows, repeat for Offboarding (OFFB-18 AC1, AC6, AC7)', async () => {
    await open('/identity-provider/participants')
    expect(row('a').find('[data-testid="action-offboard"]').attributes('aria-label')).toBe('Off-board Alpha')
    expect(row('b').find('[data-testid="action-offboard"]').exists()).toBe(false)
    expect(row('b').find('[data-testid="action-repeat-offboard"]').attributes('aria-label')).toBe('Repeat off-boarding of Beta')
    expect(row('c').find('[data-testid="action-offboard"]').exists()).toBe(false)
    expect(row('c').find('[data-testid="action-repeat-offboard"]').exists()).toBe(false)
    expect(row('d').find('[data-testid="action-offboard"]').exists()).toBe(false)
    expect(row('e').find('[data-testid="action-offboard"]').exists()).toBe(false)
  })

  it('disables the credential actions with a visible reason following the status (OFFB-20 AC8, AC9)', async () => {
    await open('/identity-provider/participants')
    const b = row('b')
    expect(b.find('[data-testid="action-revoke"]').attributes('aria-disabled')).toBeUndefined()
    expect(b.find('[data-testid="action-reactivate"]').attributes('aria-disabled')).toBe('true')
    await b.find('[data-testid="action-reactivate"]').trigger('focus')
    expect(b.find('[data-testid="action-reactivate-reason"]').isVisible()).toBe(true)
    expect(b.find('[data-testid="action-reactivate-reason"]').text()).toBe(t('participants.action.disabled.offboarding'))
    const c = row('c')
    expect(c.find('[data-testid="action-revoke"]').attributes('aria-disabled')).toBe('true')
    await c.find('[data-testid="action-revoke"]').trigger('focus')
    expect(c.find('[data-testid="action-revoke-reason"]').text()).toBe(t('participants.action.disabled.offboarded'))
    expect(row('a').find('[data-testid="action-suspend"]').attributes('aria-disabled')).toBeUndefined()
  })

  it('shows the status column and note for every user, and no actions for a read-only user (U13, U23)', async () => {
    await open('/identity-provider/participants', 'notary')
    expect(row('b').find('[data-testid="cell-status"]').text()).toContain('Offboarding')
    expect(row('b').find('[data-testid="status-note"]').text()).toBe('Not finished')
    expect(row('c').find('[data-testid="cell-status"]').text()).toBe('Offboarded')
    expect(wrapper!.findAll('[data-testid^="action-"]').length).toBe(0)
  })

  it('reads the filter and page from the page address and shows the pager (U9, U22)', async () => {
    await open('/identity-provider/participants?statuses=OFFBOARDING&statuses=OFFBOARDED&page=2')
    expect(api.listParticipants).toHaveBeenCalledWith(1, 10, ['OFFBOARDING', 'OFFBOARDED'])
    expect(tid('pager-status').text()).toBe('Page 2 of 3')
    expect(tid('filter-option-OFFBOARDED').element).toHaveProperty('checked', true)
    expect(tid('filter-option-ACTIVE').element).toHaveProperty('checked', false)
    expect(wrapper!.find('[data-testid="chip-remove-OFFBOARDED"]').attributes('aria-label')).toBe('Remove filter Offboarded')
    expect(tid('pager-previous').attributes('disabled')).toBeUndefined()
  })

  it('drops an unknown status before the call and shows the note (OFFB-20 AC11)', async () => {
    const router = await open('/identity-provider/participants?statuses=SUSPENDED&statuses=ACTIVE')
    expect(api.listParticipants).toHaveBeenCalledTimes(1)
    expect(api.listParticipants).toHaveBeenCalledWith(0, 10, ['ACTIVE'])
    expect(tid('filter-note').text()).toBe(t('participants.filter.invalidDropped'))
    expect(router.currentRoute.value.query).toEqual({ statuses: ['ACTIVE'] })
  })

  it('changing the filter returns to page 1 and clears the note; Clear filter shows every status (AC6, AC10)', async () => {
    const router = await open('/identity-provider/participants?statuses=OFFBOARDED&page=2')
    await tid('filter-option-ACTIVE').setValue(true)
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({ statuses: ['ACTIVE', 'OFFBOARDED'] })
    expect(api.listParticipants).toHaveBeenLastCalledWith(0, 10, ['ACTIVE', 'OFFBOARDED'])
    await tid('filter-clear').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({})
    expect(api.listParticipants).toHaveBeenLastCalledWith(0, 10, [])
  })

  it('pages with Next and Previous', async () => {
    const router = await open('/identity-provider/participants')
    expect(tid('pager-previous').attributes('disabled')).toBeDefined()
    await tid('pager-next').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({ page: '2' })
    expect(api.listParticipants).toHaveBeenLastCalledWith(1, 10, [])
    await tid('pager-previous').trigger('click')
    await flushPromises()
    expect(api.listParticipants).toHaveBeenLastCalledWith(0, 10, [])
  })

  it('shows loading error with retry, and the two empty states', async () => {
    m(api.listParticipants).mockRejectedValueOnce(new api.NoAnswerError('x'))
    await open('/identity-provider/participants')
    expect(tid('list-error').text()).toContain(t('participants.list.error'))
    m(api.listParticipants).mockResolvedValue(ok({ total: 0, items: [] }))
    await tid('list-retry').trigger('click')
    await flushPromises()
    expect(tid('list-empty').text()).toBe(t('participants.list.empty'))
    wrapper!.unmount()
    await open('/identity-provider/participants?statuses=OFFBOARDED')
    expect(tid('list-empty').text()).toBe(t('participants.list.emptyFiltered'))
  })

  it('goes to the login on a 401', async () => {
    m(api.listParticipants).mockResolvedValue({ status: 401, body: null, problem: null })
    await open('/identity-provider/participants')
    expect(login).toHaveBeenCalled()
  })

  it('opens the dialog from Off-board, makes no call, and after Close reads the list again and focuses the organisation link (AC11)', async () => {
    await open('/identity-provider/participants')
    await row('a').find('[data-testid="action-offboard"]').trigger('click')
    expect(tid('dialog-title').text()).toBe('Off-board Alpha?')
    expect(api.offboardParticipant).not.toHaveBeenCalled()
    m(api.offboardParticipant).mockResolvedValue({ status: 201, problem: null, body: { id: 'att', participant: { id: 'a', status: 'OFFBOARDED' }, result: 'COMPLETED', checks: [], revokedCredentials: 1, failedRevocations: 0, disabledAccounts: 0, failedAccounts: 0, notification: 'QUEUED' } })
    await tid('reason-input').setValue('Participant asked to leave the data space, case GA-2026-114.')
    await tid('dialog-submit').trigger('click')
    await flushPromises()
    const before = m(api.listParticipants).mock.calls.length
    await tid('result-close').trigger('click')
    await flushPromises()
    expect(m(api.listParticipants).mock.calls.length).toBe(before + 1)
    expect(tid('dialog').exists()).toBe(false)
    expect(document.activeElement).toBe(tid('org-link-a').element)
  })

  it('a credential action calls the Identity Provider and reads the list again', async () => {
    m(api.updateCredential).mockResolvedValue(ok({}))
    await open('/identity-provider/participants')
    await row('a').find('[data-testid="action-suspend"]').trigger('click')
    await flushPromises()
    expect(api.updateCredential).toHaveBeenCalledWith('cred-a', 'SUSPENDED', expect.any(String))
    expect(api.listParticipants).toHaveBeenCalledTimes(2)
    m(api.updateCredential).mockResolvedValue({ status: 409, body: { type: 'urn:problem-type:simpl:offboarding:invalidState' }, problem: { type: 'urn:problem-type:simpl:offboarding:invalidState' } })
    await row('a').find('[data-testid="action-suspend"]').trigger('click')
    await flushPromises()
    expect(tid('action-error').exists()).toBe(true)
  })
})

describe('SC2 participant detail', () => {
  it('shows the status, status since, explanation and the Off-board action', async () => {
    await open('/identity-provider/participants/a')
    expect(tid('detail-title').text()).toBe('Alpha')
    expect(tid('status-value').text()).toBe('Active')
    expect(tid('field-status-since').text()).toContain('2026')
    expect(tid('action-offboard').attributes('aria-label')).toBe('Off-board Alpha')
    expect(tid('action-renew').exists()).toBe(true)
    expect(api.listForcedOffboardingRequests).toHaveBeenCalledWith('a', ['PENDING'])
  })

  it('shows the explanations and disabled Suspend, Re-activate and Renew for Offboarding and Offboarded (AC8, AC9)', async () => {
    m(api.getParticipant).mockResolvedValue(ok(person('b', 'Beta', 'OFFBOARDING')))
    await open('/identity-provider/participants/b')
    expect(tid('status-detail').text()).toBe(t('participants.status.OFFBOARDING.detail'))
    expect(tid('action-repeat-offboard').exists()).toBe(true)
    for (const k of ['suspend', 'reactivate', 'renew']) expect(tid(`action-${k}`).attributes('aria-disabled')).toBe('true')
    expect(tid('action-revoke').attributes('aria-disabled')).toBeUndefined()
    wrapper!.unmount()
    m(api.getParticipant).mockResolvedValue(ok(person('c', 'Gamma', 'OFFBOARDED')))
    await open('/identity-provider/participants/c')
    expect(tid('status-detail').text()).toBe(t('participants.status.OFFBOARDED.detail'))
    for (const k of ['revoke', 'suspend', 'reactivate', 'renew']) expect(tid(`action-${k}`).attributes('aria-disabled')).toBe('true')
    expect(tid('action-offboard').exists()).toBe(false)
    expect(tid('action-repeat-offboard').exists()).toBe(false)
  })

  it('read-only users see the status without any action (m11)', async () => {
    m(api.getParticipant).mockResolvedValue(ok(person('b', 'Beta', 'OFFBOARDING')))
    await open('/identity-provider/participants/b', 'notary')
    expect(tid('status-value').text()).toBe('Offboarding')
    expect(wrapper!.findAll('[data-testid^="action-"]').length).toBe(0)
    expect(api.listForcedOffboardingRequests).not.toHaveBeenCalled()
  })

  it('a pending forced request shows the waiting text and Review forced off-boarding in place of Off-board (OFFB-27 AC3)', async () => {
    m(api.listForcedOffboardingRequests).mockResolvedValue(ok({ items: [{ id: 'r1', participantId: 'a', state: 'PENDING', reason: 'The agent is gone and the business closed.', basedOnOffboardingId: 'o1', requestedBy: 'op-9', requestedAt: '2026-12-04T10:00:00Z', expiresAt: '2026-12-09T10:00:00Z' }] }))
    m(api.getOffboarding).mockResolvedValue(ok({ checks: [{ check: 'ACTIVE_CONTRACTS', outcome: 'NOT_POSSIBLE' }] }))
    await open('/identity-provider/participants/a')
    expect(tid('forced-pending').text()).toBe(t('participants.status.forcedPending'))
    expect(tid('action-offboard').exists()).toBe(false)
    expect(tid('action-review-forced').attributes('aria-label')).toBe('Review forced off-boarding of Alpha')
    await tid('action-review-forced').trigger('click')
    await flushPromises()
    expect(tid('review-panel').attributes('data-own')).toBe('false')
    expect(tid('check-ACTIVE_CONTRACTS').exists()).toBe(true)
    await tid('result-close').trigger('click')
    await flushPromises()
    expect(tid('dialog').exists()).toBe(false)
    expect(document.activeElement).toBe(tid('status-heading').element)
  })

  it('the requester sees the review without a confirm button', async () => {
    m(api.listForcedOffboardingRequests).mockResolvedValue(ok({ items: [{ id: 'r1', participantId: 'a', state: 'PENDING', reason: 'The agent is gone and the business closed.', basedOnOffboardingId: 'o1', requestedBy: 'op-1', requestedAt: '2026-12-04T10:00:00Z', expiresAt: '2026-12-09T10:00:00Z' }] }))
    m(api.getOffboarding).mockResolvedValue({ status: 404, body: null, problem: null })
    await open('/identity-provider/participants/a')
    await tid('action-review-forced').trigger('click')
    await flushPromises()
    expect(tid('review-panel').attributes('data-own')).toBe('true')
    expect(tid('forced-confirm').exists()).toBe(false)
  })

  it('after a 404 answer, Close takes the user to the list; the back link keeps the filter', async () => {
    const router = await open('/identity-provider/participants/a?statuses=ACTIVE')
    expect(tid('back-link').attributes('href')).toBe('/identity-provider/participants?statuses=ACTIVE')
    await tid('action-offboard').trigger('click')
    m(api.offboardParticipant).mockResolvedValue({ status: 404, body: { type: 'urn:problem-type:simpl:offboarding:resourceNotFound', instance: 'i' }, problem: { type: 'urn:problem-type:simpl:offboarding:resourceNotFound', instance: 'i' } })
    await tid('reason-input').setValue('Participant asked to leave the data space, case GA-2026-114.')
    await tid('dialog-submit').trigger('click')
    await flushPromises()
    await tid('result-close').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.path).toBe('/identity-provider/participants')
  })

  it('goes to the login after a 401 and Close', async () => {
    await open('/identity-provider/participants/a')
    await tid('action-offboard').trigger('click')
    m(api.offboardParticipant).mockResolvedValue({ status: 401, body: { type: 'urn:problem-type:simpl:offboarding:authenticationRequired', instance: 'i' }, problem: { type: 'urn:problem-type:simpl:offboarding:authenticationRequired', instance: 'i' } })
    await tid('reason-input').setValue('Participant asked to leave the data space, case GA-2026-114.')
    await tid('dialog-submit').trigger('click')
    await flushPromises()
    expect(tid('problem-message').text()).toBe(t('offb.error.authenticationRequired'))
    expect(login).not.toHaveBeenCalled()
    await tid('result-close').trigger('click')
    await flushPromises()
    expect(login).toHaveBeenCalledTimes(1)
  })

  it('shows an error when the participant cannot be read, and redirects to the list on 404', async () => {
    m(api.getParticipant).mockRejectedValue(new api.NoAnswerError('x'))
    await open('/identity-provider/participants/a')
    expect(tid('detail-error').exists()).toBe(true)
    wrapper!.unmount()
    m(api.getParticipant).mockResolvedValue({ status: 404, body: null, problem: null })
    const router = await open('/identity-provider/participants/zzz')
    expect(router.currentRoute.value.path).toBe('/identity-provider/participants')
  })
})

describe('leaving while an off-boarding runs (U3)', () => {
  it('asks first, and stays when the user says no', async () => {
    const router = await open('/identity-provider/participants')
    const confirm = vi.spyOn(window, 'confirm').mockReturnValue(false)
    running.value = true
    await router.push('/identity-provider/participants/a')
    expect(confirm).toHaveBeenCalledWith(t('offb.running.leaveWarning'))
    expect(router.currentRoute.value.path).toBe('/identity-provider/participants')
    confirm.mockReturnValue(true)
    await router.push('/identity-provider/participants/a')
    expect(router.currentRoute.value.path).toBe('/identity-provider/participants/a')
    confirm.mockRestore()
  })
  it('asks before the page is reloaded or closed only while running', async () => {
    const { onBeforeUnload } = await import('../src/guard')
    const ev = new Event('beforeunload', { cancelable: true }) as BeforeUnloadEvent
    onBeforeUnload(ev)
    expect(ev.defaultPrevented).toBe(false)
    running.value = true
    onBeforeUnload(ev)
    expect(ev.defaultPrevented).toBe(true)
  })
})

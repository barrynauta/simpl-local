import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount, type VueWrapper } from '@vue/test-utils'
import { createMemoryHistory } from 'vue-router'
import App from '../src/App.vue'
import ActionButton from '../src/components/ActionButton.vue'
import { leaveGuard, makeRouter } from '../src/router'
import { t } from '../src/lib/texts'
import { uiState } from '../src/lib/state'
import { axeViolations, calls, json, login, mockFetch, participant, PID } from './helpers'

let wrapper: VueWrapper | null = null
afterEach(() => {
  wrapper?.unmount()
  wrapper = null
  vi.unstubAllGlobals()
})
beforeEach(() => {
  uiState.running = false
  uiState.goneIds.clear()
})

const rows = [
  participant({ id: 'p-authority', organization: 'Example Governance Authority', isAuthority: true }),
  participant({ id: 'p-active', organization: 'ACME Corp' }),
  participant({ id: 'p-offboarding', organization: 'Globex Data BV', status: 'OFFBOARDING', credential: { credentialId: 'c2', status: 'SUSPENDED' } }),
  participant({ id: 'p-offboarded', organization: 'Initech Analytics', status: 'OFFBOARDED' }),
  participant({ id: 'p-noflag', organization: 'Umbrella Health', isAuthority: undefined }),
]

async function open(path: string) {
  const router = makeRouter(createMemoryHistory())
  await router.push(path)
  await router.isReady()
  wrapper = mount(App, { global: { plugins: [router] }, attachTo: document.body })
  await flushPromises()
  await flushPromises()
  return { w: wrapper, router }
}

function buttonsOf(w: VueWrapper, rowId: string) {
  return w.find(`[data-participant-id="${rowId}"]`).findAll('button').map((b) => b.text())
}

describe('SC1 participant list', () => {
  it('drops an unknown status from the address before the call and shows the note (OFFB-20 AC11)', async () => {
    login()
    mockFetch(() => json({ items: [rows[3]], total: 1 }))
    const { w, router } = await open('/identity-provider/participants?statuses=OFFBOARDED&statuses=SUSPENDED')
    const listCalls = calls.filter((c) => c.url.startsWith('/tier1/v2/participants?'))
    expect(listCalls.every((c) => !c.url.includes('SUSPENDED'))).toBe(true)
    expect(listCalls[listCalls.length - 1].url).toBe('/tier1/v2/participants?page=0&pageSize=10&statuses=OFFBOARDED')
    expect(w.find('[data-invalid-dropped]').text()).toBe(t('participants.filter.invalidDropped'))
    expect(router.currentRoute.value.query.statuses).toEqual(['OFFBOARDED'])
    expect(w.text()).toContain(t('participants.list.countOne'))
  })

  it('shows the operator actions by status and isAuthority, and passes axe', async () => {
    login()
    mockFetch(() => json({ items: rows, total: 5 }))
    const { w } = await open('/identity-provider/participants')
    expect(buttonsOf(w, 'p-authority')).not.toContain(t('participants.action.offboard'))
    expect(buttonsOf(w, 'p-noflag')).not.toContain(t('participants.action.offboard'))
    expect(buttonsOf(w, 'p-active')).toEqual([t('participants.action.revoke'), t('participants.action.suspend'), t('participants.action.offboard')])
    expect(buttonsOf(w, 'p-offboarding')).toEqual([t('participants.action.revoke'), t('participants.action.reactivate'), t('participants.action.repeatOffboard')])
    expect(buttonsOf(w, 'p-offboarded')).toEqual([t('participants.action.revoke'), t('participants.action.suspend')])
    const offboard = w.find('[data-participant-id="p-active"]').findAll('button')[2]
    expect(offboard.attributes('aria-label')).toBe(t('participants.action.offboard.aria', { organization: 'ACME Corp' }))
    const reactivate = w.find('[data-participant-id="p-offboarding"]').findAll('button')[1]
    expect(reactivate.attributes('aria-disabled')).toBe('true')
    expect(w.find(`#${reactivate.attributes('aria-describedby')}`).text()).toBe(t('participants.action.disabled.offboarding'))
    expect(w.text()).toContain(t('participants.status.OFFBOARDING.note'))
    expect(w.find('[data-pager-status]').text()).toBe(t('participants.pager.status', { page: 1, pageCount: 1 }))
    const toggle = w.find('#status-filter-toggle')
    const labelText = (toggle.attributes('aria-labelledby') ?? '').split(' ').map((id) => document.getElementById(id)?.textContent?.trim()).join(' ')
    expect(labelText).toContain(toggle.text().replace(/\s*v$/, '').trim())
    expect(await axeViolations(w.element)).toEqual([])
  })

  it('opens the confirmation from Off-board without a call to the Offboarding service (OFFB-18 AC3)', async () => {
    login()
    mockFetch(() => json({ items: rows, total: 5 }))
    const { w } = await open('/identity-provider/participants')
    await w.find('[data-participant-id="p-active"]').findAll('button')[2].trigger('click')
    await flushPromises()
    expect(w.find('[role="dialog"]').text()).toContain(t('offb.confirm.title', { organization: 'ACME Corp' }))
    expect(calls.some((c) => c.url.startsWith('/v1/'))).toBe(false)
    expect(await axeViolations(w.element)).toEqual([])
  })

  it('gives a read-only user (NOTARY) the status column and filter without actions (U23)', async () => {
    login(['NOTARY'], 'notary-1', 'notary1')
    mockFetch(() => json({ items: rows, total: 5 }))
    const { w } = await open('/identity-provider/participants')
    expect(w.find('tbody').findAll('button')).toHaveLength(0)
    expect(w.text()).toContain(t('participants.status.OFFBOARDED'))
    expect(w.find('[data-user-line]').text()).toBe(t('app.user', { userName: 'notary1', role: 'NOTARY' }))
    expect(await axeViolations(w.element)).toEqual([])
  })

  it('keeps the page in the address, shows Page 2 of 3, and goes back to page 1 when the filter changes (OFFB-20 AC10)', async () => {
    login()
    mockFetch(() => json({ items: rows, total: 25 }))
    const { w, router } = await open('/identity-provider/participants?statuses=OFFBOARDING&statuses=OFFBOARDED&page=2')
    expect(calls[calls.length - 1].url).toBe('/tier1/v2/participants?page=1&pageSize=10&statuses=OFFBOARDING&statuses=OFFBOARDED')
    expect(w.find('[data-pager-status]').text()).toBe(t('participants.pager.status', { page: 2, pageCount: 3 }))
    await w.find('#status-filter-toggle').trigger('click')
    const active = w.findAll('#status-filter-options input').find((i) => (i.element as HTMLInputElement).value === 'ACTIVE')!
    await active.setValue(true)
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({ statuses: ['ACTIVE', 'OFFBOARDING', 'OFFBOARDED'] })
    await w.findAll('button').find((b) => b.text() === t('participants.filter.clear'))!.trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({})
  })

  it('shows the empty filtered state with Clear filter and no pager', async () => {
    login()
    mockFetch(() => json({ items: [], total: 0 }))
    const { w } = await open('/identity-provider/participants?statuses=OFFBOARDED')
    expect(w.text()).toContain(t('participants.list.emptyFiltered'))
    expect(w.find('[data-pager-status]').exists()).toBe(false)
  })

  it('shows the load error with Try again', async () => {
    login()
    mockFetch(() => json({}, 500))
    const { w } = await open('/identity-provider/participants')
    expect(w.text()).toContain(t('participants.list.error'))
    expect(w.text()).toContain(t('participants.list.retry'))
  })
})

describe('SC2 participant detail', () => {
  it('shows the pending forced request and Review instead of Off-board (OFFB-27 AC3)', async () => {
    login()
    mockFetch((method, url) => {
      if (url.includes('/forcedOffboardingRequests')) {
        return json({ items: [{ id: 'r1', participantId: PID, state: 'PENDING', reason: 'x'.repeat(30), basedOnOffboardingId: 'o1', requestedBy: 'operator-9', requestedAt: '2026-12-04T11:45:00Z', expiresAt: '2099-12-09T11:45:00Z' }] })
      }
      return json(participant())
    })
    const { w } = await open(`/identity-provider/participants/${PID}`)
    expect(w.text()).toContain(t('participants.status.forcedPending'))
    const labels = w.findAll('button').map((b) => b.text())
    expect(labels).toContain(t('participants.action.reviewForced'))
    expect(labels).not.toContain(t('participants.action.offboard'))
    expect(calls.some((c) => c.url.endsWith('/forcedOffboardingRequests?states=PENDING'))).toBe(true)
    expect(await axeViolations(w.element)).toEqual([])
  })

  it('an OFFBOARDING participant: Repeat off-boarding, Suspend, Re-activate and Renew disabled with the reason (OFFB-20 AC8)', async () => {
    login()
    mockFetch(() => json(participant({ status: 'OFFBOARDING', agents: [{ credentialId: 'c1', credentialStatus: 'SUSPENDED', tier2Fqdn: 'agent.example', registrationTimestamp: '2025-01-01T00:00:00Z' }] })))
    const { w } = await open(`/identity-provider/participants/${PID}`)
    expect(w.text()).toContain(t('participants.status.OFFBOARDING.detail'))
    const byLabel = (label: string) => w.findAll('button').find((b) => b.text() === label)!
    expect(byLabel(t('participants.action.repeatOffboard')).exists()).toBe(true)
    expect(byLabel(t('participants.action.revoke')).attributes('aria-disabled')).toBeUndefined()
    for (const key of ['participants.action.suspend', 'participants.action.reactivate', 'participants.action.renew']) {
      const button = byLabel(t(key))
      expect(button.attributes('aria-disabled')).toBe('true')
      expect(document.getElementById(button.attributes('aria-describedby')!)?.textContent?.trim()).toBe(t('participants.action.disabled.offboarding'))
    }
  })

  it('an OFFBOARDED participant has no off-boarding action and every credential action disabled (OFFB-20 AC9)', async () => {
    login()
    mockFetch(() => json(participant({ status: 'OFFBOARDED' })))
    const { w } = await open(`/identity-provider/participants/${PID}`)
    const labels = w.findAll('button').map((b) => b.text())
    expect(labels).not.toContain(t('participants.action.offboard'))
    expect(labels).not.toContain(t('participants.action.repeatOffboard'))
    expect(w.findAll('button[aria-disabled="true"]').length).toBe(4)
    expect(w.text()).toContain(t('participants.status.OFFBOARDED.detail'))
  })
})

describe('disabled actions show their reason on hover and keyboard focus (P2, D129)', () => {
  it('opens on focus and hover, closes on Escape and blur', async () => {
    wrapper = mount(ActionButton, { props: { label: 'Suspend', disabledReason: t('participants.action.disabled.offboarded') }, attachTo: document.body })
    const button = wrapper.find('button')
    const tip = wrapper.find('[role="tooltip"]')
    expect(tip.isVisible()).toBe(false)
    await button.trigger('focus')
    expect(tip.isVisible()).toBe(true)
    expect(tip.text()).toBe(t('participants.action.disabled.offboarded'))
    await button.trigger('keydown', { key: 'Escape' })
    expect(tip.isVisible()).toBe(false)
    await button.trigger('blur')
    await wrapper.trigger('mouseenter')
    expect(tip.isVisible()).toBe(true)
    await wrapper.trigger('mouseleave')
    expect(tip.isVisible()).toBe(false)
    await button.trigger('click')
    expect(tip.isVisible()).toBe(true)
    expect(wrapper.emitted('click')).toBeUndefined()
    expect(await axeViolations(wrapper.element)).toEqual([])
  })

  it('an enabled action emits click and has no tooltip', async () => {
    wrapper = mount(ActionButton, { props: { label: 'Revoke' } })
    await wrapper.find('button').trigger('click')
    expect(wrapper.emitted('click')).toHaveLength(1)
    expect(wrapper.find('[role="tooltip"]').exists()).toBe(false)
  })
})

describe('leave guard while an off-boarding runs (OFFB-18 AC10)', () => {
  it('asks with the leave warning only while running', () => {
    const ask = vi.fn(() => false)
    const guard = leaveGuard(ask)
    expect(guard()).toBe(true)
    uiState.running = true
    expect(guard()).toBe(false)
    expect(ask).toHaveBeenCalledWith(t('offb.running.leaveWarning'))
    uiState.running = false
  })
})

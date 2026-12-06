import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import PrimeVue from 'primevue/config'
import { createMemoryHistory } from 'vue-router'
import { makeRouter } from '../src/router'
import App from '../src/App.vue'
import { t } from '../src/texts'
import { app } from '../src/state'
import { calls, login, mockFetch, P, participant, problem, type Reply } from './helpers'

const REASON = 'Participant asked to leave the data space, case GA-2026-114.'
const row = (id: string, status: string, extra: Record<string, unknown> = {}) => ({
  ...participant,
  id,
  organization: `Org ${id.slice(-1)}`,
  status,
  credential: { credentialId: `cred-${id.slice(-1)}`, status: status === 'ACTIVE' ? 'VALID' : 'SUSPENDED' },
  ...extra,
})
const A = '00000000-0000-0000-0000-000000000001'
const B = '00000000-0000-0000-0000-000000000002'
const C = '00000000-0000-0000-0000-000000000003'
const D = '00000000-0000-0000-0000-000000000004'
const ROWS = [row(A, 'ACTIVE'), row(B, 'OFFBOARDING'), row(C, 'OFFBOARDED'), row(D, 'ACTIVE', { isAuthority: true })]

async function open(path: string, handler: (m: string, p: string, init: RequestInit) => Reply | Promise<Reply> | undefined) {
  mockFetch(handler)
  const router = makeRouter(createMemoryHistory())
  await router.push(path)
  await router.isReady()
  const w = mount(App, { attachTo: document.body, global: { plugins: [router, [PrimeVue, { unstyled: true }]] } })
  await flushPromises()
  return { w, router }
}
const tid = (w: { find: (s: string) => { exists(): boolean; text(): string; attributes(n?: string): unknown; trigger(e: string, o?: object): Promise<void> } }, id: string) => w.find(`[data-testid="${id}"]`)

const listHandler = (items = ROWS, total = items.length) => (m: string, p: string) => {
  if (m === 'GET' && p === '/tier1/v2/participants') return { status: 200, body: { items, total, page: 0, pageSize: 10 } }
  return undefined
}

beforeEach(() => {
  login()
  app.running = false
  document.body.innerHTML = ''
})
afterEach(() => vi.unstubAllGlobals())

describe('participant list SC1', () => {
  it('redirects / to the list and shows the header with user and role', async () => {
    const { w, router } = await open('/', listHandler())
    expect(router.currentRoute.value.path).toBe('/identity-provider/participants')
    expect(tid(w, 'app-user').text()).toBe(t('app.user', { userName: 'operator1', role: 'IATTR_M' }))
    expect(tid(w, 'app-title').text()).toBe(t('app.title'))
    expect(tid(w, 'list-count').text()).toBe(t('participants.list.count', { count: 4 }))
  })

  it('reads the filter from the address (both forms), sends page 0 and drops unknown values with a note', async () => {
    const { w } = await open('/identity-provider/participants?statuses=ACTIVE&statuses=SUSPENDED,OFFBOARDED&page=2', listHandler(ROWS, 25))
    const url = calls[0].url
    expect(url).toContain('page=1')
    expect(url).toContain('pageSize=10')
    expect(url).toContain('statuses=ACTIVE')
    expect(url).toContain('statuses=OFFBOARDED')
    expect(url).not.toContain('SUSPENDED')
    expect(tid(w, 'filter-dropped').text()).toBe(t('participants.filter.invalidDropped'))
    expect(tid(w, 'pager-status').text()).toBe(t('participants.pager.status', { page: 2, pageCount: 3 }))
    expect(tid(w, 'chip-ACTIVE').exists()).toBe(true)
    expect(tid(w, 'chip-remove-ACTIVE').attributes('aria-label')).toBe(t('participants.filter.chip.remove.aria', { status: 'Active' }))
  })

  it('an address with only unknown values loads unfiltered and says so', async () => {
    const { w } = await open('/identity-provider/participants?statuses=SUSPENDED', listHandler())
    expect(calls[0].url).not.toContain('statuses')
    expect(tid(w, 'filter-dropped').exists()).toBe(true)
  })

  it('choosing and clearing a status updates the address and returns to page 1', async () => {
    const { w, router } = await open('/identity-provider/participants?page=2', listHandler(ROWS, 25))
    await tid(w, 'filter-toggle').trigger('click')
    await tid(w, 'filter-option-OFFBOARDED').trigger('click')
    await flushPromises()
    await tid(w, 'filter-option-OFFBOARDING').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({ statuses: 'OFFBOARDED,OFFBOARDING' })
    expect(calls[calls.length - 1].url).toContain('page=0')
    await tid(w, 'filter-clear').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({})
    await tid(w, 'filter-toggle').trigger('click')
    await tid(w, 'filter-option-ACTIVE').trigger('click')
    await flushPromises()
    await tid(w, 'chip-remove-ACTIVE').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({})
  })

  it('pager moves with Next and Previous and is disabled at the ends', async () => {
    const { w, router } = await open('/identity-provider/participants', listHandler(ROWS, 25))
    expect(tid(w, 'pager-prev').attributes('disabled')).toBeDefined()
    await tid(w, 'pager-next').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query.page).toBe('2')
    expect(calls[calls.length - 1].url).toContain('page=1')
    await tid(w, 'pager-next').trigger('click')
    await flushPromises()
    expect(tid(w, 'pager-next').attributes('disabled')).toBeDefined()
    await tid(w, 'pager-prev').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query.page).toBe('2')
  })

  it('shows rows with the status column, the Not finished note and the offboarding actions per rule', async () => {
    const { w } = await open('/identity-provider/participants', listHandler())
    expect(tid(w, `participant-row-${A}`).text()).toContain(t('participants.status.ACTIVE'))
    expect(tid(w, `participant-row-${B}`).text()).toContain(t('participants.status.OFFBOARDING.note'))
    expect(tid(w, `participant-row-${C}`).text()).toContain(t('participants.status.OFFBOARDED'))
    expect(tid(w, `action-offboard-${A}`).attributes('aria-label')).toBe(t('participants.action.offboard.aria', { organization: 'Org 1' }))
    expect(tid(w, `action-offboard-${B}`).exists()).toBe(false)
    expect(tid(w, `action-repeat-${B}`).attributes('aria-label')).toBe(t('participants.action.repeatOffboard.aria', { organization: 'Org 2' }))
    expect(tid(w, `action-offboard-${C}`).exists()).toBe(false)
    expect(tid(w, `action-offboard-${D}`).exists()).toBe(false)
    expect(tid(w, `action-revoke-${A}`).exists()).toBe(true)
    expect(tid(w, `action-suspend-${A}`).exists()).toBe(true)
  })

  it('no Off-board without isAuthority in the answer', async () => {
    const noFlag = { ...row(A, 'ACTIVE') } as Record<string, unknown>
    delete noFlag.isAuthority
    const { w } = await open('/identity-provider/participants', listHandler([noFlag as never]))
    expect(tid(w, `action-offboard-${A}`).exists()).toBe(false)
  })

  it('read-only users see the status and no action at all (U23)', async () => {
    login(['NOTARY'], ['n-1', 'notary1'])
    const { w } = await open('/identity-provider/participants', listHandler())
    expect(tid(w, `participant-row-${A}`).text()).toContain('Active')
    expect(tid(w, `participant-row-${B}`).text()).toContain('Not finished')
    expect(tid(w, 'app-user').text()).toBe(t('app.user', { userName: 'notary1', role: 'NOTARY' }))
    expect(w.findAll('button[data-testid^="action-"]').length).toBe(0)
  })

  it('disabled actions show their reason on keyboard focus and on hover, and do nothing when activated', async () => {
    const { w } = await open('/identity-provider/participants', listHandler())
    const btn = w.find(`[data-testid="action-suspend-${B}"]`)
    const tip = w.find(`[data-testid="tooltip-action-suspend-${B}"]`)
    expect(btn.attributes('aria-disabled')).toBe('true')
    expect(btn.attributes('aria-describedby')).toBe(tip.attributes('id'))
    expect((tip.element as HTMLElement).style.display).toBe('none')
    await btn.trigger('focus')
    expect((tip.element as HTMLElement).style.display).not.toBe('none')
    expect(tip.text()).toBe(t('participants.action.disabled.offboarding'))
    await btn.trigger('keydown', { key: 'Escape' })
    expect((tip.element as HTMLElement).style.display).toBe('none')
    await w.find(`[data-testid="action-reactivate-${C}"]`).trigger('mouseenter')
    expect(w.find(`[data-testid="tooltip-action-reactivate-${C}"]`).text()).toBe(t('participants.action.disabled.offboarded'))
    expect(w.find(`[data-testid="action-revoke-${B}"]`).attributes('aria-disabled')).toBeUndefined()
    const before = calls.length
    await btn.trigger('click')
    expect(calls.length).toBe(before)
  })

  it('an enabled Suspend calls the published PATCH and reads the list again', async () => {
    const { w } = await open('/identity-provider/participants', (m, p) => {
      if (m === 'PATCH') return { status: 200, body: {} }
      return listHandler()(m, p)
    })
    await tid(w, `action-suspend-${A}`).trigger('click')
    await flushPromises()
    const patch = calls.find((c) => c.method === 'PATCH')!
    expect(patch.path).toBe('/tier1/v2/credentials/cred-1')
    expect(JSON.parse(patch.body!)).toMatchObject({ status: 'SUSPENDED' })
    expect(calls.filter((c) => c.method === 'GET').length).toBe(2)
  })

  it('shows the empty texts, the load error with retry and the loading text', async () => {
    let w = (await open('/identity-provider/participants', listHandler([], 0))).w
    expect(w.text()).toContain(t('participants.list.empty'))
    expect(tid(w, 'pager').exists()).toBe(false)
    w.unmount()
    w = (await open('/identity-provider/participants?statuses=OFFBOARDED', listHandler([], 0))).w
    expect(w.text()).toContain(t('participants.list.emptyFiltered'))
    await tid(w, 'filter-clear-empty').trigger('click')
    w.unmount()
    let fail = true
    w = (await open('/identity-provider/participants', (m, p) => (fail ? { status: 500, body: '' } : listHandler()(m, p)))).w
    expect(tid(w, 'list-error').text()).toContain(t('participants.list.error'))
    fail = false
    await tid(w, 'list-retry').trigger('click')
    await flushPromises()
    expect(tid(w, 'list-count').text()).toBe(t('participants.list.count', { count: 4 }))
    w.unmount()
    w = (await open('/identity-provider/participants', listHandler([ROWS[0]]))).w
    expect(tid(w, 'list-count').text()).toBe(t('participants.list.countOne'))
  })

  it('Off-board from the list: confirm, result, Close reads the list again and focuses the organisation link', async () => {
    const { w } = await open('/identity-provider/participants', (m, p) => {
      if (m === 'POST' && p === `/v1/participants/${A}/offboardings`)
        return { status: 201, body: { id: 'x1', participant: { id: A, status: 'OFFBOARDED' }, result: 'COMPLETED', checks: [], revokedCredentials: 1, failedRevocations: 0, disabledAccounts: 0, failedAccounts: 0, notification: 'SENT' } }
      return listHandler()(m, p)
    })
    await tid(w, `action-offboard-${A}`).trigger('click')
    expect(calls.filter((c) => c.method === 'POST').length).toBe(0)
    await tid(w, 'reason-input').setValue(REASON)
    await tid(w, 'submit').trigger('submit')
    await flushPromises()
    expect(tid(w, 'result-heading').text()).toBe(t('offb.result.completed.heading', { organization: 'Org 1' }))
    const gets = calls.filter((c) => c.method === 'GET').length
    await tid(w, 'close').trigger('click')
    await flushPromises()
    expect(calls.filter((c) => c.method === 'GET').length).toBe(gets + 1)
    expect(tid(w, 'dialog-offboard').exists()).toBe(false)
    expect(document.activeElement).toBe(w.find(`[data-testid="org-link-${A}"]`).element)
  })

  it('a 404 removes the row and focuses the list heading; Cancel keeps focus on the link', async () => {
    const { w } = await open('/identity-provider/participants', (m, p) => {
      if (m === 'POST') return problem('resourceNotFound', 404)
      if (m === 'GET' && p === '/tier1/v2/participants') return { status: 200, body: { items: calls.some((c) => c.method === 'POST') ? ROWS.slice(1) : ROWS, total: 4 } }
      return undefined
    })
    await tid(w, `action-offboard-${A}`).trigger('click')
    await tid(w, 'cancel').trigger('click')
    expect(document.activeElement).toBe(w.find(`[data-testid="org-link-${A}"]`).element)
    await tid(w, `action-offboard-${A}`).trigger('click')
    await tid(w, 'reason-input').setValue(REASON)
    await tid(w, 'submit').trigger('submit')
    await flushPromises()
    expect(tid(w, 'error-text').text()).toBe(t('offb.error.resourceNotFound'))
    await tid(w, 'close').trigger('click')
    await flushPromises()
    expect(w.find(`[data-testid="participant-row-${A}"]`).exists()).toBe(false)
    expect(document.activeElement).toBe(w.find('[data-testid="list-heading"]').element)
  })

  it('after a 401, Close leads to the Keycloak login', async () => {
    const loginFn = login()
    const { w } = await open('/identity-provider/participants', (m, p) => (m === 'POST' ? problem('authenticationRequired', 401) : listHandler()(m, p)))
    await tid(w, `action-offboard-${A}`).trigger('click')
    await tid(w, 'reason-input').setValue(REASON)
    await tid(w, 'submit').trigger('submit')
    await flushPromises()
    expect(tid(w, 'error-text').text()).toBe(t('offb.error.authenticationRequired'))
    await tid(w, 'close').trigger('click')
    await flushPromises()
    expect(loginFn).toHaveBeenCalledTimes(1)
  })

  it('holds in-app navigation while an off-boarding runs', async () => {
    let release: (r: Reply) => void = () => undefined
    const { w, router } = await open('/identity-provider/participants', (m, p) => (m === 'POST' ? new Promise<Reply>((r) => (release = r)) : listHandler()(m, p)))
    await tid(w, `action-offboard-${A}`).trigger('click')
    await tid(w, 'reason-input').setValue(REASON)
    await tid(w, 'submit').trigger('submit')
    await flushPromises()
    const confirm = vi.spyOn(window, 'confirm').mockReturnValue(false)
    await router.push(`/identity-provider/participants/${A}`)
    expect(confirm).toHaveBeenCalledWith(t('offb.running.leaveWarning'))
    expect(router.currentRoute.value.name).toBe('list')
    confirm.mockReturnValue(true)
    await router.push(`/identity-provider/participants/${B}`)
    expect(router.currentRoute.value.name).toBe('detail')
    release(problem('internalError', 500))
    await flushPromises()
    confirm.mockRestore()
    w.unmount()
  })
})

describe('participant detail SC2', () => {
  const detail = (over: Record<string, unknown> = {}, pendingList: unknown[] = []) => (m: string, p: string) => {
    if (m === 'GET' && p === `/tier1/v2/participants/${A}`) return { status: 200, body: { ...participant, ...over } }
    if (m === 'GET' && p === `/tier1/v2/participants/${A}/credentials`) return { status: 200, body: { items: [{ credentialId: 'cred-1', status: 'VALID', expiryDate: '2030-01-01T00:00:00Z' }], total: 1 } }
    if (m === 'GET' && p === `/v1/participants/${A}/forcedOffboardingRequests`) return { status: 200, body: { items: pendingList } }
    return undefined
  }
  const path = `/identity-provider/participants/${A}`

  it('shows the fields, status since and Off-board next to Revoke and Suspend for an Active participant', async () => {
    const { w } = await open(path, detail())
    expect(tid(w, 'detail-title').text()).toBe('Acme')
    expect(tid(w, 'field-email').text()).toBe('a@acme.eu')
    expect(tid(w, 'field-status-since').text()).not.toBe('')
    for (const id of ['action-revoke', 'action-suspend', 'action-offboard']) expect(tid(w, id).exists()).toBe(true)
    expect(calls.find((c) => c.url.includes('forcedOffboardingRequests'))!.url).toContain('states=PENDING')
  })

  it('Offboarding: explanation, Repeat off-boarding, Revoke available, the others disabled with their reason', async () => {
    const { w } = await open(path, detail({ status: 'OFFBOARDING' }))
    expect(tid(w, 'status-detail').text()).toBe(t('participants.status.OFFBOARDING.detail'))
    expect(tid(w, 'action-repeat').exists()).toBe(true)
    expect(tid(w, 'action-offboard').exists()).toBe(false)
    expect(tid(w, 'action-revoke').attributes('aria-disabled')).toBeUndefined()
    for (const id of ['suspend', 'reactivate', 'renew']) {
      expect(tid(w, `action-${id}`).attributes('aria-disabled')).toBe('true')
      expect(tid(w, `tooltip-action-${id}`).text()).toBe(t('participants.action.disabled.offboarding'))
    }
  })

  it('Offboarded: no off-boarding action and every credential action disabled with the offboarded reason', async () => {
    const { w } = await open(path, detail({ status: 'OFFBOARDED' }))
    expect(tid(w, 'status-detail').text()).toBe(t('participants.status.OFFBOARDED.detail'))
    expect(tid(w, 'action-offboard').exists()).toBe(false)
    expect(tid(w, 'action-repeat').exists()).toBe(false)
    for (const id of ['revoke', 'suspend', 'reactivate', 'renew']) expect(tid(w, `tooltip-action-${id}`).text()).toBe(t('participants.action.disabled.offboarded'))
  })

  it('the governance authority and read-only users get no Off-board', async () => {
    let r = await open(path, detail({ isAuthority: true }))
    expect(tid(r.w, 'action-offboard').exists()).toBe(false)
    r.w.unmount()
    login(['NOTARY'], ['n-1', 'notary1'])
    r = await open(path, detail({ status: 'OFFBOARDING' }))
    expect(tid(r.w, 'field-status').text()).toContain('Offboarding')
    expect(r.w.findAll('button[data-testid^="action-"]').length).toBe(0)
    expect(calls.some((c) => c.url.includes('forcedOffboardingRequests'))).toBe(false)
  })

  it('a pending forced request shows the marker and Review instead of Off-board; another operator can open it', async () => {
    const req = { id: 'r1', participantId: A, state: 'PENDING', reason: 'Their agent is gone for good, ticket 12.', basedOnOffboardingId: 'o1', requestedBy: 'anna', requestedAt: '2026-12-01T10:00:00Z', expiresAt: '2026-12-04T10:00:00Z' }
    const { w } = await open(path, (m, p) => {
      if (p === `/v1/participants/${A}/offboardings/o1`) return { status: 200, body: { checks: [{ check: 'ACTIVE_CONTRACTS', outcome: 'NOT_POSSIBLE' }] } }
      return detail({}, [req])(m, p)
    })
    expect(tid(w, 'forced-pending').text()).toBe(t('participants.status.forcedPending'))
    expect(tid(w, 'action-offboard').exists()).toBe(false)
    expect(tid(w, 'action-review-forced').attributes('aria-label')).toBe(t('participants.action.reviewForced.aria', { organization: 'Acme' }))
    await tid(w, 'action-review-forced').trigger('click')
    await flushPromises()
    expect(tid(w, 'dialog-forced').exists()).toBe(true)
    expect(tid(w, 'confirm-forced').exists()).toBe(true)
    expect(tid(w, 'check-ACTIVE_CONTRACTS').exists()).toBe(true)
    await tid(w, 'close').trigger('click')
    await flushPromises()
    expect(document.activeElement).toBe(w.find('[data-testid="status-heading"]').element)
  })

  it('goes back to the list with the filter, and a 404 on a participant goes back too', async () => {
    const { w, router } = await open(`${path}?statuses=ACTIVE&page=2`, detail())
    await tid(w, 'back').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.name).toBe('list')
    expect(router.currentRoute.value.query.statuses).toBe('ACTIVE')
    const r2 = await open(path, (m, p) => (p === `/tier1/v2/participants/${A}` ? problem('resourceNotFound', 404) : listHandler()(m, p)))
    expect(r2.router.currentRoute.value.name).toBe('list')
  })

  it('a participant that cannot be read shows the error and retry', async () => {
    const { w } = await open(path, () => ({ status: 500, body: '' }))
    expect(tid(w, 'detail-error').exists()).toBe(true)
    await tid(w, 'detail-retry').trigger('click')
  })

  it('Off-board from the detail page, 404 on the dialog goes back to the list', async () => {
    const { w, router } = await open(path, (m, p) => (m === 'POST' ? problem('resourceNotFound', 404) : p === `/tier1/v2/participants/${A}` && calls.some((c) => c.method === 'POST') ? problem('resourceNotFound', 404) : detail()(m, p)))
    await tid(w, 'action-offboard').trigger('click')
    await tid(w, 'reason-input').setValue(REASON)
    await tid(w, 'submit').trigger('submit')
    await flushPromises()
    await tid(w, 'close').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.name).toBe('list')
  })

  it('Revoke and Renew call the Identity Provider and read the page again', async () => {
    const { w } = await open(path, (m, p) => (m === 'PATCH' || (m === 'POST' && p.endsWith('/credentials')) ? { status: 200, body: {} } : detail()(m, p)))
    await tid(w, 'action-revoke').trigger('click')
    await flushPromises()
    expect(JSON.parse(calls.find((c) => c.method === 'PATCH')!.body!)).toMatchObject({ status: 'REVOKED' })
    await tid(w, 'action-suspend').trigger('click')
    await tid(w, 'action-renew').trigger('click')
    await flushPromises()
    expect(calls.some((c) => c.method === 'POST' && c.path.endsWith('/credentials'))).toBe(true)
  })
})

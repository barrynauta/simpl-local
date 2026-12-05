// Browser check of the Offboarding UI (E109): loads, operator1 logs in and off-boards a participant through the UI,
// notary1 (no IATTR_M) sees the read-only view, the status filter lives in the page address.
// Usage: node ui-check.mjs   (needs the stack up; UI_URL and STUBS_URL may be set)
import { chromium } from 'playwright-core'
import { randomUUID } from 'node:crypto'
import assert from 'node:assert/strict'

const UI = process.env.UI_URL ?? 'http://localhost:4733'
const STUBS = process.env.STUBS_URL ?? 'http://localhost:8480'
const fresh = '5a0e0000-' + randomUUID().slice(9)
const org = 'UI Check Org ' + fresh.slice(-4)
let mappingId

async function addFreshParticipant() {
  const base = await (await fetch(STUBS + '/idp/tier1/v2/participants')).json()
  const p = { ...base.items[0], id: fresh, organization: org, status: 'ACTIVE', isAuthority: false,
    credential: { credentialId: 'cred-' + fresh, status: 'VALID' } }
  const items = [p, ...base.items]
  const res = await fetch(STUBS + '/__admin/mappings', { method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ priority: 1, request: { method: 'GET', urlPath: '/idp/tier1/v2/participants', queryParameters: { statuses: { absent: true } } },
      response: { status: 200, headers: { 'Content-Type': 'application/json' }, jsonBody: { page: 0, pageSize: 100, total: items.length, items } } }) })
  mappingId = (await res.json()).id
}

async function login(page, user) {
  await page.goto(UI + '/identity-provider/participants')
  await page.waitForURL(/realms\/simpl/)
  await page.fill('#username', user)
  await page.fill('#password', user + '-pw')
  await page.click('#kc-login')
  await page.waitForURL(UI + '/identity-provider/participants')
  await page.getByRole('heading', { name: 'Participants', level: 1 }).waitFor()
  await page.getByRole('table').waitFor()
}

const results = []
const check = (name, fn) => fn().then(() => results.push('PASS ' + name), (e) => { results.push('FAIL ' + name + ': ' + e.message); })

const browser = await chromium.launch()
try {
  await addFreshParticipant()

  await check('UI loads (index, title, config)', async () => {
    const r = await fetch(UI + '/')
    assert.equal(r.status, 200)
    assert.match(await r.text(), /<div id="app">/)
  })

  const op = await (await browser.newContext()).newPage()
  await check('operator1 logs in and sees the list with actions', async () => {
    await login(op, 'operator1')
    await op.getByText('operator1 (IATTR_M)').waitFor()
    for (const col of ['Organisation', 'Participant id', 'Created on', 'Status', 'Actions']) await op.getByRole('columnheader', { name: col }).waitFor()
    await op.getByRole('button', { name: 'Off-board ' + org }).waitFor()
    assert.equal(await op.getByRole('button', { name: 'Off-board Demo Governance Authority' }).count(), 0, 'no Off-board for the authority')
    await op.getByRole('button', { name: 'Repeat the off-boarding of Demo Offboarding Org' }).waitFor()
    const row = op.locator('tr[data-participant-id="5a0e0000-0000-4000-8000-000000000003"]')
    assert.equal(await row.getByRole('button', { name: 'Revoke' }).getAttribute('aria-disabled'), 'true')
  })

  await check('operator1 off-boards a participant through D1', async () => {
    await op.getByRole('button', { name: 'Off-board ' + org }).click()
    const dlg = op.getByRole('dialog')
    await dlg.getByText('Off-board ' + org + '?').waitFor()
    await op.waitForFunction(() => document.activeElement?.id === 'd-cancel', null, { timeout: 3000 })
    const submit = dlg.getByRole('button', { name: 'Off-board', exact: true })
    assert.ok(await submit.isDisabled(), 'submit disabled before a valid reason')
    await dlg.getByLabel('Reason or case reference (required)').fill('Case 2026-UI-check: participant asked to leave.')
    await submit.click()
    await dlg.getByRole('heading', { name: org + ' is offboarded' }).waitFor({ timeout: 80_000 })
    await dlg.getByText('Status now: Offboarded').waitFor()
    await dlg.getByText(/Attempt reference: /).waitFor()
    await dlg.getByRole('button', { name: 'Close' }).click()
    await dlg.waitFor({ state: 'detached' })
    await op.getByRole('link', { name: org }).waitFor()
  })

  await check('operator1 detail: action rules by status (AD-06, U8) and Escape cancels D1', async () => {
    await op.goto(UI + '/identity-provider/participants/5a0e0000-0000-4000-8000-000000000002')
    await op.getByRole('heading', { name: 'Demo Offboarding Org', level: 1 }).waitFor()
    const main = op.locator('main')
    assert.equal(await main.getByRole('button', { name: 'Revoke', exact: true }).getAttribute('aria-disabled'), null)
    assert.equal(await main.getByRole('button', { name: 'Suspend', exact: true }).getAttribute('aria-disabled'), 'true')
    assert.equal(await main.getByRole('button', { name: 'Renew', exact: true }).first().getAttribute('aria-disabled'), 'true')
    await main.getByText('Not available while the off-boarding is not finished.').first().waitFor({ state: 'attached' })
    await op.getByRole('button', { name: 'Repeat the off-boarding of Demo Offboarding Org' }).click()
    await op.getByRole('dialog').getByText('Repeat the off-boarding of Demo Offboarding Org?').waitFor()
    await op.waitForFunction(() => document.activeElement?.id === 'd-cancel', null, { timeout: 3000 })
    await op.keyboard.press('Escape')
    await op.getByRole('dialog').waitFor({ state: 'detached' })
    await op.goto(UI + '/identity-provider/participants/5a0e0000-0000-4000-8000-000000000004')
    await op.getByRole('heading', { name: 'Demo Governance Authority', level: 1 }).waitFor()
    assert.equal(await op.getByRole('button', { name: /Off-board/ }).count(), 0, 'no Off-board for the authority')
  })

  await check('status filter kept in the page address; unknown value dropped', async () => {
    await op.goto(UI + '/identity-provider/participants?status=OFFBOARDED&status=BOGUS')
    await op.getByText('A status in the page address was not known and has been ignored.').waitFor()
    await op.getByText('1 participant', { exact: true }).waitFor()
    await op.getByRole('button', { name: 'Remove filter Offboarded' }).waitFor()
    assert.match(op.url(), /status=OFFBOARDED/)
    assert.doesNotMatch(op.url(), /BOGUS/)
  })

  const ro = await (await browser.newContext()).newPage()
  await check('notary1 (no IATTR_M) sees the read-only view', async () => {
    await login(ro, 'notary1')
    await ro.getByRole('columnheader', { name: 'Status' }).waitFor()
    await ro.getByLabel('Filter participants by status').waitFor()
    assert.equal(await ro.getByRole('table').getByRole('button').count(), 0, 'no actions in the list')
    await ro.getByRole('link', { name: 'Demo Offboarding Org' }).click()
    await ro.getByRole('heading', { name: 'Demo Offboarding Org', level: 1 }).waitFor()
    await ro.getByText('Not finished', { exact: true }).waitFor()
    assert.equal(await ro.locator('main').getByRole('button').count(), 0, 'no actions on the detail page')
  })
} finally {
  if (mappingId) await fetch(STUBS + '/__admin/mappings/' + mappingId, { method: 'DELETE' })
  await browser.close()
}
console.log(results.join('\n'))
process.exit(results.some((r) => r.startsWith('FAIL')) ? 1 : 0)

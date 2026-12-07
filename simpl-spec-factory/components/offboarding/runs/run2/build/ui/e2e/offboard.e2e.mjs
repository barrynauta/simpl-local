// End-to-end check of the UI against the running stack: operator1 logs in (PKCE), finds a fresh smoke participant
// in the list, off-boards it through D1 and sees the completed result; notary1 sees the status but no action.
// Usage: node e2e/offboard.e2e.mjs   (stack running; UI 4733, stubs 8480)
import { chromium } from 'playwright'
import { readFileSync } from 'node:fs'
import { randomUUID } from 'node:crypto'

const UI = process.env.UI_URL ?? 'http://localhost:4733'
const STUBS = process.env.STUBS_URL ?? 'http://localhost:8480'
const texts = JSON.parse(readFileSync(new URL('../public/texts.json', import.meta.url), 'utf8'))
const id = `5a0e0000-${randomUUID().slice(9)}`
const org = `E2E Org ${id.slice(9, 13)}`

async function stub(mapping) {
  const res = await fetch(`${STUBS}/__admin/mappings`, { method: 'POST', body: JSON.stringify(mapping) })
  if (!res.ok) throw new Error(`stub ${res.status}`)
  return (await res.json()).id
}

const listId = await stub({
  priority: 1,
  request: { method: 'GET', urlPath: '/idp/tier1/v2/participants' },
  response: { status: 200, headers: { 'Content-Type': 'application/json' }, transformers: ['response-template'],
    body: JSON.stringify({ page: 0, pageSize: 10, total: 1, items: [{ id, organization: org, tierOnePublicKey: 'k',
      creationTimestamp: '2026-01-05T09:00:00Z', updateTimestamp: '2026-01-05T09:00:00Z', isAuthority: false,
      status: 'ACTIVE', statusChangeTimestamp: '2026-01-05T09:00:00Z', participantRoles: ['PROVIDER', 'CONSUMER'],
      agents: [], credential: { credentialId: 'zQm', status: 'VALID' } }] }) },
})
const results = []
const check = (name, ok) => { results.push([name, ok]); console.log(`${ok ? 'PASS' : 'FAIL'} ${name}`) }

const browser = await chromium.launch()
try {
  async function loginAs(user) {
    const page = await (await browser.newContext()).newPage()
    await page.goto(`${UI}/identity-provider/participants`)
    await page.fill('#username', user)
    await page.fill('#password', `${user}-pw`)
    await page.click('#kc-login')
    await page.waitForSelector(`tr[data-participant-id="${id}"]`, { timeout: 20000 })
    return page
  }

  const notary = await loginAs('notary1')
  const row = notary.locator(`tr[data-participant-id="${id}"]`)
  check('notary1 sees the status column', (await row.locator('[data-testid=status-cell]').innerText()).includes(texts['participants.status.ACTIVE']))
  check('notary1 gets no off-board action', (await row.locator('[data-action=offboard]').count()) === 0)

  const op = await loginAs('operator1')
  await op.locator(`tr[data-participant-id="${id}"] [data-action=offboard]`).click()
  const dialog = op.locator('[data-testid=offboard-dialog]')
  check('D1 confirmation opens', (await dialog.getAttribute('data-state')) === 'confirm')
  const submit = dialog.getByRole('button', { name: texts['offb.confirm.submit'], exact: true })
  check('Off-board disabled without reason', await submit.isDisabled())
  await dialog.locator('textarea').fill('End-to-end check of the off-boarding dialog')
  await submit.click()
  const heading = dialog.locator('[data-testid=result-heading]')
  await heading.waitFor({ timeout: 80000 })
  check('completed heading shown', (await heading.innerText()).trim() === texts['offb.result.completed.heading'].replace('{organization}', org))
  check('status now Offboarded', (await dialog.locator('[data-testid=status-now]').innerText()).includes(texts['participants.status.OFFBOARDED']))
} finally {
  await browser.close()
  await fetch(`${STUBS}/__admin/mappings/${listId}`, { method: 'DELETE' })
}
process.exit(results.every(([, ok]) => ok) ? 0 : 1)

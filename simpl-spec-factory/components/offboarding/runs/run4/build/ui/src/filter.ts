export const STATUSES = ['ACTIVE', 'OFFBOARDING', 'OFFBOARDED'] as const

export type QueryValue = string | null | (string | null)[] | undefined

/** Accepts statuses=A&statuses=B and statuses=A,B. Unknown values are dropped. */
export function parseStatuses(q: QueryValue): { valid: string[]; dropped: boolean } {
  const raw = (Array.isArray(q) ? q : [q]).filter((x): x is string => typeof x === 'string')
  const parts = raw.flatMap((s) => s.split(',')).map((s) => s.trim()).filter((s) => s !== '')
  const valid: string[] = []
  let dropped = false
  for (const p of parts) {
    if ((STATUSES as readonly string[]).includes(p)) {
      if (!valid.includes(p)) valid.push(p)
    } else dropped = true
  }
  return { valid, dropped }
}

export function parsePage(q: QueryValue): number {
  const s = Array.isArray(q) ? q[0] : q
  const n = Number.parseInt(s ?? '1', 10)
  return Number.isFinite(n) && n >= 1 ? n : 1
}

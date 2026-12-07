import texts from './texts.json'

const all = texts as Record<string, string>

/** The text of a key from specs/ux/texts.json, with {placeholders} filled. */
export function t(key: string, params: Record<string, string | number | undefined> = {}): string {
  const s = all[key]
  if (s === undefined) return key
  return s.replace(/\{(\w+)\}/g, (m, k: string) => (params[k] !== undefined ? String(params[k]) : m))
}

export const STATUSES = ['ACTIVE', 'OFFBOARDING', 'OFFBOARDED'] as const
export type Status = (typeof STATUSES)[number]

/** Date and time in the user's time zone (U16). */
export function dateTime(v?: string): string {
  if (!v) return ''
  const d = new Date(v)
  return isNaN(d.getTime()) ? v : new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'short' }).format(d)
}

export function dateOnly(v?: string): string {
  if (!v) return ''
  const d = new Date(v)
  return isNaN(d.getTime()) ? v : new Intl.DateTimeFormat(undefined, { dateStyle: 'medium' }).format(d)
}

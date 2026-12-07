import texts from './texts.json'

const catalogue = texts as Record<string, string>

/** Look up a text of the catalogue by key and fill its {placeholders}. */
export function t(key: string, params: Record<string, string | number | undefined> = {}): string {
  const s = catalogue[key]
  if (s === undefined) return key
  return s.replace(/\{(\w+)\}/g, (m, k: string) => (params[k] !== undefined ? String(params[k]) : m))
}

export function hasText(key: string): boolean {
  return catalogue[key] !== undefined
}

export function fmtDate(iso?: string): string {
  if (!iso) return ''
  const d = new Date(iso)
  if (Number.isNaN(d.getTime())) return iso
  return d.toLocaleString('en-GB', { dateStyle: 'medium', timeStyle: 'short' })
}

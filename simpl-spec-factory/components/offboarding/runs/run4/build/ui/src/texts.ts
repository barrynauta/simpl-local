import catalogue from './texts.json'

const texts = catalogue as Record<string, string>

export function t(key: string, params: Record<string, string | number | undefined> = {}): string {
  const raw = texts[key]
  if (raw === undefined) return key
  return raw.replace(/\{(\w+)\}/g, (m, name: string) => {
    const v = params[name]
    return v === undefined ? m : String(v)
  })
}

import catalogue from '../texts.json'
import extra from '../texts.extra.json'

// All wording comes from the decided catalogue (specs/ux/texts.json). texts.extra.json holds only the
// few texts the catalogue marks as existing but does not list (Renew, detail loading and error).
const all: Record<string, string> = { ...(extra as Record<string, string>), ...(catalogue as Record<string, string>) }

export type TextParams = Record<string, string | number | undefined | null>

export function hasText(key: string): boolean {
  return Object.prototype.hasOwnProperty.call(all, key)
}

export function t(key: string, params?: TextParams): string {
  const template = all[key]
  if (template === undefined) {
    console.warn(`missing text key ${key}`)
    return key
  }
  return template.replace(/\{(\w+)\}/g, (match, name: string) => {
    const value = params?.[name]
    return value === undefined || value === null ? match : String(value)
  })
}

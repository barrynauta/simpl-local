/** Texts come from texts.json (step 5 catalogue); placeholders are {name}. */
export type Texts = Record<string, unknown>

let texts: Texts = {}

export function setTexts(value: Texts): void {
  texts = value
}

export async function loadTexts(): Promise<void> {
  const res = await fetch('/texts.json', { cache: 'no-store' })
  setTexts(await res.json())
}

function lookup(key: string): string | undefined {
  if (typeof texts[key] === 'string') return texts[key] as string
  let node: unknown = texts
  for (const part of key.split('.')) {
    if (node && typeof node === 'object' && part in (node as Record<string, unknown>)) {
      node = (node as Record<string, unknown>)[part]
    } else {
      return undefined
    }
  }
  if (typeof node === 'string') return node
  if (node && typeof node === 'object' && typeof (node as Record<string, unknown>)['_'] === 'string') {
    return (node as Record<string, string>)['_']
  }
  return undefined
}

export function t(key: string, values: Record<string, string | number | undefined | null> = {}): string {
  const template = lookup(key)
  if (template === undefined) return key
  return template.replace(/\{(\w+)\}/g, (all, name: string) =>
    values[name] === undefined || values[name] === null ? all : String(values[name]))
}

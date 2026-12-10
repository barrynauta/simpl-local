import texts from './texts.json';

const catalogue = texts as Record<string, string>;

export type TextParams = Record<string, string | number | undefined | null>;

/** Returns the decided text for a key of specs/ux/texts.json with its {placeholders} filled. */
export function t(key: string, params: TextParams = {}): string {
  const raw = catalogue[key];
  if (raw === undefined) {
    return key;
  }
  return raw.replace(/\{(\w+)\}/g, (whole, name: string) => {
    const value = params[name];
    return value === undefined || value === null ? whole : String(value);
  });
}

export function hasText(key: string): boolean {
  return key in catalogue;
}

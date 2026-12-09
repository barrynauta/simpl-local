import texts from './texts.json';

const catalogue = texts as Record<string, string>;

/** Text by key from texts.json, with {placeholders} filled. A missing key shows the key. */
export function t(key: string, params: Record<string, string | number | undefined | null> = {}): string {
  const raw = catalogue[key];
  if (raw === undefined) {
    return key;
  }
  return raw.replace(/\{(\w+)\}/g, (_m, name: string) => {
    const v = params[name];
    return v === undefined || v === null ? '' : String(v);
  });
}

export function formatDateTime(iso: string | undefined | null): string {
  if (!iso) {
    return '';
  }
  const d = new Date(iso);
  if (isNaN(d.getTime())) {
    return iso;
  }
  return new Intl.DateTimeFormat('en-GB', { dateStyle: 'medium', timeStyle: 'short' }).format(d);
}

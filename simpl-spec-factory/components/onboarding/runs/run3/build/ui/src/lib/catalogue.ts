import { config } from './config';
import { accessToken } from './auth';

/**
 * The data space identity attribute catalogue (open point OP-12). It lives in the Security Attributes Provider; the
 * runtime config names a URL for it. Null when no URL is configured or it cannot be read: the pages then fall back to a
 * free text code and rely on the 400 of decision D73.
 */
export async function loadCatalogue(): Promise<string[] | null> {
  if (!config.identityAttributesUrl) return null;
  try {
    const token = await accessToken();
    const res = await fetch(config.identityAttributesUrl, {
      headers: token
        ? { Accept: 'application/json', Authorization: 'Bearer ' + token }
        : { Accept: 'application/json' },
    });
    if (!res.ok) return null;
    const data: unknown = await res.json();
    const list = Array.isArray(data)
      ? data
      : data && typeof data === 'object'
        ? ((data as Record<string, unknown>).content ?? (data as Record<string, unknown>).items ?? [])
        : [];
    if (!Array.isArray(list)) return null;
    const codes = list
      .map((x: unknown) =>
        typeof x === 'string' ? x : x && typeof x === 'object' ? (x as { code?: unknown }).code : null,
      )
      .filter((x): x is string => typeof x === 'string' && x.length > 0);
    return codes;
  } catch {
    return null;
  }
}

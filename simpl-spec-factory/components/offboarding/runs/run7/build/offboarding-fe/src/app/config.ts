import { InjectionToken } from '@angular/core';
import { AppConfig } from './models';

export const APP_CONFIG = new InjectionToken<AppConfig>('APP_CONFIG');

/** The time the UI waits for the off-boarding call (U4); a token so tests can shorten it. */
export const UI_TIMEOUT_MS = new InjectionToken<number>('UI_TIMEOUT_MS', { providedIn: 'root', factory: () => 75_000 });
/** The time the UI waits for the participant read after an error. */
export const REREAD_TIMEOUT_MS = new InjectionToken<number>('REREAD_TIMEOUT_MS', {
  providedIn: 'root',
  factory: () => 15_000,
});

export const DEFAULT_CONFIG: AppConfig = {
  issuer: 'http://localhost:8483',
  realm: 'simpl',
  clientId: 'offboarding-ui',
  apiBase: '/v1',
  idpBase: '/tier1/v2',
};

/** Merges a config.json (the key 'url' is accepted for 'issuer') over the defaults; trailing slashes are removed. */
export function normaliseConfig(raw: Record<string, any> | null | undefined): AppConfig {
  const merged: AppConfig = { ...DEFAULT_CONFIG };
  const source = raw ?? {};
  const issuer = source['issuer'] ?? source['url'];
  if (typeof issuer === 'string' && issuer) merged.issuer = issuer;
  for (const key of ['realm', 'clientId', 'apiBase', 'idpBase'] as const) {
    if (typeof source[key] === 'string' && source[key]) merged[key] = source[key];
  }
  merged.issuer = merged.issuer.replace(/\/+$/, '');
  merged.apiBase = merged.apiBase.replace(/\/+$/, '');
  merged.idpBase = merged.idpBase.replace(/\/+$/, '');
  return merged;
}

export async function loadConfig(fetcher: typeof fetch = fetch): Promise<AppConfig> {
  try {
    const response = await fetcher('/config.json', { cache: 'no-store' });
    if (response.ok) {
      return normaliseConfig(await response.json());
    }
  } catch {
    // fall through to the defaults
  }
  return { ...DEFAULT_CONFIG };
}

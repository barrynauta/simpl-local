import { InjectionToken } from '@angular/core';

/** Runtime configuration, read from /config.json at start (written by the container entrypoint). */
export interface AppConfig {
  keycloakUrl: string;
  realm: string;
  clientId: string;
  apiBase: string;
  idpBase: string;
}

export const DEFAULT_CONFIG: AppConfig = {
  keycloakUrl: 'http://localhost:8483',
  realm: 'simpl',
  clientId: 'offboarding-ui',
  apiBase: '/v1',
  idpBase: '/tier1/v2',
};

export const APP_CONFIG = new InjectionToken<AppConfig>('APP_CONFIG');

/** Time the UI waits for an off-boarding answer (U4): 75 seconds. */
export const OFFBOARDING_TIMEOUT_MS = new InjectionToken<number>('OFFBOARDING_TIMEOUT_MS', {
  factory: () => 75000,
});

export async function loadConfig(fetcher: typeof fetch = fetch): Promise<AppConfig> {
  try {
    const answer = await fetcher('/config.json', { cache: 'no-store' });
    if (!answer.ok) {
      return DEFAULT_CONFIG;
    }
    const read = (await answer.json()) as Partial<AppConfig>;
    const merged = { ...DEFAULT_CONFIG };
    for (const key of Object.keys(DEFAULT_CONFIG) as (keyof AppConfig)[]) {
      const value = read[key];
      if (typeof value === 'string' && value.trim() !== '') {
        merged[key] = value.trim();
      }
    }
    return merged;
  } catch {
    return DEFAULT_CONFIG;
  }
}

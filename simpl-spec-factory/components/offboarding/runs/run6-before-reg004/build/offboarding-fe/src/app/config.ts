import { AppConfig } from './models';

export const DEFAULT_CONFIG: AppConfig = {
  keycloakUrl: 'http://localhost:8483',
  realm: 'simpl',
  clientId: 'offboarding-ui',
  apiBase: '/v1',
  idpBase: '/tier1/v2',
};

let current: AppConfig = DEFAULT_CONFIG;

export function setConfig(c: AppConfig): void {
  current = c;
}

export function getConfig(): AppConfig {
  return current;
}

/** Reads /config.json at start. */
export async function loadConfig(url = '/config.json'): Promise<AppConfig> {
  const res = await fetch(url, { cache: 'no-store' });
  if (!res.ok) {
    throw new Error('config.json: ' + res.status);
  }
  const c = { ...DEFAULT_CONFIG, ...(await res.json()) } as AppConfig;
  setConfig(c);
  return c;
}

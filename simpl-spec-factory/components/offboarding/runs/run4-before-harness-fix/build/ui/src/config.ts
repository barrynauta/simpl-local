export interface AppConfig {
  keycloakUrl: string
  realm: string
  clientId: string
  apiBase: string
  idpBase: string
}

export const defaultConfig: AppConfig = {
  keycloakUrl: 'http://localhost:8483',
  realm: 'simpl',
  clientId: 'offboarding-ui',
  apiBase: '/v1',
  idpBase: '/tier1/v2',
}

let current: AppConfig = { ...defaultConfig }

export function getConfig(): AppConfig {
  return current
}

export function setConfig(c: Partial<AppConfig>): void {
  current = { ...defaultConfig, ...c }
}

export async function loadConfig(fetchFn: typeof fetch = fetch): Promise<AppConfig> {
  try {
    const res = await fetchFn('/config.json', { cache: 'no-store' })
    if (res.ok) setConfig((await res.json()) as Partial<AppConfig>)
  } catch {
    setConfig({})
  }
  return current
}

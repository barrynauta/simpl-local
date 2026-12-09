export interface UiConfig {
  issuer: string
  clientId: string
  apiBase: string
  idpBase: string
}

export const DEFAULT_CONFIG: UiConfig = {
  issuer: 'http://localhost:8483/realms/simpl',
  clientId: 'offboarding-ui',
  apiBase: '/v1',
  idpBase: '/tier1/v2',
}

let current: UiConfig = { ...DEFAULT_CONFIG }

export function config(): UiConfig {
  return current
}

export function setConfig(value: Partial<UiConfig>): void {
  current = { ...DEFAULT_CONFIG, ...value }
}

/** Runtime configuration, written by the container at start from its environment (/config.json). */
export async function loadConfig(): Promise<UiConfig> {
  try {
    const answer = await fetch('/config.json', { cache: 'no-store' })
    if (answer.ok) setConfig((await answer.json()) as Partial<UiConfig>)
  } catch {
    // keep the defaults
  }
  return current
}

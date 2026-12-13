/** Runtime settings, served by nginx at /config.json from the container environment. */
export interface RuntimeConfig {
  keycloakUrl: string;
  keycloakRealm: string;
  keycloakClientId: string;
  apiBase: string;
  requestTimeoutMs: number;
}

export const DEFAULT_CONFIG: RuntimeConfig = {
  keycloakUrl: 'http://localhost:8293',
  keycloakRealm: 'simpl',
  keycloakClientId: 'schema-manager-ui',
  apiBase: '/v1',
  requestTimeoutMs: 30000,
};

let current: RuntimeConfig = { ...DEFAULT_CONFIG };

export function config(): RuntimeConfig {
  return current;
}

export function setConfig(partial: Partial<RuntimeConfig>): RuntimeConfig {
  current = { ...current, ...partial };
  return current;
}

/** Loads /config.json; missing or broken values fall back to the defaults. */
export async function loadConfig(fetchFn: typeof fetch = fetch): Promise<RuntimeConfig> {
  try {
    const response = await fetchFn('/config.json', { cache: 'no-store' });
    if (response.ok) {
      const body = (await response.json()) as Partial<RuntimeConfig>;
      const clean: Partial<RuntimeConfig> = {};
      for (const key of Object.keys(DEFAULT_CONFIG) as (keyof RuntimeConfig)[]) {
        const value = body[key];
        if (typeof value === typeof DEFAULT_CONFIG[key] && value !== '') {
          (clean as Record<string, unknown>)[key] = value;
        }
      }
      return setConfig(clean);
    }
  } catch {
    // keep the defaults
  }
  return setConfig({});
}

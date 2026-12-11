import { DEFAULT_CONFIG, loadConfig, normaliseConfig } from './config';

describe('runtime configuration', () => {
  it('has the decided defaults', () => {
    expect(normaliseConfig(null)).toEqual({
      issuer: 'http://localhost:8483',
      realm: 'simpl',
      clientId: 'offboarding-ui',
      apiBase: '/v1',
      idpBase: '/tier1/v2',
    });
  });
  it('accepts url for issuer and trims trailing slashes', () => {
    const c = normaliseConfig({
      url: 'https://kc.example/',
      apiBase: '/api/v1/',
      idpBase: '/idp/',
      realm: 'r',
      clientId: 'c',
    });
    expect(c).toEqual({ issuer: 'https://kc.example', realm: 'r', clientId: 'c', apiBase: '/api/v1', idpBase: '/idp' });
  });
  it('ignores values of the wrong type', () => {
    expect(normaliseConfig({ realm: 7, apiBase: '' })).toEqual(DEFAULT_CONFIG);
  });
  it('loads /config.json', async () => {
    const fetcher = jest.fn(() =>
      Promise.resolve({ ok: true, json: () => Promise.resolve({ realm: 'x' }) }),
    ) as unknown as typeof fetch;
    expect((await loadConfig(fetcher)).realm).toBe('x');
    expect(fetcher).toHaveBeenCalledWith('/config.json', { cache: 'no-store' });
  });
  it('falls back to the defaults when it cannot be read', async () => {
    expect(await loadConfig((() => Promise.reject(new Error('down'))) as unknown as typeof fetch)).toEqual(
      DEFAULT_CONFIG,
    );
    expect(await loadConfig((() => Promise.resolve({ ok: false })) as unknown as typeof fetch)).toEqual(DEFAULT_CONFIG);
  });
});

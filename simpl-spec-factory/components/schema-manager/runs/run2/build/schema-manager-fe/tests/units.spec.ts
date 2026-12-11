import { describe, expect, it, vi } from 'vitest';
import { DEFAULT_CONFIG, config, loadConfig } from '../src/config';
import { latestFileName, saveFile, versionFileName } from '../src/utils/download';
import { formatDate, sortRows, toggleSort } from '../src/utils/sort';
import {
  createSchema,
  createVersion,
  downloadLatest,
  downloadVersion,
  listSchemas,
  listVersions,
  revokeSchema,
} from '../src/api/schemas';
import { json, mockFetch, ttlFile } from './helpers';

describe('runtime config', () => {
  it('reads /config.json', async () => {
    const fetchFn = vi.fn(async () => json({ keycloakUrl: 'http://kc', apiBase: '/api', keycloakRealm: '' }));
    const cfg = await loadConfig(fetchFn as unknown as typeof fetch);
    expect(cfg.keycloakUrl).toBe('http://kc');
    expect(cfg.apiBase).toBe('/api');
    expect(cfg.keycloakRealm).toBe('simpl');
    expect(config()).toBe(cfg);
  });

  it('keeps the defaults when the file is missing or the call fails', async () => {
    expect(
      await loadConfig((async () => new Response('', { status: 404 })) as unknown as typeof fetch),
    ).toEqual(DEFAULT_CONFIG);
    expect(
      await loadConfig((async () => {
        throw new Error('down');
      }) as unknown as typeof fetch),
    ).toEqual(DEFAULT_CONFIG);
  });
});

describe('sorting the current page (D31)', () => {
  const rows = [
    { name: 'Beta', version: '10' },
    { name: 'alpha', version: '2' },
    { name: 'Gamma', version: '1' },
  ];

  it('sorts names without case and versions as numbers', () => {
    expect(sortRows(rows, { key: 'name', direction: 'asc' }).map((r) => r.name)).toEqual([
      'alpha',
      'Beta',
      'Gamma',
    ]);
    expect(sortRows(rows, { key: 'version', direction: 'desc' }).map((r) => r.version)).toEqual([
      '10',
      '2',
      '1',
    ]);
    expect(sortRows(rows, { key: null, direction: 'asc' })).toEqual(rows);
    expect(sortRows([{ a: null }, { a: 'x' }], { key: 'a', direction: 'asc' })).toEqual([
      { a: null },
      { a: 'x' },
    ]);
  });

  it('toggles the direction on the same column', () => {
    const first = toggleSort({ key: null, direction: 'asc' }, 'name');
    expect(first).toEqual({ key: 'name', direction: 'asc' });
    expect(toggleSort(first, 'name')).toEqual({ key: 'name', direction: 'desc' });
    expect(toggleSort(toggleSort(first, 'name'), 'name')).toEqual({ key: 'name', direction: 'asc' });
  });

  it('formats dates in UTC', () => {
    expect(formatDate('2026-12-01T10:11:12.345Z')).toBe('2026-12-01 10:11:12 UTC');
    expect(formatDate(null)).toBe('');
    expect(formatDate('not a date')).toBe('not a date');
  });
});

describe('downloads (D35)', () => {
  it('names the files', () => {
    expect(latestFileName('DataAsset')).toBe('DataAsset.ttl');
    expect(versionFileName('DataAsset', '3')).toBe('DataAsset-3.ttl');
  });

  it('saves a blob through a link', () => {
    const create = vi.fn(() => 'blob:x');
    const revoke = vi.fn();
    vi.stubGlobal('URL', Object.assign(URL, { createObjectURL: create, revokeObjectURL: revoke }));
    const click = vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(() => undefined);
    saveFile(new Blob(['x']), 'A.ttl');
    expect(create).toHaveBeenCalled();
    expect(click).toHaveBeenCalled();
    expect(revoke).toHaveBeenCalledWith('blob:x');
  });
});

describe('schema API calls', () => {
  it('never sends resourceType with SEARCH (D34)', async () => {
    const calls = mockFetch(() =>
      json({ page: 1, totalPages: 0, total: 0, pageSize: 20, next: null, metadata: [] }),
    );
    await listSchemas({
      schemaType: 'SEARCH',
      resourceType: 'Data',
      status: 'PUBLISHED',
      page: 2,
      pageSize: 20,
    });
    expect(calls[0].url).toBe('/v1/schemas?schemaType=SEARCH&status=PUBLISHED&page=2&pageSize=20');
    await listSchemas({ schemaType: 'RESOURCE', resourceType: 'Data', page: 1, pageSize: 20 });
    expect(calls[1].url).toBe('/v1/schemas?schemaType=RESOURCE&resourceType=Data&page=1&pageSize=20');
    await listVersions('DataAsset', 'RESOURCE', 1, 20);
    expect(calls[2].url).toBe('/v1/schemas/DataAsset/versions?schemaType=RESOURCE&page=1&pageSize=20');
  });

  it('posts flat multipart forms', async () => {
    const calls = mockFetch(() =>
      json({ schemaName: 'A', schemaVersion: '1', name: 'A', version: '2' }, 201),
    );
    await createSchema({
      name: 'DataAsset',
      title: 'T',
      description: 'D',
      schemaType: 'SEARCH',
      resourceType: 'Data',
      file: ttlFile(),
    });
    const body = calls[0].init.body as FormData;
    expect(calls[0].init.method).toBe('POST');
    expect(body.get('name')).toBe('DataAsset');
    expect(body.get('schemaType')).toBe('SEARCH');
    expect(body.has('resourceType')).toBe(false);
    expect((body.get('schemaFile') as File).name).toBe('schema.ttl');
    await createVersion('DataAsset', { schemaType: 'RESOURCE', changelog: 'c', file: ttlFile() });
    const versionBody = calls[1].init.body as FormData;
    expect(calls[1].url).toBe('/v1/schemas/DataAsset/versions');
    expect(versionBody.get('changelog')).toBe('c');
    expect(versionBody.has('version')).toBe(false);
  });

  it('revokes with PATCH and downloads Turtle', async () => {
    const calls = mockFetch((url) =>
      url.includes('PATCH') ? json({}) : new Response('ttl', { status: 200 }),
    );
    await revokeSchema('DataAsset', 'SEARCH');
    expect(calls[0].url).toBe('/v1/schemas/DataAsset?schemaType=SEARCH');
    expect(calls[0].init.method).toBe('PATCH');
    expect(calls[0].init.body).toBe('{"status":"REVOKED"}');
    expect((await downloadLatest('DataAsset', 'RESOURCE')).size).toBe(3);
    expect(calls[1].url).toBe('/v1/schemas/DataAsset?schemaType=RESOURCE');
    expect((calls[1].init.headers as Record<string, string>).Accept).toBe('text/turtle');
    await downloadVersion('DataAsset', '2', 'RESOURCE');
    expect(calls[2].url).toBe('/v1/schemas/DataAsset/2?schemaType=RESOURCE');
  });
});

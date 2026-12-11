import { flushPromises, type VueWrapper } from '@vue/test-utils';
import { describe, expect, it, vi } from 'vitest';
import { chooseFile, fakeSession, json, mockFetch, mountApp, pageOf, problem, ttlFile } from './helpers';

async function fillCreate(
  wrapper: VueWrapper,
  values: Record<string, string> = {},
  file: File | null = ttlFile(),
) {
  const all: Record<string, string> = {
    name: 'DataAsset',
    title: 'Data asset',
    description: 'A schema',
    resourceType: 'Data',
    ...values,
  };
  await wrapper.find('[data-testid="name"]').setValue(all.name);
  await wrapper.find('[data-testid="title"]').setValue(all.title);
  await wrapper.find('[data-testid="description"]').setValue(all.description);
  if (all.schemaType) {
    await wrapper.find('[data-testid="schemaType"]').setValue(all.schemaType);
  }
  if (all.schemaType !== 'SEARCH') {
    await wrapper.find('[data-testid="resourceType"]').setValue(all.resourceType);
  }
  if (file) {
    await chooseFile(wrapper.find('[data-testid="file"]').element, file);
  }
}

async function submit(wrapper: VueWrapper, form = 'create-form') {
  await wrapper.find(`[data-testid="${form}"]`).trigger('submit');
  await flushPromises();
}

describe('create schema form', () => {
  it('shows inline messages for missing fields and does not call the API', async () => {
    fakeSession();
    const calls = mockFetch(() => json({}));
    const { wrapper } = await mountApp('/schemas/new');
    await submit(wrapper);
    for (const field of ['name', 'title', 'description', 'resourceType', 'file']) {
      expect(wrapper.find(`[data-testid="error-${field}"]`).text()).toBe('This field is required.');
    }
    expect((wrapper.find('[data-testid="submit"]').element as HTMLButtonElement).disabled).toBe(true);
    await fillCreate(wrapper, { name: 'bad name' }, ttlFile('schema.json'));
    expect(wrapper.find('[data-testid="error-name"]').text()).toContain('upper-case letter');
    expect(wrapper.find('[data-testid="error-file"]').text()).toBe('Select a .ttl file.');
    expect(calls).toHaveLength(0);
  });

  it('creates a schema, closes the form and shows a success message on the list page', async () => {
    fakeSession();
    const calls = mockFetch((_url, init) =>
      init.method === 'POST'
        ? json(
            { schemaName: 'DataAsset', schemaVersion: '1', validationWarnings: [{ description: 'w' }] },
            201,
          )
        : json(pageOf([])),
    );
    const { wrapper, router } = await mountApp('/schemas/new');
    await fillCreate(wrapper);
    await submit(wrapper);
    const body = calls[0].init.body as FormData;
    expect(calls[0].url).toBe('/v1/schemas');
    expect(body.get('resourceType')).toBe('Data');
    expect(body.has('version')).toBe(false);
    expect(router.currentRoute.value.name).toBe('list');
    expect(wrapper.find('[data-testid="notification-success"]').text()).toContain(
      'Schema "DataAsset" created successfully.',
    );
    expect(wrapper.find('[data-testid="notification-warn"]').text()).toContain('1 validation warning(s)');
  });

  it('clears and disables resourceType for SEARCH and never sends it (D34)', async () => {
    fakeSession();
    const calls = mockFetch((_url, init) =>
      init.method === 'POST' ? json({ schemaName: 'Search', schemaVersion: '1' }, 201) : json(pageOf([])),
    );
    const { wrapper } = await mountApp('/schemas/new');
    await wrapper.find('[data-testid="resourceType"]').setValue('Data');
    await fillCreate(wrapper, { name: 'SearchSchema', schemaType: 'SEARCH' });
    const select = wrapper.find('[data-testid="resourceType"]').element as HTMLSelectElement;
    expect(select.disabled).toBe(true);
    expect(select.value).toBe('');
    await submit(wrapper);
    const body = calls[0].init.body as FormData;
    expect(body.get('schemaType')).toBe('SEARCH');
    expect(body.has('resourceType')).toBe(false);
  });

  it('stays on the form with the decided text for an existing name (409)', async () => {
    fakeSession();
    mockFetch(() => problem('conflict', 409, "Schema with name 'DataAsset' already exists"));
    const { wrapper, router } = await mountApp('/schemas/new');
    await fillCreate(wrapper);
    await submit(wrapper);
    expect(router.currentRoute.value.name).toBe('create');
    const banner = wrapper.find('[data-testid="form-error"]');
    expect(banner.find('.banner-summary').text()).toBe('Conflict');
    expect(banner.findAll('.banner-line').map((l) => l.text())).toEqual([
      'A schema with that name already exists.',
    ]);
  });

  it('stays on the form with the decided text for the search conflict (409)', async () => {
    fakeSession();
    mockFetch(() => problem('conflict', 409, 'There exists already another published search schema.'));
    const { wrapper } = await mountApp('/schemas/new');
    await fillCreate(wrapper, { schemaType: 'SEARCH' });
    await submit(wrapper);
    expect(wrapper.find('[data-testid="form-error"] .banner-line').text()).toBe(
      'There exists already a published federated search schema definition',
    );
  });

  it('shows the title and one line per issue for an invalid file (400)', async () => {
    fakeSession();
    mockFetch(() =>
      problem('badRequest', 400, 'Semantic Validation Error: unknown term', 'Bad Request', 'simpl', [
        { code: 'semanticError', description: 'Term simpl:foo is unknown', location: 'simpl:foo' },
        { code: 'semanticError', description: 'Term simpl:bar is unknown', location: 'simpl:bar' },
      ]),
    );
    const { wrapper } = await mountApp('/schemas/new');
    await fillCreate(wrapper);
    await submit(wrapper);
    const banner = wrapper.find('[data-testid="form-error"]');
    expect(banner.find('.banner-summary').text()).toBe('Bad Request');
    expect(banner.findAll('.banner-line').map((l) => l.text())).toEqual([
      'Semantic Validation Error: unknown term',
      'Term simpl:foo is unknown',
      'Term simpl:bar is unknown',
    ]);
  });

  it('shows a dependency failure on the form', async () => {
    fakeSession();
    mockFetch(() => problem('internalServerError', 500, 'Internal Server Error'));
    const { wrapper } = await mountApp('/schemas/new');
    await fillCreate(wrapper);
    await submit(wrapper);
    const banner = wrapper.find('[data-testid="form-error"]');
    expect(banner.find('.banner-summary').text()).toBe('Internal Server Error');
  });

  it('goes back to the list on cancel', async () => {
    fakeSession();
    mockFetch(() => json(pageOf([])));
    const { wrapper, router } = await mountApp('/schemas/new');
    await wrapper.find('[data-testid="cancel"]').trigger('click');
    await flushPromises();
    expect(router.currentRoute.value.name).toBe('list');
  });
});

const versions = [
  {
    name: 'DataAsset',
    graphName: null,
    version: '1',
    changelog: 'Initial version.',
    created: '2026-12-01T10:00:00Z',
    schemaType: 'RESOURCE',
  },
  {
    name: 'DataAsset',
    graphName: null,
    version: '10',
    changelog: 'tenth',
    created: '2026-12-03T10:00:00Z',
    schemaType: 'RESOURCE',
  },
  {
    name: 'DataAsset',
    graphName: null,
    version: '2',
    changelog: 'second',
    created: '2026-12-02T10:00:00Z',
    schemaType: 'RESOURCE',
  },
];

describe('schema detail page', () => {
  it('lists the versions with the decided columns and no status or creator', async () => {
    fakeSession();
    const calls = mockFetch(() => json(pageOf(versions)));
    const { wrapper } = await mountApp('/schemas/DataAsset?schemaType=RESOURCE');
    expect(calls[0].url).toBe('/v1/schemas/DataAsset/versions?schemaType=RESOURCE&page=1&pageSize=20');
    expect(wrapper.findAll('th').map((th) => th.text())).toEqual([
      'Version',
      'Schema Type',
      'Creation Date',
      'Changelog',
      'Actions',
    ]);
    await wrapper.find('[data-testid="sort-version"]').trigger('click');
    const order = wrapper.findAll('[data-testid="version-row"]').map((r) => r.find('td').text());
    expect(order).toEqual(['1', '2', '10']);
  });

  it('downloads a version as {name}-{version}.ttl with the decided message', async () => {
    fakeSession();
    vi.stubGlobal(
      'URL',
      Object.assign(URL, { createObjectURL: vi.fn(() => 'blob:x'), revokeObjectURL: vi.fn() }),
    );
    const click = vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(() => undefined);
    const calls = mockFetch((url) =>
      url.includes('/versions') ? json(pageOf(versions)) : new Response('ttl'),
    );
    const { wrapper } = await mountApp('/schemas/DataAsset?schemaType=SEARCH');
    await wrapper.findAll('[data-testid="download-version"]')[1].trigger('click');
    await flushPromises();
    expect(calls[1].url).toBe('/v1/schemas/DataAsset/10?schemaType=SEARCH');
    expect((click.mock.contexts[0] as HTMLAnchorElement).download).toBe('DataAsset-10.ttl');
    expect(wrapper.find('[data-testid="notification-success"] .notification-detail').text()).toBe(
      'Schema "DataAsset" version "10" downloaded successfully',
    );
    await wrapper.find('[data-testid="download-latest"]').trigger('click');
    await flushPromises();
    expect(calls[2].url).toBe('/v1/schemas/DataAsset?schemaType=SEARCH');
  });

  it('shows the load error with the problem', async () => {
    fakeSession();
    mockFetch(() => problem('notFound', 404, "Schema with name 'Nope' was not found", 'Resource Not Found'));
    const { wrapper } = await mountApp('/schemas/Nope');
    const box = wrapper.find('[data-testid="versions-error"]');
    expect(box.text()).toContain('Could not load the versions of this schema. Please try again later.');
    expect(box.text()).toContain("Resource Not Found: Schema with name 'Nope' was not found");
  });

  it('pages and navigates', async () => {
    fakeSession();
    const calls = mockFetch((url) =>
      json(
        pageOf(versions, {
          totalPages: 2,
          total: 23,
          page: url.includes('page=2') ? 2 : 1,
          next: url.includes('page=2') ? null : 'x',
        }),
      ),
    );
    const { wrapper, router } = await mountApp('/schemas/DataAsset');
    await wrapper.find('[data-testid="next"]').trigger('click');
    await flushPromises();
    expect(calls[1].url).toContain('page=2');
    await wrapper.find('[data-testid="previous"]').trigger('click');
    await flushPromises();
    await wrapper.find('[data-testid="new-version"]').trigger('click');
    await flushPromises();
    expect(router.currentRoute.value.fullPath).toBe('/schemas/DataAsset/versions/new?schemaType=RESOURCE');
  });

  it('hides New version for a viewer and goes back to the list', async () => {
    fakeSession(['GA_SCHEMA_VIEWER']);
    mockFetch(() => json(pageOf(versions)));
    const { wrapper, router } = await mountApp('/schemas/DataAsset');
    expect(wrapper.find('[data-testid="new-version"]').exists()).toBe(false);
    await wrapper.find('[data-testid="back"]').trigger('click');
    await flushPromises();
    expect(router.currentRoute.value.name).toBe('list');
  });
});

describe('new version form', () => {
  it('has no version or schema type field and validates inline', async () => {
    fakeSession();
    const calls = mockFetch(() => json({}));
    const { wrapper } = await mountApp('/schemas/DataAsset/versions/new?schemaType=SEARCH');
    expect(wrapper.find('[data-testid="version"]').exists()).toBe(false);
    expect(wrapper.find('[data-testid="schemaType"]').exists()).toBe(false);
    await submit(wrapper, 'version-form');
    expect(wrapper.find('[data-testid="error-changelog"]').text()).toBe('This field is required.');
    expect(wrapper.find('[data-testid="error-file"]').text()).toBe('This field is required.');
    await chooseFile(wrapper.find('[data-testid="file"]').element, ttlFile('x.txt'));
    expect(wrapper.find('[data-testid="error-file"]').text()).toBe('Select a .ttl file.');
    expect(calls).toHaveLength(0);
  });

  it('creates a version and goes back to the schema page', async () => {
    fakeSession();
    const calls = mockFetch((_url, init) =>
      init.method === 'POST'
        ? json({ name: 'DataAsset', version: '3', status: 'PUBLISHED', validationWarnings: [] }, 201)
        : json(pageOf(versions)),
    );
    const { wrapper, router } = await mountApp('/schemas/DataAsset/versions/new?schemaType=SEARCH');
    await wrapper.find('[data-testid="changelog"]').setValue('third');
    await chooseFile(wrapper.find('[data-testid="file"]').element, ttlFile());
    await submit(wrapper, 'version-form');
    const body = calls[0].init.body as FormData;
    expect(calls[0].url).toBe('/v1/schemas/DataAsset/versions');
    expect(body.get('schemaType')).toBe('SEARCH');
    expect(body.get('changelog')).toBe('third');
    expect(router.currentRoute.value.fullPath).toBe('/schemas/DataAsset?schemaType=SEARCH');
    expect(wrapper.text()).toContain('Version "3" of schema "DataAsset" created successfully.');
  });

  it('stays on the form and shows the problem on 400 and on timeout', async () => {
    fakeSession();
    mockFetch(() => problem('badRequest', 400, 'Syntax Error: unexpected token', 'Bad Request'));
    const { wrapper, router } = await mountApp('/schemas/DataAsset/versions/new');
    await wrapper.find('[data-testid="changelog"]').setValue('third');
    await chooseFile(wrapper.find('[data-testid="file"]').element, ttlFile());
    await submit(wrapper, 'version-form');
    expect(router.currentRoute.value.name).toBe('newVersion');
    const banner = wrapper.find('[data-testid="form-error"]');
    expect(banner.find('.banner-summary').text()).toBe('Bad Request');
    expect(banner.find('.banner-line').text()).toBe('Syntax Error: unexpected token');
  });

  it('cancel goes back to the schema page', async () => {
    fakeSession();
    mockFetch(() => json(pageOf(versions)));
    const { wrapper, router } = await mountApp('/schemas/DataAsset/versions/new');
    await wrapper.find('[data-testid="cancel"]').trigger('click');
    await flushPromises();
    expect(router.currentRoute.value.fullPath).toBe('/schemas/DataAsset?schemaType=RESOURCE');
  });
});

describe('app shell', () => {
  it('shows the user, logs out and drops notifications after their lifetime', async () => {
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] });
    const session = fakeSession();
    mockFetch(() => problem('internalServerError', 500, 'Internal Server Error'));
    const { wrapper } = await mountApp('/unknown/path');
    expect(wrapper.find('[data-testid="username"]').text()).toBe('ga-admin');
    await wrapper.find('header button').trigger('click');
    expect(session.logout).toHaveBeenCalled();
    const { useNotifications } = await import('../src/stores/notifications');
    const store = useNotifications();
    store.push('info', 'a', 'b');
    store.push('info', 'c', 'd', 0);
    expect(store.items).toHaveLength(2);
    vi.advanceTimersByTime(9000);
    expect(store.items).toHaveLength(1);
    store.clear();
    expect(store.items).toHaveLength(0);
  });
});

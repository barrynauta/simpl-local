import { flushPromises } from '@vue/test-utils';
import { describe, expect, it, vi } from 'vitest';
import { fakeSession, json, mockFetch, mountApp, pageOf, problem, viewerRoles } from './helpers';

const published = {
  name: 'DataAsset',
  title: 'Data asset',
  description: 'Data offering schema',
  resourceType: 'Data',
  schemaType: 'RESOURCE',
  version: '2',
  changelog: 'second',
  status: 'PUBLISHED',
  created: '2026-12-01T10:00:00Z',
};
const revoked = {
  ...published,
  name: 'AppAsset',
  title: 'App',
  resourceType: 'Application',
  status: 'REVOKED',
  version: '10',
};

function stubDownloads() {
  vi.stubGlobal(
    'URL',
    Object.assign(URL, { createObjectURL: vi.fn(() => 'blob:x'), revokeObjectURL: vi.fn() }),
  );
  return vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(() => undefined);
}

describe('schema list page', () => {
  it('loads the first page of RESOURCE schemas and shows the decided columns', async () => {
    fakeSession();
    const calls = mockFetch(() => json(pageOf([published, revoked])));
    const { wrapper } = await mountApp('/');
    expect(calls[0].url).toBe('/v1/schemas?schemaType=RESOURCE&page=1&pageSize=20');
    const headers = wrapper.findAll('th').map((th) => th.text());
    expect(headers).toEqual([
      'Schema Name',
      'Title',
      'Description',
      'Schema Type',
      'Resource Type',
      'Latest Version',
      'Status',
      'Creation Date',
      'Actions',
    ]);
    expect(headers.join(' ')).not.toContain('Creator');
    expect(wrapper.findAll('[data-testid="schema-row"]')).toHaveLength(2);
    expect(wrapper.text()).toContain('2026-12-01 10:00:00 UTC');
  });

  it('shows Revoke only for PUBLISHED schemas', async () => {
    fakeSession();
    mockFetch(() => json(pageOf([published, revoked])));
    const { wrapper } = await mountApp('/');
    const rows = wrapper.findAll('[data-testid="schema-row"]');
    expect(rows[0].find('[data-testid="revoke"]').exists()).toBe(true);
    expect(rows[1].find('[data-testid="revoke"]').exists()).toBe(false);
  });

  it('hides write actions for a viewer', async () => {
    fakeSession(viewerRoles);
    mockFetch(() => json(pageOf([published])));
    const { wrapper } = await mountApp('/');
    expect(wrapper.find('[data-testid="revoke"]').exists()).toBe(false);
    expect(wrapper.find('[data-testid="new-schema"]').exists()).toBe(false);
    expect(wrapper.find('[data-testid="download"]').exists()).toBe(true);
  });

  it('sorts the rows of the current page in the browser', async () => {
    fakeSession();
    const calls = mockFetch(() => json(pageOf([published, revoked])));
    const { wrapper } = await mountApp('/');
    await wrapper.find('[data-testid="sort-version"]').trigger('click');
    let names = wrapper.findAll('[data-testid="schema-name"]').map((a) => a.text());
    expect(names).toEqual(['DataAsset', 'AppAsset']);
    await wrapper.find('[data-testid="sort-version"]').trigger('click');
    names = wrapper.findAll('[data-testid="schema-name"]').map((a) => a.text());
    expect(names).toEqual(['AppAsset', 'DataAsset']);
    expect(wrapper.find('[data-testid="sort-version"]').text()).toContain('▼');
    expect(calls).toHaveLength(1);
  });

  it('shows the decided text when the list cannot be loaded, and retries', async () => {
    fakeSession();
    let fail = true;
    mockFetch(() =>
      fail ? problem('internalServerError', 500, 'Internal Server Error') : json(pageOf([published])),
    );
    const { wrapper } = await mountApp('/');
    expect(wrapper.find('[data-testid="load-error"]').text()).toContain(
      'Could not load schemas. Please try again later.',
    );
    expect(wrapper.find('[data-testid="schema-table"]').exists()).toBe(false);
    fail = false;
    await wrapper.find('[data-testid="retry"]').trigger('click');
    await flushPromises();
    expect(wrapper.find('[data-testid="schema-table"]').exists()).toBe(true);
  });

  it('shows the decided text when the backend is down', async () => {
    fakeSession();
    mockFetch(() => {
      throw new TypeError('Failed to fetch');
    });
    const { wrapper } = await mountApp('/');
    expect(wrapper.text()).toContain('Could not load schemas. Please try again later.');
  });

  it('sends the user to login when the session expired', async () => {
    const session = fakeSession();
    mockFetch(() => problem('unauthorized', 401, 'Invalid or expired token'));
    const { wrapper } = await mountApp('/');
    expect(session.login).toHaveBeenCalled();
    expect(wrapper.find('[data-testid="schema-table"]').exists()).toBe(false);
  });

  it('shows an empty table message without pager', async () => {
    fakeSession();
    mockFetch(() => json(pageOf([])));
    const { wrapper } = await mountApp('/');
    expect(wrapper.find('[data-testid="empty"]').text()).toBe('No schemas found.');
    expect(wrapper.find('[data-testid="pager"]').exists()).toBe(false);
  });

  it('applies filters and clears and disables resourceType for SEARCH (D34)', async () => {
    fakeSession();
    const calls = mockFetch(() => json(pageOf([])));
    const { wrapper } = await mountApp('/');
    await wrapper.find('[data-testid="filter-resourceType"]').setValue('Data');
    await wrapper.find('[data-testid="filter-status"]').setValue('REVOKED');
    await wrapper.find('[data-testid="filters"]').trigger('submit');
    await flushPromises();
    expect(calls[1].url).toBe(
      '/v1/schemas?schemaType=RESOURCE&status=REVOKED&resourceType=Data&page=1&pageSize=20',
    );
    await wrapper.find('[data-testid="filter-schemaType"]').setValue('SEARCH');
    const select = wrapper.find('[data-testid="filter-resourceType"]').element as HTMLSelectElement;
    expect(select.disabled).toBe(true);
    expect(select.value).toBe('');
    await wrapper.find('[data-testid="filters"]').trigger('submit');
    await flushPromises();
    expect(calls[2].url).toBe('/v1/schemas?schemaType=SEARCH&status=REVOKED&page=1&pageSize=20');
  });

  it('pages with next and previous', async () => {
    fakeSession();
    const calls = mockFetch((url) =>
      json(
        pageOf([published], {
          page: url.includes('page=2') ? 2 : 1,
          totalPages: 2,
          total: 21,
          next: url.includes('page=2') ? null : '/schemas?page=2',
        }),
      ),
    );
    const { wrapper } = await mountApp('/');
    expect(wrapper.find('[data-testid="pager"]').text()).toContain('Page 1 of 2');
    await wrapper.find('[data-testid="next"]').trigger('click');
    await flushPromises();
    expect(calls[1].url).toContain('page=2');
    expect(wrapper.find('[data-testid="pager"]').text()).toContain('Page 2 of 2');
    await wrapper.find('[data-testid="previous"]').trigger('click');
    await flushPromises();
    expect(calls[2].url).toContain('page=1');
  });

  it('opens the detail page on a name click', async () => {
    fakeSession();
    mockFetch((url) => (url.includes('/versions') ? json(pageOf([])) : json(pageOf([published]))));
    const { wrapper, router } = await mountApp('/');
    await wrapper.find('[data-testid="schema-name"]').trigger('click');
    await flushPromises();
    expect(router.currentRoute.value.fullPath).toBe('/schemas/DataAsset?schemaType=RESOURCE');
  });
});

describe('revoke (D33)', () => {
  it('asks for confirmation and Cancel does nothing', async () => {
    fakeSession();
    const calls = mockFetch(() => json(pageOf([published])));
    const { wrapper } = await mountApp('/');
    await wrapper.find('[data-testid="revoke"]').trigger('click');
    expect(document.body.textContent).toContain('Do you want to revoke "DataAsset"?');
    (document.querySelector('[data-testid="revoke-cancel"]') as HTMLElement).click();
    await flushPromises();
    expect(document.querySelector('[data-testid="revoke-question"]')).toBeNull();
    expect(calls.filter((c) => c.init.method === 'PATCH')).toHaveLength(0);
  });

  it('revokes, shows Success / Schema status changed and refreshes', async () => {
    fakeSession();
    let state = 'PUBLISHED';
    const calls = mockFetch((_url, init) => {
      if (init.method === 'PATCH') {
        state = 'REVOKED';
        return json({ ...published, status: 'REVOKED', latestVersion: '2' });
      }
      return json(pageOf([{ ...published, status: state }]));
    });
    const { wrapper } = await mountApp('/');
    await wrapper.find('[data-testid="revoke"]').trigger('click');
    (document.querySelector('[data-testid="revoke-confirm"]') as HTMLElement).click();
    await flushPromises();
    const patch = calls.find((c) => c.init.method === 'PATCH');
    expect(patch?.url).toBe('/v1/schemas/DataAsset?schemaType=RESOURCE');
    expect(patch?.init.body).toBe('{"status":"REVOKED"}');
    const note = wrapper.find('[data-testid="notification-success"]');
    expect(note.find('.notification-summary').text()).toBe('Success');
    expect(note.find('.notification-detail').text()).toBe('Schema status changed');
    expect(wrapper.find('[data-testid="revoke"]').exists()).toBe(false);
    expect(wrapper.text()).toContain('REVOKED');
  });

  it('shows a 403 as an error notification and changes nothing', async () => {
    fakeSession();
    mockFetch((_url, init) =>
      init.method === 'PATCH'
        ? problem('forbidden', 403, 'Access to the requested resource is forbidden.')
        : json(pageOf([published])),
    );
    const { wrapper } = await mountApp('/');
    await wrapper.find('[data-testid="revoke"]').trigger('click');
    (document.querySelector('[data-testid="revoke-confirm"]') as HTMLElement).click();
    await flushPromises();
    const note = wrapper.find('[data-testid="notification-error"]');
    expect(note.find('.notification-summary').text()).toBe('Forbidden');
    expect(note.find('.notification-detail').text()).toBe('Access to the requested resource is forbidden.');
    expect(wrapper.find('[data-testid="revoke"]').exists()).toBe(true);
    await note.find('button').trigger('click');
    expect(wrapper.find('[data-testid="notification-error"]').exists()).toBe(false);
  });

  it('shows a 409 detail as an error notification', async () => {
    fakeSession();
    mockFetch((_url, init) =>
      init.method === 'PATCH'
        ? problem('conflict', 409, 'Schema is already in status REVOKED')
        : json(pageOf([published])),
    );
    const { wrapper } = await mountApp('/');
    await wrapper.find('[data-testid="revoke"]').trigger('click');
    (document.querySelector('[data-testid="revoke-confirm"]') as HTMLElement).click();
    await flushPromises();
    expect(wrapper.find('[data-testid="notification-error"]').text()).toContain(
      'Schema is already in status REVOKED',
    );
  });
});

describe('downloads from the list (D35)', () => {
  it('downloads the latest content as {name}.ttl with the decided message', async () => {
    fakeSession();
    const click = stubDownloads();
    const calls = mockFetch((url) =>
      url.includes('?schemaType=RESOURCE&') ? json(pageOf([published])) : new Response('ttl'),
    );
    const { wrapper } = await mountApp('/');
    await wrapper.find('[data-testid="download"]').trigger('click');
    await flushPromises();
    expect(calls[1].url).toBe('/v1/schemas/DataAsset?schemaType=RESOURCE');
    expect((click.mock.contexts[0] as HTMLAnchorElement).download).toBe('DataAsset.ttl');
    expect(wrapper.find('[data-testid="notification-success"] .notification-detail').text()).toBe(
      'Schema "DataAsset" has been downloaded successfully',
    );
  });

  it('shows Download Error with the problem detail', async () => {
    fakeSession();
    stubDownloads();
    mockFetch((url) =>
      url.includes('page=')
        ? json(pageOf([published]))
        : problem('notFound', 404, "Schema with name 'DataAsset' was not found", 'Not Found', 'iana'),
    );
    const { wrapper } = await mountApp('/');
    await wrapper.find('[data-testid="download"]').trigger('click');
    await flushPromises();
    const note = wrapper.find('[data-testid="notification-error"]');
    expect(note.find('.notification-summary').text()).toBe('Download Error');
    expect(note.find('.notification-detail').text()).toBe("Schema with name 'DataAsset' was not found");
  });
});

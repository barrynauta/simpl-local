import { HttpTestingController, TestRequest } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { ListStateService } from '../core/list-state.service';
import { Participant } from '../core/models';
import { FakeAuth, PID, a11y, attempt, participant, testProviders } from '../testing/test-support';
import { PARTICIPANT_ROUTES } from '../remote-routes';

const LIST_URL = '/tier1/v2/participants';
const OFFB = '11111111-0000-4000-8000-000000000002';
const GONE = '11111111-0000-4000-8000-000000000003';
const AUTH = '11111111-0000-4000-8000-000000000004';

function rows(): Participant[] {
  return [
    participant(),
    participant({
      id: OFFB,
      organization: 'Globex',
      status: 'OFFBOARDING',
      credential: { credentialId: 'zC2', status: 'SUSPENDED' },
    }),
    participant({
      id: GONE,
      organization: 'Umbrella',
      status: 'OFFBOARDED',
      credential: { credentialId: 'zC3', status: 'REVOKED' },
    }),
    participant({ id: AUTH, organization: 'Governance Authority', isAuthority: true }),
    participant({ id: '11111111-0000-4000-8000-000000000005', organization: 'No Flag Ltd', isAuthority: undefined }),
  ];
}

describe('ParticipantListComponent (SC1)', () => {
  let harness: RouterTestingHarness;
  let http: HttpTestingController;
  let auth: FakeAuth;

  async function open(url: string, manage = true): Promise<void> {
    auth = new FakeAuth();
    auth.manage = manage;
    TestBed.configureTestingModule({ providers: [...testProviders(auth), provideRouter(PARTICIPANT_ROUTES)] });
    http = TestBed.inject(HttpTestingController);
    harness = await RouterTestingHarness.create();
    await harness.navigateByUrl(url);
  }

  const root = () => harness.routeNativeElement as HTMLElement;
  const el = (selector: string) => root().querySelector(selector) as HTMLElement | null;
  const text = () => (root().textContent as string).replace(/\s+/g, ' ');
  const row = (id: string) => root().querySelector(`tr[data-participant-id="${id}"]`) as HTMLElement;
  const button = (scope: HTMLElement, action: string) =>
    scope.querySelector(`button[data-action="${action}"]`) as HTMLButtonElement | null;
  function list(): TestRequest {
    return http.expectOne((r) => r.url === LIST_URL);
  }
  async function flushList(items = rows(), total = items.length): Promise<void> {
    list().flush({ items, total, page: 0, pageSize: 10 });
    harness.detectChanges();
    await harness.fixture.whenStable();
  }
  function url(): string {
    return TestBed.inject(Router).url;
  }

  afterEach(() => http.verify());

  it('reads page 0 with 10 items and shows a status column for every participant (OFFB-20 AC1, AC3, AC5)', async () => {
    await open('/identity-provider/participants');
    const req = list();
    expect(req.request.params.get('page')).toBe('0');
    expect(req.request.params.get('pageSize')).toBe('10');
    expect(req.request.params.has('statuses')).toBe(false);
    req.flush({ items: rows(), total: 5 });
    harness.detectChanges();
    expect(text()).toContain('Participants');
    expect(text()).toContain('5 participants');
    expect(row(PID).textContent).toContain('Active');
    expect(row(OFFB).textContent).toContain('Offboarding');
    expect(row(OFFB).textContent).toContain('Not finished');
    expect(row(GONE).textContent).toContain('Offboarded');
    expect(text()).toContain('Page 1 of 1');
    expect(await a11y(root())).toHaveNoViolations();
  });

  it('offers Off-board only for an Active participant with isAuthority false, Repeat for Offboarding (OFFB-18 AC1, AC6, AC7)', async () => {
    await open('/identity-provider/participants');
    await flushList();
    const offboard = button(row(PID), 'offboard')!;
    expect(offboard.textContent!.trim()).toBe('Off-board');
    expect(offboard.getAttribute('aria-label')).toBe('Off-board Initech Analytics');
    expect(button(row(PID), 'revoke')).not.toBeNull();
    expect(button(row(PID), 'suspend')).not.toBeNull();
    expect(button(row(AUTH), 'offboard')).toBeNull();
    expect(button(row('11111111-0000-4000-8000-000000000005'), 'offboard')).toBeNull();
    expect(button(row(GONE), 'offboard')).toBeNull();
    expect(button(row(OFFB), 'offboard')).toBeNull();
    const repeat = button(row(OFFB), 'repeatOffboard')!;
    expect(repeat.getAttribute('aria-label')).toBe('Repeat off-boarding of Globex');
  });

  it('gives a user without IATTR_M the read-only view (OFFB-18 AC6, OFFB-20 AC5, U23)', async () => {
    await open('/identity-provider/participants', false);
    await flushList();
    expect(row(OFFB).textContent).toContain('Offboarding');
    expect(root().querySelectorAll('button[data-action]').length).toBe(0);
    expect(await a11y(root())).toHaveNoViolations();
  });

  it('disables actions of Offboarding and Offboarded rows with a reason shown on focus and hover (OFFB-20 AC8, AC9, D129)', async () => {
    await open('/identity-provider/participants');
    await flushList();
    const revoke = button(row(OFFB), 'revoke')!;
    expect(revoke.getAttribute('aria-disabled')).toBeNull();
    const tipOf = (b: HTMLButtonElement) => b.parentElement!.querySelector('[role="tooltip"]');
    for (const action of ['suspend', 'reactivate']) {
      const b = button(row(OFFB), action)!;
      expect(b.getAttribute('aria-disabled')).toBe('true');
      expect(tipOf(b)).toBeNull();
      b.dispatchEvent(new Event('focus'));
      harness.detectChanges();
      expect(tipOf(b)!.textContent).toBe('Not available while the off-boarding is not finished.');
      expect(b.getAttribute('aria-describedby')).toBe(tipOf(b)!.id);
      b.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape' }));
      harness.detectChanges();
      expect(tipOf(b)).toBeNull();
      b.dispatchEvent(new Event('blur'));
      b.parentElement!.dispatchEvent(new Event('mouseenter'));
      harness.detectChanges();
      expect(tipOf(b)!.textContent).toBe('Not available while the off-boarding is not finished.');
      b.parentElement!.dispatchEvent(new Event('mouseleave'));
      harness.detectChanges();
      expect(tipOf(b)).toBeNull();
    }
    for (const action of ['revoke', 'suspend', 'reactivate']) {
      const b = button(row(GONE), action)!;
      expect(b.getAttribute('aria-disabled')).toBe('true');
      b.click();
      harness.detectChanges();
      expect(tipOf(b)!.textContent).toBe('Not available: the participant is offboarded.');
      b.click();
      harness.detectChanges();
    }
    http.expectNone((r) => r.method === 'PATCH');
  });

  it('runs an enabled credential action and reads the list again', async () => {
    await open('/identity-provider/participants');
    await flushList();
    button(row(OFFB), 'revoke')!.click();
    const patch = http.expectOne('/tier1/v2/credentials/zC2');
    expect(patch.request.body.status).toBe('REVOKED');
    patch.flush({});
    await flushList();
  });

  it('reads the filter and page from the page address and shows the pager (OFFB-20 AC10)', async () => {
    await open('/identity-provider/participants?statuses=OFFBOARDING&statuses=OFFBOARDED&page=2');
    const req = list();
    expect(req.request.params.getAll('statuses')).toEqual(['OFFBOARDING', 'OFFBOARDED']);
    expect(req.request.params.get('page')).toBe('1');
    req.flush({ items: rows().slice(1, 3), total: 25 });
    harness.detectChanges();
    expect(text()).toContain('Page 2 of 3');
    expect(el('#pager-previous')!.getAttribute('aria-disabled')).toBeNull();
    el('#pager-next')!.click();
    await harness.fixture.whenStable();
    expect(url()).toBe('/identity-provider/participants?statuses=OFFBOARDING&statuses=OFFBOARDED&page=3');
    const third = list();
    expect(third.request.params.get('page')).toBe('2');
    third.flush({ items: rows().slice(1, 2), total: 25 });
    harness.detectChanges();
    expect(el('#pager-next')!.getAttribute('aria-disabled')).toBe('true');
    el('#pager-next')!.click();
    el('#pager-previous')!.click();
    await harness.fixture.whenStable();
    expect(url()).toContain('page=2');
    list().flush({ items: rows().slice(1, 3), total: 25 });
  });

  it('accepts comma separated statuses and goes to the last page when the page is beyond it', async () => {
    await open('/identity-provider/participants?statuses=offboarded,ACTIVE&page=4');
    const req = list();
    expect(req.request.params.getAll('statuses')).toEqual(['ACTIVE', 'OFFBOARDED']);
    req.flush({ items: [], total: 12 });
    await harness.fixture.whenStable();
    expect(url()).toContain('page=2');
    list().flush({ items: rows().slice(0, 2), total: 12 });
  });

  it('drops an unknown status from the page address before reading, with a note (OFFB-20 AC11)', async () => {
    await open('/identity-provider/participants?statuses=SUSPENDED&statuses=OFFBOARDED');
    await harness.fixture.whenStable();
    const req = list();
    expect(req.request.params.getAll('statuses')).toEqual(['OFFBOARDED']);
    req.flush({ items: [rows()[2]], total: 1 });
    harness.detectChanges();
    expect(url()).toBe('/identity-provider/participants?statuses=OFFBOARDED');
    expect(text()).toContain('A status in the page address was not known and has been ignored.');
    expect(text()).toContain('1 participant');
  });

  it('filters with the multi-select, chips and Clear filter, back to page 1 (OFFB-20 AC4, AC6, AC7, REG-003)', async () => {
    await open('/identity-provider/participants?page=2');
    list().flush({ items: rows(), total: 15 });
    harness.detectChanges();
    const toggle = el('#status-filter-toggle')!;
    expect(toggle.getAttribute('aria-label')).toContain(toggle.textContent!.trim());
    expect(toggle.querySelector('.chevron')!.getAttribute('aria-hidden')).toBe('true');
    toggle.click();
    harness.detectChanges();
    const offboarded = el('#status-option-OFFBOARDED') as HTMLInputElement;
    offboarded.checked = true;
    offboarded.dispatchEvent(new Event('change'));
    await harness.fixture.whenStable();
    expect(url()).toBe('/identity-provider/participants?statuses=OFFBOARDED');
    list().flush({ items: [rows()[2]], total: 1 });
    harness.detectChanges();
    expect(await a11y(root())).toHaveNoViolations();
    const active = el('#status-option-ACTIVE') as HTMLInputElement;
    active.checked = true;
    active.dispatchEvent(new Event('change'));
    await harness.fixture.whenStable();
    expect(url()).toBe('/identity-provider/participants?statuses=ACTIVE&statuses=OFFBOARDED');
    list().flush({ items: [rows()[0], rows()[2]], total: 2 });
    harness.detectChanges();
    const remove = root().querySelector('.chip[data-status="ACTIVE"] button') as HTMLElement;
    expect(remove.getAttribute('aria-label')).toBe('Remove filter Active');
    remove.click();
    await harness.fixture.whenStable();
    expect(url()).toBe('/identity-provider/participants?statuses=OFFBOARDED');
    list().flush({ items: [], total: 0 });
    harness.detectChanges();
    expect(text()).toContain('No participants have the selected status.');
    expect(el('#pager-next')).toBeNull();
    if (!el('#status-filter-options')) {
      el('#status-filter-toggle')!.click();
      harness.detectChanges();
    }
    el('#status-option-ACTIVE')!.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }));
    harness.detectChanges();
    expect(el('#status-filter-options')).toBeNull();
    el('#filter-clear')!.click();
    await harness.fixture.whenStable();
    expect(url()).toBe('/identity-provider/participants');
    await flushList([], 0);
    expect(text()).toContain('There are no participants.');
  });

  it('shows the load error and tries again', async () => {
    await open('/identity-provider/participants');
    list().flush(null, { status: 500, statusText: 'x' });
    harness.detectChanges();
    expect(text()).toContain('The participant list could not be loaded.');
    el('#list-retry')!.click();
    await flushList();
    expect(text()).toContain('Initech Analytics');
  });

  it('opens D1 without a call; Cancel reads the list again with the same filter and page and focuses the row link (OFFB-18 AC3, AC5, AC11)', async () => {
    await open('/identity-provider/participants?statuses=ACTIVE&page=2');
    list().flush({ items: [rows()[0]], total: 11 });
    harness.detectChanges();
    button(row(PID), 'offboard')!.click();
    harness.detectChanges();
    expect(text()).toContain('Off-board Initech Analytics?');
    http.expectNone((r) => r.url.startsWith('/v1/'));
    expect(await a11y(root())).toHaveNoViolations();
    (root().ownerDocument.querySelector('#offb-cancel') as HTMLElement).click();
    harness.detectChanges();
    const again = list();
    expect(again.request.params.getAll('statuses')).toEqual(['ACTIVE']);
    expect(again.request.params.get('page')).toBe('1');
    again.flush({ items: [rows()[0]], total: 11 });
    harness.detectChanges();
    await new Promise((resolve) => setTimeout(resolve, 5));
    expect(document.activeElement?.id).toBe(`org-link-${PID}`);
  });

  it('after a result the list is read again; after a 404 focus goes to the list heading (OFFB-19 AC10, AC11)', async () => {
    await open('/identity-provider/participants');
    await flushList();
    button(row(OFFB), 'repeatOffboard')!.click();
    harness.detectChanges();
    const area = root().ownerDocument.querySelector('#offb-reason') as HTMLTextAreaElement;
    area.value = 'Repeat after the interruption, case GA-2026-114.';
    area.dispatchEvent(new Event('input'));
    harness.detectChanges();
    (root().ownerDocument.querySelector('#offb-submit') as HTMLElement).click();
    http
      .expectOne(`/v1/participants/${OFFB}/offboardings`)
      .flush(
        { type: 'urn:problem-type:simpl:offboarding:resourceNotFound', status: 404 },
        { status: 404, statusText: 'x' },
      );
    harness.detectChanges();
    list().flush({ items: rows(), total: 5 });
    harness.detectChanges();
    (root().ownerDocument.querySelector('#offb-close') as HTMLElement).click();
    harness.detectChanges();
    list().flush({ items: rows().filter((p) => p.id !== OFFB), total: 4 });
    harness.detectChanges();
    await new Promise((resolve) => setTimeout(resolve, 5));
    expect(row(OFFB)).toBeNull();
    expect(document.activeElement?.id).toBe('participants-heading');
  });

  it('focuses the list heading when it arrives from a detail page whose participant is gone', async () => {
    await open('/identity-provider/participants');
    TestBed.inject(ListStateService).pendingFocusParticipantId = '';
    await flushList();
    await new Promise((resolve) => setTimeout(resolve, 5));
    expect(document.activeElement?.id).toBe('participants-heading');
    void attempt;
  });
});

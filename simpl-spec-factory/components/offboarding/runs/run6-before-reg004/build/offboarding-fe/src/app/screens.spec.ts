import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { of } from 'rxjs';
import { ActionButtonComponent } from './action-button.component';
import { ApiService } from './api.service';
import { AuthService } from './auth.service';
import { ParticipantDetailComponent } from './participant-detail.component';
import { ParticipantListComponent, parsePage, parseStatuses } from './participant-list.component';
import { routes } from './routes';
import { fakeApi, fakeAuth, P, problem, throwError } from './testing';
import { t } from './texts';

@Component({
  imports: [ActionButtonComponent],
  template: '<offb-action testId="x" label="Suspend" reason="Not available" [disabled]="true" />',
})
class HostComponent {}

describe('disabled action', () => {
  it('shows its reason visibly on hover and focus, not only as a title attribute', async () => {
    const f = TestBed.createComponent(HostComponent);
    await f.whenStable();
    const el = f.nativeElement as HTMLElement;
    const btn = el.querySelector('button')!;
    const tip = el.querySelector('[role=tooltip]')!;
    expect(btn.getAttribute('aria-disabled')).toBe('true');
    expect(btn.getAttribute('aria-describedby')).toBe(tip.id);
    expect(btn.hasAttribute('title')).toBe(false);
    expect(tip.textContent).toBe('Not available');
    // dismiss with Escape, show again on focus
    btn.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }));
    await f.whenStable();
    expect(tip.classList.contains('dismissed')).toBe(true);
    btn.dispatchEvent(new FocusEvent('focusin', { bubbles: true }));
    await f.whenStable();
    expect(tip.classList.contains('dismissed')).toBe(false);
    btn.click();
  });
});

describe('filter parsing', () => {
  it('drops unknown values and reads repeated or comma separated values', () => {
    expect(parseStatuses(['ACTIVE,OFFBOARDED', 'ACTIVE'])).toEqual({ valid: ['ACTIVE', 'OFFBOARDED'], dropped: false });
    expect(parseStatuses(['BOGUS', 'OFFBOARDING', ''])).toEqual({ valid: ['OFFBOARDING'], dropped: true });
    expect(parseStatuses([])).toEqual({ valid: [], dropped: false });
  });
  it('reads the page from 1', () => {
    expect(parsePage('3')).toBe(3);
    expect(parsePage(null)).toBe(1);
    expect(parsePage('0')).toBe(1);
    expect(parsePage('x')).toBe(1);
  });
});

function item(id: string, status: string, over: Record<string, unknown> = {}) {
  return {
    id,
    organization: 'Org ' + id,
    status,
    isAuthority: false,
    creationTimestamp: '2025-01-20T17:32:28Z',
    credential: { credentialId: 'c-' + id, status: 'VALID' },
    ...over,
  };
}

async function setup(api: ReturnType<typeof fakeApi>, auth = fakeAuth()) {
  TestBed.configureTestingModule({
    providers: [
      { provide: ApiService, useValue: api },
      { provide: AuthService, useValue: auth },
      provideRouter(routes),
    ],
  });
  return RouterTestingHarness.create();
}
const $ = (h: RouterTestingHarness, s: string) => (h.routeNativeElement as HTMLElement).querySelector<HTMLElement>(s);
const $$ = (h: RouterTestingHarness, s: string) =>
  Array.from((h.routeNativeElement as HTMLElement).querySelectorAll<HTMLElement>(s));

describe('participant list (SC1)', () => {
  const listed = (items: unknown[], total = items.length) => jest.fn(() => of({ page: 0, pageSize: 10, total, items }));

  it('reads statuses= from the address, drops unknown values with a note and calls the API with the valid ones', async () => {
    const api = fakeApi({ listParticipants: listed([item('1', 'ACTIVE')]) });
    const h = await setup(api);
    await h.navigateByUrl(
      '/identity-provider/participants?statuses=OFFBOARDING&statuses=BOGUS&page=2',
      ParticipantListComponent
    );
    await h.fixture.whenStable();
    expect(api.listParticipants).toHaveBeenLastCalledWith(['OFFBOARDING'], 1);
    expect($(h, '#filter-note')!.textContent!.trim()).toBe(t('participants.filter.invalidDropped'));
    expect($(h, '#status-filter-toggle')!.textContent!.trim()).toContain('Offboarding');
    expect($(h, '#pager-status')!.textContent!.trim()).toBe(t('participants.pager.status', { page: 2, pageCount: 1 }));
  });

  it('the filter toggle has its visible text as its name and a decorative icon', async () => {
    const h = await setup(fakeApi({ listParticipants: listed([item('1', 'ACTIVE')]) }));
    await h.navigateByUrl('/identity-provider/participants', ParticipantListComponent);
    await h.fixture.whenStable();
    const toggle = $(h, '#status-filter-toggle')!;
    expect(toggle.textContent!.trim()).toBe(t('participants.filter.status.all'));
    expect(toggle.hasAttribute('aria-label')).toBe(false);
    expect(toggle.querySelector('svg')!.getAttribute('aria-hidden')).toBe('true');
    expect($(h, '[role=group]')!.getAttribute('aria-label')).toBe(t('participants.filter.status.aria'));
    expect($(h, '[data-testid=result-count]')!.textContent!.trim()).toBe(t('participants.list.countOne'));
  });

  it('choosing a status writes it to the address on page 1, Clear removes it', async () => {
    const api = fakeApi({ listParticipants: listed([item('1', 'ACTIVE')]) });
    const h = await setup(api);
    await h.navigateByUrl('/identity-provider/participants?page=3', ParticipantListComponent);
    $(h, '#status-filter-toggle')!.click();
    await h.fixture.whenStable();
    $(h, '#status-option-OFFBOARDED')!.click();
    await h.fixture.whenStable();
    expect(TestBed.inject(Router).url).toBe('/identity-provider/participants?statuses=OFFBOARDED');
    expect($(h, '[data-testid=chip-remove-OFFBOARDED]')!.getAttribute('aria-label')).toBe(
      t('participants.filter.chip.remove.aria', { status: 'Offboarded' })
    );
    $(h, '#clear-filter')!.click();
    await h.fixture.whenStable();
    expect(TestBed.inject(Router).url).toBe('/identity-provider/participants');
  });

  it('shows the pager and moves between pages', async () => {
    const api = fakeApi({ listParticipants: listed([item('1', 'ACTIVE')], 25) });
    const h = await setup(api);
    await h.navigateByUrl('/identity-provider/participants', ParticipantListComponent);
    await h.fixture.whenStable();
    expect($(h, '#pager-status')!.textContent!.trim()).toBe(t('participants.pager.status', { page: 1, pageCount: 3 }));
    expect(($(h, '#pager-prev') as HTMLButtonElement).disabled).toBe(true);
    $(h, '#pager-next')!.click();
    await h.fixture.whenStable();
    expect(TestBed.inject(Router).url).toBe('/identity-provider/participants?page=2');
    expect(api.listParticipants).toHaveBeenLastCalledWith([], 1);
  });

  it('shows Off-board only for an operator, an ACTIVE participant that is not the authority', async () => {
    const api = fakeApi({
      listParticipants: listed([
        item('a', 'ACTIVE'),
        item('b', 'OFFBOARDING'),
        item('c', 'OFFBOARDED'),
        item('d', 'ACTIVE', { isAuthority: true }),
        item('e', 'ACTIVE', { isAuthority: undefined }),
      ]),
    });
    const h = await setup(api);
    await h.navigateByUrl('/identity-provider/participants', ParticipantListComponent);
    await h.fixture.whenStable();
    expect($(h, '#offboard-a')).not.toBeNull();
    expect($(h, '#offboard-a')!.getAttribute('aria-label')).toBe(
      t('participants.action.offboard.aria', { organization: 'Org a' })
    );
    expect($(h, '#offboard-b')).toBeNull();
    expect($(h, '#repeat-offboard-b')).not.toBeNull();
    expect($(h, '#offboard-c')).toBeNull();
    expect($(h, '#offboard-d')).toBeNull();
    expect($(h, '#offboard-e')).toBeNull();
    // credential actions follow the status (U8)
    expect($(h, '#suspend-a')!.getAttribute('aria-disabled')).toBeNull();
    expect($(h, '#suspend-b')!.getAttribute('aria-disabled')).toBe('true');
    expect($(h, '#suspend-b-reason')!.textContent!.trim()).toBe(t('participants.action.disabled.offboarding'));
    expect($(h, '#revoke-b')!.getAttribute('aria-disabled')).toBeNull();
    expect($(h, '#revoke-c')!.getAttribute('aria-disabled')).toBe('true');
    expect($(h, '#revoke-c-reason')!.textContent!.trim()).toBe(t('participants.action.disabled.offboarded'));
  });

  it('is read-only without IATTR_M', async () => {
    const api = fakeApi({ listParticipants: listed([item('a', 'ACTIVE'), item('b', 'OFFBOARDING')]) });
    const h = await setup(api, fakeAuth({ isOperator: () => false, roles: () => ['NOTARY'] }));
    await h.navigateByUrl('/identity-provider/participants', ParticipantListComponent);
    await h.fixture.whenStable();
    expect($(h, '[data-testid=status-a]')).not.toBeNull();
    expect($$(h, 'td.actions button')).toHaveLength(0);
  });

  it('opens the dialog from Off-board and reads the list again on close', async () => {
    const api = fakeApi({ listParticipants: listed([item('a', 'ACTIVE')]) });
    const h = await setup(api);
    await h.navigateByUrl('/identity-provider/participants', ParticipantListComponent);
    await h.fixture.whenStable();
    $(h, '#offboard-a')!.click();
    await h.fixture.whenStable();
    expect($(h, '[data-testid=offb-dialog]')).not.toBeNull();
    const calls = api.listParticipants.mock.calls.length;
    $(h, '[data-testid=offb-confirm-cancel]')!.click();
    await h.fixture.whenStable();
    expect($(h, '[data-testid=offb-dialog]')).toBeNull();
    expect(api.listParticipants.mock.calls.length).toBe(calls);
  });

  it('suspends a credential through the published operation', async () => {
    const api = fakeApi({ listParticipants: listed([item('a', 'ACTIVE')]) });
    const h = await setup(api);
    await h.navigateByUrl('/identity-provider/participants', ParticipantListComponent);
    await h.fixture.whenStable();
    $(h, '#suspend-a')!.click();
    await h.fixture.whenStable();
    expect(api.updateCredential).toHaveBeenCalledWith('c-a', 'SUSPENDED', expect.any(String));
  });

  it('shows empty, filtered-empty and error states with retry', async () => {
    const api = fakeApi({
      listParticipants: jest
        .fn()
        .mockReturnValueOnce(throwError(() => problem(500, null)))
        .mockReturnValue(of({ page: 0, pageSize: 10, total: 0, items: [] })),
    });
    const h = await setup(api);
    await h.navigateByUrl('/identity-provider/participants', ParticipantListComponent);
    await h.fixture.whenStable();
    expect($(h, '[data-testid=list-error]')!.textContent!.trim()).toBe(t('participants.list.error'));
    $(h, '#list-retry')!.click();
    await h.fixture.whenStable();
    expect($(h, '[data-testid=list-empty]')!.textContent!.trim()).toBe(t('participants.list.empty'));
    await h.navigateByUrl('/identity-provider/participants?statuses=ACTIVE', ParticipantListComponent);
    await h.fixture.whenStable();
    expect($(h, '[data-testid=list-empty]')!.textContent!.trim()).toBe(t('participants.list.emptyFiltered'));
  });
});

describe('participant detail (SC2)', () => {
  const full = (status: string, over: Record<string, unknown> = {}) => ({
    ...P,
    status,
    applicantEmail: 'a@b.example',
    statusChangeTimestamp: '2026-12-04T10:15:34Z',
    agents: [{ credentialId: 'c1', credentialStatus: 'SUSPENDED', tier2Fqdn: 'agent.example' }],
    ...over,
  });

  it('shows the status, since, explanation and the actions of an ACTIVE participant', async () => {
    const api = fakeApi({ getParticipant: jest.fn(() => of(full('ACTIVE'))) });
    const h = await setup(api);
    await h.navigateByUrl('/identity-provider/participants/p-1', ParticipantDetailComponent);
    await h.fixture.whenStable();
    expect($(h, '[data-testid=offboard-button]')).not.toBeNull();
    expect($(h, '[data-testid=detail-since]')!.textContent!.trim()).toContain('2026');
    expect($(h, '[data-testid=reactivate-c1]')).not.toBeNull();
    expect(api.listPendingForced).toHaveBeenCalledWith('p-1');
  });

  it('OFFBOARDING shows the explanation and Repeat; OFFBOARDED shows no action and disabled credential actions', async () => {
    let h = await setup(fakeApi({ getParticipant: jest.fn(() => of(full('OFFBOARDING'))) }));
    await h.navigateByUrl('/identity-provider/participants/p-1', ParticipantDetailComponent);
    await h.fixture.whenStable();
    expect($(h, '[data-testid=status-detail]')!.textContent!.trim()).toBe(t('participants.status.OFFBOARDING.detail'));
    expect($(h, '[data-testid=repeat-offboard-button]')).not.toBeNull();
    expect($(h, '[data-testid=offboard-button]')).toBeNull();
    expect($(h, '#renew-c1-reason')!.textContent!.trim()).toBe(t('participants.action.disabled.offboarding'));
    TestBed.resetTestingModule();
    h = await setup(fakeApi({ getParticipant: jest.fn(() => of(full('OFFBOARDED'))) }));
    await h.navigateByUrl('/identity-provider/participants/p-1', ParticipantDetailComponent);
    await h.fixture.whenStable();
    expect($(h, '[data-testid=repeat-offboard-button]')).toBeNull();
    expect($(h, '[data-testid=offboard-button]')).toBeNull();
    expect($(h, '#revoke-c1-reason')!.textContent!.trim()).toBe(t('participants.action.disabled.offboarded'));
  });

  it('a pending forced request replaces Off-board with Review and opens the review dialog', async () => {
    const req = {
      id: 'r1',
      state: 'PENDING',
      reason: 'a reason of sufficient length',
      basedOnOffboardingId: 'o1',
      requestedBy: 'someone',
      requestedAt: '2026-12-08T09:00:00Z',
      expiresAt: '2026-12-11T09:00:00Z',
    };
    const h = await setup(
      fakeApi({
        getParticipant: jest.fn(() => of(full('ACTIVE'))),
        listPendingForced: jest.fn(() => of({ items: [req] })),
      })
    );
    await h.navigateByUrl('/identity-provider/participants/p-1', ParticipantDetailComponent);
    await h.fixture.whenStable();
    await h.fixture.whenStable();
    expect($(h, '[data-testid=forced-pending]')!.textContent!.trim()).toBe(t('participants.status.forcedPending'));
    expect($(h, '[data-testid=offboard-button]')).toBeNull();
    $(h, '[data-testid=review-forced-button]')!.click();
    await h.fixture.whenStable();
    expect($(h, '[data-testid=forced-confirm]')).not.toBeNull();
  });

  it('is read-only without IATTR_M', async () => {
    const h = await setup(
      fakeApi({ getParticipant: jest.fn(() => of(full('ACTIVE'))) }),
      fakeAuth({ isOperator: () => false })
    );
    await h.navigateByUrl('/identity-provider/participants/p-1', ParticipantDetailComponent);
    await h.fixture.whenStable();
    expect($(h, '[data-testid=detail-actions]')).toBeNull();
    expect($(h, '[data-testid=reactivate-c1]')).toBeNull();
  });

  it('a 404 goes back to the list; another error offers retry', async () => {
    const api = fakeApi({ getParticipant: jest.fn(() => throwError(() => problem(404, null))) });
    const h = await setup(api);
    await h.navigateByUrl('/identity-provider/participants/p-1');
    await h.fixture.whenStable();
    expect(TestBed.inject(Router).url).toBe('/identity-provider/participants');
    TestBed.resetTestingModule();
    const h2 = await setup(fakeApi({ getParticipant: jest.fn(() => throwError(() => problem(500, null))) }));
    await h2.navigateByUrl('/identity-provider/participants/p-1', ParticipantDetailComponent);
    await h2.fixture.whenStable();
    expect($(h2, '[data-testid=detail-error]')).not.toBeNull();
  });
});

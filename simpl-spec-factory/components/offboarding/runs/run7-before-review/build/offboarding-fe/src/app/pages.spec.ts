import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { of, throwError } from 'rxjs';
import { ApiService } from './api.service';
import { SESSION } from './auth.service';
import { OFFBOARDING_ROUTES } from './offboarding.routes';
import { ParticipantDetailComponent } from './participant-detail.component';
import { ParticipantListComponent } from './participant-list.component';
import { REASON, axeViolations, attempt, fakeApi, forcedRequest, page, participant, problem, session } from './testing';
import { AppComponent } from './app.component';

const LIST = '/identity-provider/participants';
const wait = async (h: RouterTestingHarness) => {
  for (let i = 0; i < 3; i++) {
    h.detectChanges();
    await h.fixture.whenStable();
    await new Promise((r) => setTimeout(r, 0));
  }
  h.detectChanges();
};
const root = (h: RouterTestingHarness) => h.routeNativeElement as HTMLElement;
const txt = (h: RouterTestingHarness) => root(h).textContent!.replace(/\s+/g, ' ');
const btn = (h: RouterTestingHarness, name: string | RegExp, scope: Element = root(h)) =>
  Array.from(scope.querySelectorAll('button')).find((b) =>
    typeof name === 'string' ? b.textContent!.trim() === name : name.test(b.textContent!.trim()),
  ) as HTMLButtonElement | undefined;

async function start(url: string, component: any, roles = ['IATTR_M'], over: Record<string, any> = {}) {
  const api = fakeApi(over);
  TestBed.configureTestingModule({
    providers: [
      provideRouter(OFFBOARDING_ROUTES),
      { provide: ApiService, useValue: api },
      { provide: SESSION, useValue: session(roles) },
    ],
  });
  const harness = await RouterTestingHarness.create();
  await harness.navigateByUrl(url, component);
  await wait(harness);
  return { harness, api };
}

describe('SC1 participant list', () => {
  const rows = [
    participant({ id: 'a-1', organization: 'Active Org', status: 'ACTIVE' }),
    participant({
      id: 'b-2',
      organization: 'Half Org',
      status: 'OFFBOARDING',
      credential: { credentialId: 'c2', status: 'SUSPENDED' },
    }),
    participant({ id: 'c-3', organization: 'Gone Org', status: 'OFFBOARDED' }),
    participant({ id: 'd-4', organization: 'Authority Org', status: 'ACTIVE', isAuthority: true }),
    participant({ id: 'e-5', organization: 'Unknown Org', status: 'ACTIVE', isAuthority: undefined }),
  ];
  const listOver = { listParticipants: () => of(page(rows, 25)) };

  it('reads the list with page 0 and size 10 and shows the columns, status and count (OFFB-20 AC1, AC3, AC5)', async () => {
    const { harness, api } = await start(LIST, ParticipantListComponent, ['IATTR_M'], listOver);
    expect(api.listParticipants).toHaveBeenCalledWith([], 1);
    const t = txt(harness);
    for (const h of [
      'Participants',
      'Organisation',
      'Participant id',
      'Created on',
      'Status',
      'Actions',
      '25 participants',
    ]) {
      expect(t).toContain(h);
    }
    const status = (id: string) => root(harness).querySelector(`tr[data-participant-id="${id}"] .badge`)!.textContent;
    expect([status('a-1'), status('b-2'), status('c-3')]).toEqual(['Active', 'Offboarding', 'Offboarded']);
    expect(root(harness).querySelector('tr[data-participant-id="b-2"]')!.textContent).toContain('Not finished');
    expect(root(harness).querySelector('.count')!.getAttribute('aria-live')).toBe('polite');
  });

  it('shows the singular count', async () => {
    const { harness } = await start(LIST, ParticipantListComponent, ['IATTR_M'], {
      listParticipants: () => of(page([participant()], 1)),
    });
    expect(root(harness).querySelector('.count')!.textContent).toBe('1 participant');
  });

  it('shows Off-board only for an active participant that is not the authority, Repeat for OFFBOARDING (OFFB-18 AC1, AC6, AC7)', async () => {
    const { harness } = await start(LIST, ParticipantListComponent, ['IATTR_M'], listOver);
    const row = (id: string) => root(harness).querySelector(`tr[data-participant-id="${id}"]`)!;
    expect(row('a-1').querySelector('button[aria-label="Off-board Active Org"]')).not.toBeNull();
    expect(row('b-2').querySelector('button[aria-label="Repeat off-boarding of Half Org"]')).not.toBeNull();
    expect(row('b-2').textContent).not.toMatch(/Off-board(?! )/);
    for (const id of ['c-3', 'd-4', 'e-5']) {
      expect(row(id).querySelector('button[aria-label^="Off-board"]')).toBeNull();
      expect(row(id).querySelector('button[aria-label^="Repeat"]')).toBeNull();
    }
  });

  it('gives the row actions an accessible name that contains the visible text (WCAG 2.5.3)', async () => {
    const { harness } = await start(LIST, ParticipantListComponent, ['IATTR_M'], listOver);
    for (const b of Array.from(root(harness).querySelectorAll('tbody button'))) {
      const label = b.getAttribute('aria-label');
      if (label) expect(label.toLowerCase()).toContain(b.textContent!.trim().toLowerCase());
    }
  });

  it('gives a read-only user the status and filter but no action (OFFB-20 AC1, U23)', async () => {
    const { harness } = await start(LIST, ParticipantListComponent, ['NOTARY'], listOver);
    expect(root(harness).querySelectorAll('tbody button')).toHaveLength(0);
    expect(txt(harness)).toContain('Offboarding');
    expect(root(harness).querySelector('#status-filter-toggle')).not.toBeNull();
  });

  it('shows the Offboarding reasons visibly on keyboard focus, and Revoke stays available (OFFB-20 AC8)', async () => {
    const { harness } = await start(LIST, ParticipantListComponent, ['IATTR_M'], listOver);
    const row = root(harness).querySelector('tr[data-participant-id="b-2"]')!;
    const revoke = btn(harness, 'Revoke', row)!;
    expect(revoke.getAttribute('aria-disabled')).toBeNull();
    const reactivate = btn(harness, 'Re-activate', row)!;
    const suspend = btn(harness, 'Suspend', row)!;
    for (const b of [reactivate, suspend]) {
      expect(b.getAttribute('aria-disabled')).toBe('true');
      const tip = document.getElementById(b.getAttribute('aria-describedby')!)!;
      expect(tip.hidden).toBe(true);
      b.focus();
      await wait(harness);
      expect(tip.hidden).toBe(false);
      expect(tip.textContent).toBe('Not available while the off-boarding is not finished.');
    }
  });

  it('shows the Offboarded reason on all credential actions (OFFB-20 AC9)', async () => {
    const { harness } = await start(LIST, ParticipantListComponent, ['IATTR_M'], listOver);
    const row = root(harness).querySelector('tr[data-participant-id="c-3"]')!;
    for (const name of ['Revoke', 'Suspend', 'Re-activate']) {
      const b = btn(harness, name, row)!;
      expect(b.getAttribute('aria-disabled')).toBe('true');
      expect(document.getElementById(b.getAttribute('aria-describedby')!)!.textContent).toBe(
        'Not available: the participant is offboarded.',
      );
    }
  });

  it('shows the padlock by the credential of an active row and calls the Identity Provider (U20)', async () => {
    const { harness, api } = await start(LIST, ParticipantListComponent, ['IATTR_M'], listOver);
    const row = root(harness).querySelector('tr[data-participant-id="a-1"]')!;
    expect(btn(harness, 'Re-activate', row)).toBeUndefined();
    btn(harness, 'Suspend', row)!.click();
    await wait(harness);
    expect(api.setCredentialStatus).toHaveBeenCalledWith('zCred1', 'SUSPENDED', expect.any(String));
    btn(harness, 'Revoke', row)!.click();
    await wait(harness);
    expect(api.setCredentialStatus).toHaveBeenCalledWith('zCred1', 'REVOKED', expect.any(String));
    expect(api.listParticipants.mock.calls.length).toBeGreaterThan(2);
  });

  it('has a filter toggle whose accessible name is its visible text and a chevron that is not text (REG-003, WCAG 2.5.3)', async () => {
    const { harness } = await start(LIST, ParticipantListComponent, ['IATTR_M'], listOver);
    const toggle = root(harness).querySelector('#status-filter-toggle')!;
    expect(toggle.hasAttribute('aria-label')).toBe(false);
    expect(toggle.hasAttribute('aria-labelledby')).toBe(false);
    expect(toggle.textContent!.trim()).toBe('All statuses');
    const chevron = toggle.querySelector('svg')!;
    expect(chevron.getAttribute('aria-hidden')).toBe('true');
    expect(chevron.textContent!.trim()).toBe('');
  });

  it('reads the filter and page from the address, drops unknown values with a note (OFFB-20 AC10, AC11, U9)', async () => {
    const { harness, api } = await start(
      `${LIST}?statuses=OFFBOARDING,SUSPENDED&statuses=OFFBOARDED&page=2`,
      ParticipantListComponent,
      ['IATTR_M'],
      listOver,
    );
    expect(api.listParticipants).toHaveBeenCalledWith(['OFFBOARDING', 'OFFBOARDED'], 2);
    expect(txt(harness)).toContain('A status in the page address was not known and has been ignored.');
    expect(txt(harness)).toContain('Page 2 of 3');
    expect(root(harness).querySelector('#status-filter-toggle')!.textContent).toContain('Offboarding, Offboarded');
    const remove = Array.from(root(harness).querySelectorAll('.chip-remove')).map((b) => b.getAttribute('aria-label'));
    expect(remove).toEqual(['Remove filter Offboarding', 'Remove filter Offboarded']);
  });

  it('shows no note for a clean address', async () => {
    const { harness } = await start(`${LIST}?statuses=ACTIVE`, ParticipantListComponent, ['IATTR_M'], listOver);
    expect(root(harness).querySelector('#filter-dropped')).toBeNull();
  });

  it('keeps the filter in the address, returns to page 1 on a change, and clears it (OFFB-20 AC4, AC6, AC7, U22)', async () => {
    const { harness, api } = await start(`${LIST}?page=2`, ParticipantListComponent, ['IATTR_M'], listOver);
    const router = TestBed.inject(Router);
    (root(harness).querySelector('#status-filter-toggle') as HTMLElement).click();
    await wait(harness);
    const boxes = Array.from(root(harness).querySelectorAll<HTMLInputElement>('#status-filter-panel input'));
    expect(boxes).toHaveLength(3);
    boxes[0].click();
    await wait(harness);
    expect(router.url).toBe(`${LIST}?statuses=ACTIVE`);
    root(harness).querySelectorAll<HTMLInputElement>('#status-filter-panel input')[1].click();
    await wait(harness);
    expect(router.url).toBe(`${LIST}?statuses=ACTIVE,OFFBOARDING`);
    expect(api.listParticipants).toHaveBeenLastCalledWith(['ACTIVE', 'OFFBOARDING'], 1);
    btn(harness, 'Clear filter')!.click();
    await wait(harness);
    expect(router.url).toBe(LIST);
    expect(btn(harness, 'Clear filter')).toBeUndefined();
    expect(root(harness).querySelector('#status-filter-panel')).not.toBeNull();
    root(harness).querySelectorAll<HTMLInputElement>('#status-filter-panel input')[2].click();
    await wait(harness);
    (root(harness).querySelector('.chip-remove') as HTMLElement).click();
    await wait(harness);
    expect(router.url).toBe(LIST);
  });

  it('pages with Previous and Next, counted from 1 on screen and in the address (U22, U24)', async () => {
    const { harness, api } = await start(LIST, ParticipantListComponent, ['IATTR_M'], listOver);
    const router = TestBed.inject(Router);
    expect(btn(harness, 'Previous')!.disabled).toBe(true);
    expect(txt(harness)).toContain('Page 1 of 3');
    btn(harness, 'Next')!.click();
    await wait(harness);
    expect(router.url).toBe(`${LIST}?page=2`);
    expect(api.listParticipants).toHaveBeenLastCalledWith([], 2);
    btn(harness, 'Previous')!.click();
    await wait(harness);
    expect(router.url).toBe(LIST);
  });

  it('goes to the last page when the page asked for is beyond it', async () => {
    const { harness } = await start(`${LIST}?page=9`, ParticipantListComponent, ['IATTR_M'], listOver);
    expect(TestBed.inject(Router).url).toBe(`${LIST}?page=3`);
    expect(txt(harness)).toContain('Page 3 of 3');
  });

  it('shows no pager and the right text for an empty list, with and without a filter', async () => {
    const a = await start(LIST, ParticipantListComponent, ['IATTR_M'], { listParticipants: () => of(page([], 0)) });
    expect(txt(a.harness)).toContain('There are no participants.');
    expect(root(a.harness).querySelector('.pager')).toBeNull();
    TestBed.resetTestingModule();
    const b = await start(`${LIST}?statuses=OFFBOARDED`, ParticipantListComponent, ['IATTR_M'], {
      listParticipants: () => of(page([], 0)),
    });
    expect(txt(b.harness)).toContain('No participants have the selected status.');
    expect(btn(b.harness, 'Clear filter')).toBeDefined();
  });

  it('shows the load error with a retry that repeats the call', async () => {
    let fail = true;
    const { harness, api } = await start(LIST, ParticipantListComponent, ['IATTR_M'], {
      listParticipants: () => (fail ? throwError(() => problem(503, 'dependencyUnavailable')) : of(page(rows, 5))),
    });
    expect(txt(harness)).toContain('The participant list could not be loaded.');
    fail = false;
    btn(harness, 'Try again')!.click();
    await wait(harness);
    expect(api.listParticipants).toHaveBeenCalledTimes(2);
    expect(txt(harness)).toContain('Active Org');
  });

  it('opens the dialog from Off-board without a call, makes the list inert, and reads the list again with focus on the organisation link after Close (OFFB-18 AC3, AC11, OFFB-19 AC11)', async () => {
    const { harness, api } = await start(LIST, ParticipantListComponent, ['IATTR_M'], listOver);
    (root(harness).querySelector('button[aria-label="Off-board Active Org"]') as HTMLElement).click();
    await wait(harness);
    expect(root(harness).querySelector('[role=dialog]')).not.toBeNull();
    expect(root(harness).querySelector('div[inert]')).not.toBeNull();
    expect(api.offboard).not.toHaveBeenCalled();
    const ta = root(harness).querySelector('textarea') as HTMLTextAreaElement;
    ta.value = REASON;
    ta.dispatchEvent(new Event('input'));
    await wait(harness);
    btn(harness, 'Off-board', root(harness).querySelector('[role=dialog]')!)!.click();
    await wait(harness);
    expect(api.offboard).toHaveBeenCalledWith('a-1', REASON);
    const reads = api.listParticipants.mock.calls.length;
    btn(harness, 'Close')!.click();
    await wait(harness);
    expect(api.listParticipants.mock.calls.length).toBe(reads + 1);
    expect(root(harness).querySelector('[role=dialog]')).toBeNull();
    expect(document.activeElement).toBe(root(harness).querySelector('#org-a-1'));
  });

  it('puts focus back on the opener after Cancel, and on the list heading when the participant is gone (404)', async () => {
    const { harness } = await start(LIST, ParticipantListComponent, ['IATTR_M'], {
      ...listOver,
      offboard: () => throwError(() => problem(404, 'resourceNotFound')),
      rereadParticipant: () => throwError(() => problem(404, 'resourceNotFound')),
    });
    const opener = root(harness).querySelector('button[aria-label="Off-board Active Org"]') as HTMLElement;
    opener.focus();
    opener.click();
    await wait(harness);
    btn(harness, 'Cancel')!.click();
    await wait(harness);
    expect(document.activeElement).toBe(opener);
    opener.click();
    await wait(harness);
    const ta = root(harness).querySelector('textarea') as HTMLTextAreaElement;
    ta.value = REASON;
    ta.dispatchEvent(new Event('input'));
    await wait(harness);
    btn(harness, 'Off-board', root(harness).querySelector('[role=dialog]')!)!.click();
    await wait(harness);
    btn(harness, 'Close')!.click();
    await wait(harness);
    expect(document.activeElement).toBe(root(harness).querySelector('#list-heading'));
  });

  it('leads to the Keycloak login when the dialog closes after a 401 (D129)', async () => {
    const s = session();
    const api = fakeApi({ ...listOver, offboard: () => throwError(() => problem(401, 'authenticationRequired')) });
    TestBed.configureTestingModule({
      providers: [
        provideRouter(OFFBOARDING_ROUTES),
        { provide: ApiService, useValue: api },
        { provide: SESSION, useValue: s },
      ],
    });
    const harness = await RouterTestingHarness.create();
    await harness.navigateByUrl(LIST, ParticipantListComponent);
    await wait(harness);
    (root(harness).querySelector('button[aria-label="Off-board Active Org"]') as HTMLElement).click();
    await wait(harness);
    const ta = root(harness).querySelector('textarea') as HTMLTextAreaElement;
    ta.value = REASON;
    ta.dispatchEvent(new Event('input'));
    await wait(harness);
    btn(harness, 'Off-board', root(harness).querySelector('[role=dialog]')!)!.click();
    await wait(harness);
    btn(harness, 'Close')!.click();
    await wait(harness);
    expect(s.login).toHaveBeenCalledWith({ redirectUri: window.location.href });
  });

  it('has no axe violations in the list, the open filter and the read-only list', async () => {
    const a = await start(`${LIST}?statuses=ACTIVE`, ParticipantListComponent, ['IATTR_M'], listOver);
    (root(a.harness).querySelector('#status-filter-toggle') as HTMLElement).click();
    await wait(a.harness);
    expect(await axeViolations(root(a.harness))).toEqual([]);
    TestBed.resetTestingModule();
    const b = await start(LIST, ParticipantListComponent, ['NOTARY'], listOver);
    expect(await axeViolations(root(b.harness))).toEqual([]);
  });

  it('has no axe violations with a dialog open over the list', async () => {
    const { harness } = await start(LIST, ParticipantListComponent, ['IATTR_M'], listOver);
    (root(harness).querySelector('button[aria-label="Off-board Active Org"]') as HTMLElement).click();
    await wait(harness);
    expect(await axeViolations(root(harness))).toEqual([]);
  });
});

describe('SC2 participant detail', () => {
  const DETAIL = `${LIST}/5a0e0000-0000-4000-8000-000000000001`;

  it('shows the fields, status and since when, and Off-board next to the credential actions (OFFB-18 AC2, OFFB-20 AC2)', async () => {
    const { harness, api } = await start(DETAIL, ParticipantDetailComponent);
    expect(api.getParticipant).toHaveBeenCalledWith('5a0e0000-0000-4000-8000-000000000001');
    const t = txt(harness);
    for (const s of [
      'Acme Data',
      'ops@acme.example',
      'Contact e-mail',
      'Status',
      'Active',
      'Status since',
      'Credentials',
    ]) {
      expect(t).toContain(s);
    }
    expect(btn(harness, 'Off-board')).toBeDefined();
    for (const name of ['Revoke', 'Suspend', 'Re-activate', 'Renew']) {
      expect(btn(harness, name)).toBeDefined();
    }
    expect(btn(harness, 'Repeat off-boarding')).toBeUndefined();
  });

  it('shows no action to a read-only user but the status (OFFB-20 AC2)', async () => {
    const { harness, api } = await start(DETAIL, ParticipantDetailComponent, ['NOTARY']);
    expect(root(harness).querySelectorAll('button')).toHaveLength(0);
    expect(txt(harness)).toContain('Active');
    expect(api.listPendingForcedRequests).not.toHaveBeenCalled();
  });

  it('explains Offboarding as not final, with Repeat off-boarding and the reasons (OFFB-20 AC5, AC8)', async () => {
    const { harness } = await start(DETAIL, ParticipantDetailComponent, ['IATTR_M'], {
      getParticipant: () => of(participant({ status: 'OFFBOARDING' })),
    });
    expect(txt(harness)).toContain(
      'The off-boarding is not finished. The participant gets no new credentials. Repeat the off-boarding to complete it.',
    );
    expect(btn(harness, 'Repeat off-boarding')).toBeDefined();
    expect(btn(harness, 'Off-board')).toBeUndefined();
    expect(btn(harness, 'Revoke')!.getAttribute('aria-disabled')).toBeNull();
    for (const name of ['Suspend', 'Re-activate', 'Renew']) {
      const b = btn(harness, name)!;
      expect(b.getAttribute('aria-disabled')).toBe('true');
      expect(document.getElementById(b.getAttribute('aria-describedby')!)!.textContent).toBe(
        'Not available while the off-boarding is not finished.',
      );
    }
  });

  it('explains Offboarded as final and shows no off-boarding action (OFFB-18 AC6, OFFB-20 AC9)', async () => {
    const { harness } = await start(DETAIL, ParticipantDetailComponent, ['IATTR_M'], {
      getParticipant: () => of(participant({ status: 'OFFBOARDED' })),
    });
    expect(txt(harness)).toContain('Final. The participant has left the data space and cannot be reactivated.');
    expect(btn(harness, 'Off-board')).toBeUndefined();
    expect(btn(harness, 'Repeat off-boarding')).toBeUndefined();
    for (const name of ['Revoke', 'Suspend', 'Re-activate', 'Renew']) {
      expect(btn(harness, name)!.getAttribute('aria-disabled')).toBe('true');
    }
  });

  it('shows no Off-board for the governance authority or an answer without isAuthority (OFFB-18 AC6, m10)', async () => {
    for (const isAuthority of [true, undefined]) {
      TestBed.resetTestingModule();
      const { harness } = await start(DETAIL, ParticipantDetailComponent, ['IATTR_M'], {
        getParticipant: () => of(participant({ isAuthority })),
      });
      expect(btn(harness, 'Off-board')).toBeUndefined();
    }
  });

  it('shows the pending forced request and Review forced off-boarding instead of Off-board (OFFB-27 AC3)', async () => {
    const { harness, api } = await start(DETAIL, ParticipantDetailComponent, ['IATTR_M'], {
      listPendingForcedRequests: () => of([forcedRequest()]),
    });
    expect(api.listPendingForcedRequests).toHaveBeenCalled();
    expect(txt(harness)).toContain('A forced off-boarding waits for a second operator to confirm it.');
    expect(btn(harness, 'Off-board')).toBeUndefined();
    const review = btn(harness, 'Review forced off-boarding')!;
    expect(review.getAttribute('aria-label')).toBe('Review forced off-boarding of Acme Data');
    review.click();
    await wait(harness);
    expect(txt(harness)).toContain('Forced off-boarding of Acme Data');
    expect(btn(harness, 'Confirm forced off-boarding')).toBeDefined();
    expect(await axeViolations(root(harness))).toEqual([]);
    btn(harness, 'Close', root(harness).querySelector('[role=dialog]')!)!.click();
    await wait(harness);
    expect(document.activeElement).toBe(root(harness).querySelector('#status-heading'));
  });

  it('keeps Off-board when the pending requests cannot be read', async () => {
    const { harness } = await start(DETAIL, ParticipantDetailComponent, ['IATTR_M'], {
      listPendingForcedRequests: () => throwError(() => problem(503, 'dependencyUnavailable')),
    });
    expect(btn(harness, 'Off-board')).toBeDefined();
  });

  it('goes back to the list with the same filter and page (OFFB-20 AC10)', async () => {
    const { harness } = await start(`${DETAIL}?statuses=OFFBOARDING,OFFBOARDED&page=2`, ParticipantDetailComponent);
    const back = root(harness).querySelector('#back-link') as HTMLAnchorElement;
    expect(back.getAttribute('href')).toBe(`${LIST}?statuses=OFFBOARDING,OFFBOARDED&page=2`);
  });

  it('goes to the list when the participant does not exist, and shows the error with a retry otherwise', async () => {
    const { harness } = await start(DETAIL, ParticipantDetailComponent, ['IATTR_M'], {
      getParticipant: () => throwError(() => problem(404, 'resourceNotFound')),
      listParticipants: () => of(page([])),
    });
    await wait(harness);
    expect(TestBed.inject(Router).url).toBe(LIST);
    TestBed.resetTestingModule();
    let fail = true;
    const b = await start(DETAIL, ParticipantDetailComponent, ['IATTR_M'], {
      getParticipant: () => (fail ? throwError(() => problem(500, 'internalError')) : of(participant())),
    });
    expect(txt(b.harness)).toContain('The participant list could not be loaded.');
    fail = false;
    btn(b.harness, 'Try again')!.click();
    await wait(b.harness);
    expect(txt(b.harness)).toContain('Acme Data');
  });

  it('reads the participant again after the dialog closes, with focus on the status heading (OFFB-19 AC11, M20)', async () => {
    const { harness, api } = await start(DETAIL, ParticipantDetailComponent, ['IATTR_M'], {
      offboard: () => of(attempt()),
    });
    btn(harness, 'Off-board')!.click();
    await wait(harness);
    const ta = root(harness).querySelector('textarea') as HTMLTextAreaElement;
    ta.value = REASON;
    ta.dispatchEvent(new Event('input'));
    await wait(harness);
    btn(harness, 'Off-board', root(harness).querySelector('[role=dialog]')!)!.click();
    await wait(harness);
    const reads = api.getParticipant.mock.calls.length;
    btn(harness, 'Close')!.click();
    await wait(harness);
    expect(api.getParticipant.mock.calls.length).toBe(reads + 1);
    expect(document.activeElement).toBe(root(harness).querySelector('#status-heading'));
  });

  it('goes to the list after a 404 in the dialog, to the login after a 401 (U14, D129)', async () => {
    const run = async (status: number, code: string) => {
      const s = session();
      const api = fakeApi({
        offboard: () => throwError(() => problem(status, code)),
        rereadParticipant: () => throwError(() => problem(404, 'resourceNotFound')),
        listParticipants: () => of(page([])),
      });
      TestBed.configureTestingModule({
        providers: [
          provideRouter(OFFBOARDING_ROUTES),
          { provide: ApiService, useValue: api },
          { provide: SESSION, useValue: s },
        ],
      });
      const harness = await RouterTestingHarness.create();
      await harness.navigateByUrl(DETAIL, ParticipantDetailComponent);
      await wait(harness);
      btn(harness, 'Off-board')!.click();
      await wait(harness);
      const ta = root(harness).querySelector('textarea') as HTMLTextAreaElement;
      ta.value = REASON;
      ta.dispatchEvent(new Event('input'));
      await wait(harness);
      btn(harness, 'Off-board', root(harness).querySelector('[role=dialog]')!)!.click();
      await wait(harness);
      btn(harness, 'Close')!.click();
      await wait(harness);
      return s;
    };
    await run(404, 'resourceNotFound');
    expect(TestBed.inject(Router).url).toBe(LIST);
    TestBed.resetTestingModule();
    const s = await run(401, 'authenticationRequired');
    expect(s.login).toHaveBeenCalled();
  });

  it('runs a credential action and reads the participant again', async () => {
    const { harness, api } = await start(DETAIL, ParticipantDetailComponent);
    btn(harness, 'Renew')!.click();
    await wait(harness);
    expect(api.renewCredential).toHaveBeenCalledWith('5a0e0000-0000-4000-8000-000000000001', expect.any(String));
    btn(harness, 'Re-activate')!.click();
    await wait(harness);
    expect(api.setCredentialStatus).toHaveBeenCalledWith('zCred1', 'VALID', expect.any(String));
  });

  it('has no axe violations on the detail page', async () => {
    const { harness } = await start(DETAIL, ParticipantDetailComponent);
    expect(await axeViolations(root(harness))).toEqual([]);
  });
});

describe('AppComponent and routes', () => {
  it('shows the application title and the user with the role (app.user)', () => {
    TestBed.configureTestingModule({
      providers: [
        provideRouter(OFFBOARDING_ROUTES),
        { provide: ApiService, useValue: fakeApi() },
        { provide: SESSION, useValue: session(['IATTR_M']) },
      ],
    });
    const f = TestBed.createComponent(AppComponent);
    f.detectChanges();
    expect(f.nativeElement.textContent).toContain('Identity Provider');
    expect(f.nativeElement.textContent).toContain('operator2 (IATTR_M)');
  });

  it('redirects / and unknown paths to the list', async () => {
    TestBed.configureTestingModule({
      providers: [
        provideRouter(OFFBOARDING_ROUTES),
        { provide: ApiService, useValue: fakeApi() },
        { provide: SESSION, useValue: session() },
      ],
    });
    const harness = await RouterTestingHarness.create();
    await harness.navigateByUrl('/');
    expect(TestBed.inject(Router).url).toBe(LIST);
    await harness.navigateByUrl('/nowhere');
    expect(TestBed.inject(Router).url).toBe(LIST);
  });
});

import { HttpTestingController } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { ListStateService } from '../core/list-state.service';
import { Participant } from '../core/models';
import { PARTICIPANT_ROUTES } from '../remote-routes';
import { FakeAuth, PID, a11y, participant, testProviders } from '../testing/test-support';

const GET = `/tier1/v2/participants/${PID}`;
const FORCED = `/v1/participants/${PID}/forcedOffboardingRequests`;
const PENDING = {
  id: '99999999-8888-4777-8666-555555555555',
  participantId: PID,
  state: 'PENDING',
  reason: 'The agent of the participant is gone for good, case GA-2026-200.',
  basedOnOffboardingId: '11111111-2222-4333-8444-555555555555',
  requestedBy: 'operator2-sub',
  requestedAt: '2026-12-10T09:00:00Z',
  expiresAt: '2026-12-15T09:00:00Z',
};

describe('ParticipantDetailComponent (SC2)', () => {
  let harness: RouterTestingHarness;
  let http: HttpTestingController;
  let auth: FakeAuth;

  async function open(read: Partial<Participant>, manage = true, pending: unknown[] = []): Promise<void> {
    auth = new FakeAuth();
    auth.manage = manage;
    TestBed.configureTestingModule({ providers: [...testProviders(auth), provideRouter(PARTICIPANT_ROUTES)] });
    http = TestBed.inject(HttpTestingController);
    TestBed.inject(ListStateService).save({ statuses: ['ACTIVE'], page: 2 });
    harness = await RouterTestingHarness.create();
    await harness.navigateByUrl(`/identity-provider/participants/${PID}`);
    http.expectOne(GET).flush(participant(read));
    if (manage && (read.status ?? 'ACTIVE') === 'ACTIVE') {
      const req = http.expectOne((r) => r.url === FORCED);
      expect(req.request.params.get('states')).toBe('PENDING');
      req.flush({ items: pending });
    }
    harness.detectChanges();
    await harness.fixture.whenStable();
    harness.detectChanges();
  }

  const root = () => harness.routeNativeElement as HTMLElement;
  const text = () => (root().textContent as string).replace(/\s+/g, ' ');
  const button = (action: string) =>
    root().querySelector(`button[data-action="${action}"]`) as HTMLButtonElement | null;
  const reason = (b: HTMLButtonElement) => {
    b.dispatchEvent(new Event('focus'));
    harness.detectChanges();
    const tip = root().querySelector(`#${b.getAttribute('aria-describedby')}`)!.textContent;
    b.dispatchEvent(new Event('blur'));
    harness.detectChanges();
    return tip;
  };

  afterEach(() => http.verify());

  it('shows an Active participant with status, status since and Off-board next to Revoke and Suspend (OFFB-18 AC2, OFFB-20 AC2)', async () => {
    await open({});
    expect(text()).toContain('Initech Analytics');
    expect(text()).toContain('Status');
    expect(text()).toContain('Active');
    expect(text()).toContain('Status since');
    expect(text()).toContain('contact@initech.example');
    expect(button('offboard')!.getAttribute('aria-label')).toBe('Off-board Initech Analytics');
    expect(button('revoke')).not.toBeNull();
    expect(button('suspend')).not.toBeNull();
    expect(button('renew')!.getAttribute('aria-disabled')).toBeNull();
    expect(root().querySelector('#back-to-participants')!.getAttribute('href')).toBe(
      '/identity-provider/participants?statuses=ACTIVE&page=2',
    );
    expect(await a11y(root())).toHaveNoViolations();
  });

  it('Offboarding: explained as not finished, Repeat offered, Revoke available, the rest disabled with reason (OFFB-18 AC7, OFFB-20 AC8)', async () => {
    await open({ status: 'OFFBOARDING', credential: { credentialId: 'zC', status: 'SUSPENDED' } });
    expect(text()).toContain('The off-boarding is not finished.');
    expect(button('offboard')).toBeNull();
    expect(button('repeatOffboard')!.getAttribute('aria-label')).toBe('Repeat off-boarding of Initech Analytics');
    expect(button('revoke')!.getAttribute('aria-disabled')).toBeNull();
    for (const action of ['suspend', 'reactivate', 'renew']) {
      expect(button(action)!.getAttribute('aria-disabled')).toBe('true');
      expect(reason(button(action)!)).toBe('Not available while the off-boarding is not finished.');
    }
    button('repeatOffboard')!.click();
    harness.detectChanges();
    expect(text()).toContain('Repeat the off-boarding of Initech Analytics?');
    http.expectNone((r) => r.url.includes('/offboardings'));
  });

  it('Offboarded: final, no off-boarding action, all four disabled with reason (OFFB-18 AC6, OFFB-20 AC9)', async () => {
    await open({ status: 'OFFBOARDED', credential: { credentialId: 'zC', status: 'REVOKED' } });
    expect(text()).toContain('Final. The participant has left the data space');
    expect(button('offboard')).toBeNull();
    expect(button('repeatOffboard')).toBeNull();
    for (const action of ['revoke', 'suspend', 'reactivate', 'renew']) {
      expect(reason(button(action)!)).toBe('Not available: the participant is offboarded.');
    }
    expect(await a11y(root())).toHaveNoViolations();
  });

  it('the governance authority gets no Off-board (OFFB-18 AC6)', async () => {
    await open({ isAuthority: true });
    expect(button('offboard')).toBeNull();
  });

  it('a read-only user sees the status and no action (OFFB-20 AC2, U23)', async () => {
    await open({ status: 'OFFBOARDING' }, false);
    expect(text()).toContain('Offboarding');
    expect(root().querySelectorAll('button[data-action]').length).toBe(0);
  });

  it('a pending forced request shows its note and Review replaces Off-board (OFFB-27 AC3)', async () => {
    await open({}, true, [PENDING]);
    expect(text()).toContain('A forced off-boarding waits for a second operator to confirm it.');
    expect(button('offboard')).toBeNull();
    expect(button('reviewForced')!.getAttribute('aria-label')).toBe('Review forced off-boarding of Initech Analytics');
    button('reviewForced')!.click();
    harness.detectChanges();
    http.expectOne(`/v1/participants/${PID}/offboardings/${PENDING.basedOnOffboardingId}`).flush({
      checks: [{ check: 'ACTIVE_CONTRACTS', outcome: 'NOT_POSSIBLE' }],
    });
    harness.detectChanges();
    expect(text()).toContain('operator2-sub asked for a forced off-boarding');
    expect(text()).toContain('Could not be performed');
    expect(await a11y(root())).toHaveNoViolations();
    (root().querySelector('#offb-close') as HTMLElement).click();
    harness.detectChanges();
    http.expectOne(GET).flush(participant());
    http.expectOne((r) => r.url === FORCED).flush({ items: [] });
    harness.detectChanges();
    await new Promise((resolve) => setTimeout(resolve, 5));
    expect(document.activeElement?.id).toBe('status-heading');
  });

  it('a failed forced-request read keeps Off-board', async () => {
    auth = new FakeAuth();
    TestBed.configureTestingModule({ providers: [...testProviders(auth), provideRouter(PARTICIPANT_ROUTES)] });
    http = TestBed.inject(HttpTestingController);
    harness = await RouterTestingHarness.create();
    await harness.navigateByUrl(`/identity-provider/participants/${PID}`);
    http.expectOne(GET).flush(participant());
    http.expectOne((r) => r.url === FORCED).flush(null, { status: 503, statusText: 'x' });
    harness.detectChanges();
    expect(button('offboard')).not.toBeNull();
  });

  it('Cancel of D1 reads the participant again (P6)', async () => {
    await open({});
    button('offboard')!.click();
    harness.detectChanges();
    (root().querySelector('#offb-cancel') as HTMLElement).click();
    harness.detectChanges();
    http.expectOne(GET).flush(participant());
    http.expectOne((r) => r.url === FORCED).flush({ items: [] });
  });

  it('closing a 404 error goes to the participant list with its filter (OFFB-19 AC10)', async () => {
    await open({});
    button('offboard')!.click();
    harness.detectChanges();
    const area = root().querySelector('#offb-reason') as HTMLTextAreaElement;
    area.value = 'Participant asked to leave the data space, case GA-2026-114.';
    area.dispatchEvent(new Event('input'));
    harness.detectChanges();
    (root().querySelector('#offb-submit') as HTMLElement).click();
    http
      .expectOne(`/v1/participants/${PID}/offboardings`)
      .flush(
        { type: 'urn:problem-type:simpl:offboarding:resourceNotFound', status: 404 },
        { status: 404, statusText: 'x' },
      );
    harness.detectChanges();
    expect(text()).toContain('This participant no longer exists.');
    (root().ownerDocument.querySelector('#offb-close') as HTMLElement).click();
    await harness.fixture.whenStable();
    harness.detectChanges();
    await harness.fixture.whenStable();
    expect(TestBed.inject(Router).url).toBe('/identity-provider/participants?statuses=ACTIVE&page=2');
    http.expectOne((r) => r.url === '/tier1/v2/participants').flush({ items: [participant()], total: 11 });
  });

  it('runs Renew and Suspend on the stub and reads again', async () => {
    await open({});
    button('renew')!.click();
    http.expectOne(`/tier1/v2/participants/${PID}/credentials`).flush({});
    http.expectOne(GET).flush(participant());
    http.expectOne((r) => r.url === FORCED).flush({ items: [] });
    harness.detectChanges();
    button('suspend')!.click();
    const patch = http.expectOne('/tier1/v2/credentials/zCred1');
    expect(patch.request.body.status).toBe('SUSPENDED');
    patch.flush(null, { status: 409, statusText: 'x' });
    http.expectOne(GET).flush(participant());
    http.expectOne((r) => r.url === FORCED).flush({ items: [] });
  });

  it('shows a load error with Try again, and a 401 leads to the login', async () => {
    auth = new FakeAuth();
    TestBed.configureTestingModule({ providers: [...testProviders(auth), provideRouter(PARTICIPANT_ROUTES)] });
    http = TestBed.inject(HttpTestingController);
    harness = await RouterTestingHarness.create();
    await harness.navigateByUrl(`/identity-provider/participants/${PID}`);
    http.expectOne(GET).flush(null, { status: 401, statusText: 'x' });
    harness.detectChanges();
    expect(auth.login).toHaveBeenCalled();
    expect(text()).toContain('could not be read');
    (root().querySelector('#detail-retry') as HTMLElement).click();
    http.expectOne(GET).flush(participant({ status: 'OFFBOARDED' }));
    harness.detectChanges();
    expect(text()).toContain('Offboarded');
  });
});

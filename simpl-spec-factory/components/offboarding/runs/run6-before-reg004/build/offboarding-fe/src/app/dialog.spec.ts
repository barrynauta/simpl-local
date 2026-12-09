import { ComponentFixture, TestBed } from '@angular/core/testing';
import { TimeoutError, of } from 'rxjs';
import { ApiService, OFFBOARD_TIMEOUT_MS } from './api.service';
import { AuthService } from './auth.service';
import { Participant } from './models';
import { DialogMode, OffboardDialogComponent } from './offboard-dialog.component';
import { RunningService } from './running.service';
import { attempt, fakeApi, fakeAuth, P, problem, REASON, throwError } from './testing';
import { t } from './texts';

type Api = ReturnType<typeof fakeApi>;

async function open(
  api: Api,
  mode: DialogMode = 'offboard',
  forced: unknown = null,
  auth = fakeAuth(),
  p: Participant = P
) {
  TestBed.configureTestingModule({
    providers: [
      { provide: ApiService, useValue: api },
      { provide: AuthService, useValue: auth },
    ],
  });
  const f = TestBed.createComponent(OffboardDialogComponent);
  f.componentRef.setInput('participant', p);
  f.componentRef.setInput('mode', mode);
  f.componentRef.setInput('forced', forced);
  await f.whenStable();
  return f;
}

const q = (f: ComponentFixture<unknown>, id: string) =>
  (f.nativeElement as HTMLElement).querySelector<HTMLElement>('[data-testid="' + id + '"]');
const text = (f: ComponentFixture<unknown>, id: string) => q(f, id)?.textContent?.trim() ?? '';
const org = { organization: 'ACME Corp' };

async function type(f: ComponentFixture<unknown>, id: string, v: string) {
  const el = q(f, id) as HTMLTextAreaElement;
  el.value = v;
  el.dispatchEvent(new Event('input'));
  await f.whenStable();
}

async function click(f: ComponentFixture<unknown>, id: string) {
  q(f, id)!.click();
  await f.whenStable();
}

async function submit(f: ComponentFixture<unknown>) {
  await type(f, 'offb-reason', REASON);
  await click(f, 'offb-submit');
}

describe('D1 confirmation', () => {
  it('keeps Off-board unusable until the reason is valid, then sends one call', async () => {
    const api = fakeApi();
    const f = await open(api);
    expect(text(f, 'offb-dialog')).toContain(t('offb.confirm.final'));
    await click(f, 'offb-submit');
    expect(api.offboard).not.toHaveBeenCalled();
    expect(text(f, 'offb-reason-error')).toBe(t('offb.confirm.reason.error'));
    await type(f, 'offb-reason', 'a'.repeat(19));
    await click(f, 'offb-submit');
    expect(api.offboard).not.toHaveBeenCalled();
    await type(f, 'offb-reason', ' '.repeat(25));
    await click(f, 'offb-submit');
    expect(api.offboard).not.toHaveBeenCalled();
    await submit(f);
    expect(api.offboard).toHaveBeenCalledTimes(1);
    expect(api.offboard).toHaveBeenCalledWith('p-1', REASON);
  });

  it('Cancel and Escape close without a call', async () => {
    const api = fakeApi();
    const f = await open(api);
    const closed = jest.fn();
    f.componentInstance.closed.subscribe(closed);
    await click(f, 'offb-confirm-cancel');
    q(f, 'offb-dialog')!.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }));
    expect(closed).toHaveBeenCalledTimes(2);
    expect(closed).toHaveBeenCalledWith({ refresh: false, removed: false });
    expect(api.offboard).not.toHaveBeenCalled();
  });

  it('shows the running state without a way out while the call runs', async () => {
    const never = new (jest.requireActual('rxjs').Subject)();
    const api = fakeApi({ offboard: jest.fn(() => never) });
    const f = await open(api);
    await submit(f);
    expect(TestBed.inject(RunningService).running()).toBe(true);
    expect(text(f, 'offb-dialog')).toContain(t('offb.running.body'));
    expect(q(f, 'offb-close')).toBeNull();
    expect(q(f, 'offb-confirm-cancel')).toBeNull();
    const closed = jest.fn();
    f.componentInstance.closed.subscribe(closed);
    q(f, 'offb-dialog')!.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }));
    expect(closed).not.toHaveBeenCalled();
    expect(text(f, 'offb-live')).toBe(t('offb.running.aria'));
    never.next(attempt('COMPLETED'));
    await f.whenStable();
    expect(TestBed.inject(RunningService).running()).toBe(false);
  });

  it('repeat mode uses the repeat texts', async () => {
    const f = await open(fakeApi(), 'repeat', null, fakeAuth(), { ...P, status: 'OFFBOARDING' });
    expect(text(f, 'offb-dialog')).toContain(t('offb.confirmRepeat.intro', org));
    expect(text(f, 'offb-submit')).toBe(t('offb.confirmRepeat.submit'));
  });

  it('uses a 75 second time limit', () => {
    expect(OFFBOARD_TIMEOUT_MS).toBe(75000);
  });
});

describe('D1 results', () => {
  it('COMPLETED: status, counts, e-mail and reference, no address text for NO_ADDRESS', async () => {
    const checks = [
      { check: 'ACTIVE_CONTRACTS' as const, outcome: 'PASSED' as const },
      { check: 'ACTIVE_RESOURCE_DESCRIPTIONS' as const, outcome: 'NOT_APPLICABLE' as const },
    ];
    const api = fakeApi({ offboard: jest.fn(() => of(attempt('COMPLETED', { notification: 'NO_ADDRESS' }, checks))) });
    const f = await open(api);
    await submit(f);
    expect(text(f, 'offb-result-heading')).toBe(t('offb.result.completed.heading', org));
    expect(text(f, 'offb-status-now')).toBe(t('offb.result.statusNow', { status: 'Offboarded' }));
    expect(text(f, 'offb-notification')).toContain(t('offb.result.notification.NO_ADDRESS'));
    expect(text(f, 'offb-reference')).toBe(t('offb.result.reference', { offboardingId: 'att-1' }));
    expect(text(f, 'offb-dialog')).toContain(t('offb.result.revokedCredentials', { revokedCredentials: 2 }));
    expect(text(f, 'offb-dialog')).toContain(t('offb.result.disabledAccounts', { disabledAccounts: 1 }));
    expect(text(f, 'check-ACTIVE_RESOURCE_DESCRIPTIONS')).toContain(
      t('offb.result.outcome.NOT_APPLICABLE.help.ACTIVE_RESOURCE_DESCRIPTIONS')
    );
    expect(q(f, 'offb-notification')!.textContent).not.toMatch(/@/);
  });

  it('COMPLETED after a repeat shows that the checks were not run again', async () => {
    const api = fakeApi({ offboard: jest.fn(() => of(attempt('COMPLETED', { notification: 'SENT' }))) });
    const f = await open(api, 'repeat', null, fakeAuth(), { ...P, status: 'OFFBOARDING' });
    await submit(f);
    expect(text(f, 'offb-checks-notrun')).toBe(t('offb.result.checks.notRun'));
    expect(text(f, 'offb-notification')).toContain(t('offb.result.notification.SENT'));
  });

  it('STOPPED with a failed check: counts, what next, no forced request', async () => {
    const checks = [
      { check: 'ACTIVE_CONTRACTS' as const, outcome: 'FAILED' as const, activeCount: 2 },
      { check: 'ACTIVE_RESOURCE_DESCRIPTIONS' as const, outcome: 'NOT_POSSIBLE' as const },
    ];
    const api = fakeApi({ offboard: jest.fn(() => of(attempt('STOPPED', {}, checks))) });
    const f = await open(api);
    await submit(f);
    expect(text(f, 'offb-result-heading')).toBe(t('offb.result.stopped.heading'));
    expect(text(f, 'check-ACTIVE_CONTRACTS')).toContain(t('offb.result.outcome.FAILED', { activeCount: 2 }));
    expect(text(f, 'check-ACTIVE_RESOURCE_DESCRIPTIONS')).toContain(t('offb.result.outcome.NOT_POSSIBLE'));
    expect(text(f, 'offb-dialog')).toContain(t('offb.result.stopped.next.failed'));
    expect(text(f, 'offb-dialog')).toContain(t('offb.result.stopped.next.notPossible'));
    expect(q(f, 'offb-request-forced')).toBeNull();
    expect(q(f, 'offb-forced-hint')).toBeNull();
    expect(text(f, 'offb-status-now')).toContain('Active');
  });

  it('STOPPED with only NOT_POSSIBLE offers a forced request, which can be sent', async () => {
    const checks = [{ check: 'ACTIVE_CONTRACTS' as const, outcome: 'NOT_POSSIBLE' as const }];
    const api = fakeApi({ offboard: jest.fn(() => of(attempt('STOPPED', {}, checks))) });
    const f = await open(api);
    await submit(f);
    expect(text(f, 'offb-forced-hint')).toBe(t('offb.result.stopped.forcedHint'));
    await click(f, 'offb-request-forced');
    expect(text(f, 'check-ACTIVE_CONTRACTS')).toContain(t('offb.result.outcome.NOT_POSSIBLE'));
    await click(f, 'forced-submit');
    expect(api.createForcedRequest).not.toHaveBeenCalled();
    expect(text(f, 'forced-reason-error')).toBe(t('offb.forced.request.reason.error'));
    await type(f, 'forced-reason', REASON);
    await click(f, 'forced-submit');
    expect(api.createForcedRequest).toHaveBeenCalledWith('p-1', REASON);
    expect(text(f, 'offb-forced-sent')).toBe(t('offb.forced.pending.heading'));
    expect(text(f, 'offb-dialog')).toContain(t('offb.forced.reference', { requestId: 'req-1' }));
  });

  it('the forced request form goes back to the stopped result on Cancel', async () => {
    const checks = [{ check: 'ACTIVE_CONTRACTS' as const, outcome: 'NOT_POSSIBLE' as const }];
    const f = await open(fakeApi({ offboard: jest.fn(() => of(attempt('STOPPED', {}, checks))) }));
    await submit(f);
    await click(f, 'offb-request-forced');
    await click(f, 'forced-cancel');
    expect(text(f, 'offb-result-heading')).toBe(t('offb.result.stopped.heading'));
  });

  it('a refused forced reason (400 naming the reason) stays in the form', async () => {
    const checks = [{ check: 'ACTIVE_CONTRACTS' as const, outcome: 'NOT_POSSIBLE' as const }];
    const api = fakeApi({
      offboard: jest.fn(() => of(attempt('STOPPED', {}, checks))),
      createForcedRequest: jest.fn(() =>
        throwError(() => problem(400, 'invalidInput', { detail: 'reason must not be blank' }))
      ),
    });
    const f = await open(api);
    await submit(f);
    await click(f, 'offb-request-forced');
    await type(f, 'forced-reason', REASON);
    await click(f, 'forced-submit');
    expect(text(f, 'forced-reason-error')).toBe(t('offb.forced.request.reason.error'));
    expect((q(f, 'forced-reason') as HTMLTextAreaElement).value).toBe(REASON);
  });

  it('INTERRUPTED: exact counts, failed counts only above 0, repeat, no e-mail line', async () => {
    const api = fakeApi({
      offboard: jest.fn(() => of(attempt('INTERRUPTED', { failedRevocations: 2, failedAccounts: 0 }))),
    });
    const f = await open(api);
    await submit(f);
    expect(text(f, 'offb-result-heading')).toBe(t('offb.result.interrupted.heading'));
    const all = text(f, 'offb-dialog');
    expect(all).toContain(t('offb.result.failedRevocations', { failedRevocations: 2 }));
    expect(all).not.toContain('Accounts that could not be disabled');
    expect(q(f, 'offb-notification')).toBeNull();
    await click(f, 'offb-repeat');
    expect(text(f, 'offb-submit')).toBe(t('offb.confirmRepeat.submit'));
  });

  it('FORCED: both operators, the reason, status and e-mail', async () => {
    const forcedRequest = { id: 'r', requestedBy: 'op-1', confirmedBy: 'op-2', reason: REASON };
    const api = fakeApi({ offboard: jest.fn(() => of(attempt('FORCED', { forcedRequest }))) });
    const f = await open(api);
    await submit(f);
    const all = text(f, 'offb-dialog');
    expect(text(f, 'offb-result-heading')).toBe(t('offb.result.forced.heading', org));
    expect(all).toContain(t('offb.forced.requestedBy', { requestedBy: 'op-1' }));
    expect(all).toContain(t('offb.forced.confirmedBy', { confirmedBy: 'op-2' }));
    expect(all).toContain(t('offb.forced.reason', { reason: REASON }));
    expect(text(f, 'offb-notification')).toContain(t('offb.result.notification.QUEUED'));
  });

  it('Close asks the caller to read the state again', async () => {
    const f = await open(fakeApi());
    await submit(f);
    const closed = jest.fn();
    f.componentInstance.closed.subscribe(closed);
    await click(f, 'offb-close');
    expect(closed).toHaveBeenCalledWith({ refresh: true, removed: false });
  });
});

describe('D1 errors: one decided text per problem type', () => {
  const cases: [number, string, string, Partial<Participant>][] = [
    [400, 'invalidInput', 'offb.error.invalidInput', {}],
    [401, 'authenticationRequired', 'offb.error.authenticationRequired', {}],
    [403, 'accessDenied', 'offb.error.accessDenied', {}],
    [404, 'resourceNotFound', 'offb.error.resourceNotFound', {}],
    [406, 'notAcceptable', 'offb.error.notAcceptable', {}],
    [405, 'methodNotAllowed', 'offb.error.unknown', {}],
    [409, 'invalidState', 'offb.error.invalidState', {}],
    [409, 'resourceInUse', 'offb.error.resourceInUse', {}],
    [409, 'sameOperator', 'offb.error.sameOperator', {}],
    [413, 'payloadTooLarge', 'offb.error.payloadTooLarge', {}],
    [415, 'unsupportedMediaType', 'offb.error.unsupportedMediaType', {}],
    [500, 'internalError', 'offb.error.internalError', {}],
    [503, 'dependencyUnavailable', 'offb.error.dependencyUnavailable', {}],
  ];

  it.each(cases)('%i %s shows %s', async (status, code, key, reread) => {
    const api = fakeApi({
      offboard: jest.fn(() => throwError(() => problem(status, code))),
      getParticipant: jest.fn(() => of({ ...P, ...reread })),
    });
    const f = await open(api);
    await submit(f);
    expect(text(f, 'offb-error-text')).toBe(t(key, org));
    expect(text(f, 'offb-error-heading')).toBe(t('offb.error.heading'));
    expect(text(f, 'offb-error-reference')).toBe(t('offb.error.reference', { instance: 'urn:uuid:abc' }));
    expect(api.offboard).toHaveBeenCalledTimes(1);
  });

  it('409 invalidState chooses the offboarded and authority texts from the re-read', async () => {
    for (const [reread, key] of [
      [{ status: 'OFFBOARDED' }, 'offb.error.invalidState.offboarded'],
      [{ isAuthority: true }, 'offb.error.invalidState.authority'],
    ] as [Partial<Participant>, string][]) {
      TestBed.resetTestingModule();
      const api = fakeApi({
        offboard: jest.fn(() => throwError(() => problem(409, 'invalidState'))),
        getParticipant: jest.fn(() => of({ ...P, ...reread })),
      });
      const f = await open(api);
      await submit(f);
      expect(text(f, 'offb-error-text')).toBe(t(key, org));
    }
  });

  it('a known status with an unknown problem type shows the unexpected-answer text', async () => {
    for (const err of [problem(500, 'somethingNew'), problem(502, null), problem(400, 'internalError', {})]) {
      TestBed.resetTestingModule();
      const api = fakeApi({ offboard: jest.fn(() => throwError(() => err)) });
      const f = await open(api);
      await submit(f);
      const expected = err.status === 400 ? 'offb.error.internalError' : 'offb.error.unknown';
      expect(text(f, 'offb-error-text')).toBe(t(expected, org));
    }
  });

  it('503 re-reads the status and offers a repeat when it is Offboarding', async () => {
    const api = fakeApi({
      offboard: jest.fn(() => throwError(() => problem(503, 'dependencyUnavailable'))),
      getParticipant: jest.fn(() => of({ ...P, status: 'OFFBOARDING' })),
    });
    const f = await open(api);
    await submit(f);
    expect(api.getParticipant).toHaveBeenCalledWith('p-1');
    expect(text(f, 'offb-error-status')).toBe(t('offb.result.statusNow', { status: 'Offboarding' }));
    expect(q(f, 'offb-repeat')).not.toBeNull();
    expect(TestBed.inject(RunningService).running()).toBe(false);
  });

  it('an unreadable status shows the unreadable text', async () => {
    const api = fakeApi({
      offboard: jest.fn(() => throwError(() => problem(500, 'internalError'))),
      getParticipant: jest.fn(() => throwError(() => problem(503, 'dependencyUnavailable'))),
    });
    const f = await open(api);
    await submit(f);
    expect(text(f, 'offb-error-status')).toBe(t('participants.status.unreadable', org));
  });

  it('the time limit shows the no-answer text, re-reads the status and never retries', async () => {
    const api = fakeApi({ offboard: jest.fn(() => throwError(() => new TimeoutError())) });
    const f = await open(api);
    await submit(f);
    expect(text(f, 'offb-error-text')).toBe(t('offb.error.noAnswer'));
    expect(api.getParticipant).toHaveBeenCalled();
    expect(api.offboard).toHaveBeenCalledTimes(1);
  });

  it('a lost connection (status 0) shows the no-answer text', async () => {
    const api = fakeApi({ offboard: jest.fn(() => throwError(() => problem(0, null))) });
    const f = await open(api);
    await submit(f);
    expect(text(f, 'offb-error-text')).toBe(t('offb.error.noAnswer'));
  });

  it('401 shows no status line and Close goes to the Keycloak login', async () => {
    const auth = fakeAuth();
    const api = fakeApi({ offboard: jest.fn(() => throwError(() => problem(401, 'authenticationRequired'))) });
    const f = await open(api, 'offboard', null, auth);
    await submit(f);
    expect(q(f, 'offb-error-status')).toBeNull();
    expect(api.getParticipant).not.toHaveBeenCalled();
    const closed = jest.fn();
    f.componentInstance.closed.subscribe(closed);
    await click(f, 'offb-close');
    expect(auth.login).toHaveBeenCalledTimes(1);
    expect(closed).not.toHaveBeenCalled();
  });

  it('404 closes with the row removed', async () => {
    const api = fakeApi({ offboard: jest.fn(() => throwError(() => problem(404, 'resourceNotFound'))) });
    const f = await open(api);
    await submit(f);
    const closed = jest.fn();
    f.componentInstance.closed.subscribe(closed);
    await click(f, 'offb-close');
    expect(closed).toHaveBeenCalledWith({ refresh: true, removed: true });
  });

  it('a 400 that refuses the reason goes back to the form with the reason kept', async () => {
    const api = fakeApi({
      offboard: jest.fn(() => throwError(() => problem(400, 'invalidInput', { detail: 'reason is blank' }))),
    });
    const f = await open(api);
    await submit(f);
    expect(text(f, 'offb-reason-error')).toBe(t('offb.confirm.reason.error'));
    expect((q(f, 'offb-reason') as HTMLTextAreaElement).value).toBe(REASON);
  });
});

describe('D2 review', () => {
  const req = {
    id: 'req-9',
    participantId: 'p-1',
    state: 'PENDING',
    reason: REASON,
    basedOnOffboardingId: 'att-0',
    requestedBy: 'other',
    requestedAt: '2026-12-08T09:00:00Z',
    expiresAt: '2026-12-11T09:00:00Z',
  };

  it('another operator sees requester, reason, expiry and the checks that could not be performed, and can confirm', async () => {
    const api = fakeApi();
    const f = await open(api, 'review', req);
    const all = text(f, 'offb-dialog');
    expect(all).toContain('other asked for a forced off-boarding');
    expect(text(f, 'forced-reason-shown')).toBe(t('offb.forced.reason', { reason: REASON }));
    expect(text(f, 'check-ACTIVE_CONTRACTS')).toContain(t('offb.result.outcome.NOT_POSSIBLE'));
    await click(f, 'forced-confirm');
    expect(api.confirmForced).toHaveBeenCalledTimes(1);
    expect(api.confirmForced).toHaveBeenCalledWith('p-1', 'req-9');
    expect(text(f, 'offb-result-heading')).toBe(t('offb.result.forced.heading', org));
  });

  it('the requester gets no confirm button, only Close and Cancel request', async () => {
    const f = await open(fakeApi(), 'review', { ...req, requestedBy: 'me' });
    expect(q(f, 'forced-confirm')).toBeNull();
    expect(text(f, 'forced-own')).toBe(t('offb.forced.review.ownRequest'));
    expect(q(f, 'offb-close')).not.toBeNull();
    expect(q(f, 'forced-cancel-request')).not.toBeNull();
  });

  it('Cancel request ends in the cancelled text', async () => {
    const api = fakeApi();
    const f = await open(api, 'review', req);
    await click(f, 'forced-cancel-request');
    expect(api.cancelForced).toHaveBeenCalledWith('p-1', 'req-9');
    expect(text(f, 'forced-cancelled')).toBe(t('offb.forced.cancelled'));
  });

  it('409 sameOperator and invalidState of a confirmation use the forced texts', async () => {
    for (const [code, key] of [
      ['sameOperator', 'offb.error.sameOperator'],
      ['invalidState', 'offb.error.invalidState.forcedNotPending'],
      ['resourceInUse', 'offb.error.resourceInUse.forced'],
    ]) {
      TestBed.resetTestingModule();
      const f = await open(
        fakeApi({ confirmForced: jest.fn(() => throwError(() => problem(409, code))) }),
        'review',
        req
      );
      await click(f, 'forced-confirm');
      expect(text(f, 'offb-error-text')).toBe(t(key, org));
    }
  });

  it('a failing cancellation shows its error', async () => {
    const f = await open(
      fakeApi({ cancelForced: jest.fn(() => throwError(() => problem(409, 'invalidState'))) }),
      'review',
      req
    );
    await click(f, 'forced-cancel-request');
    expect(text(f, 'offb-error-text')).toBe(t('offb.error.invalidState.forcedNotPending', org));
  });

  it('still opens when the checks cannot be read', async () => {
    const f = await open(
      fakeApi({ getOffboarding: jest.fn(() => throwError(() => problem(500, 'internalError'))) }),
      'review',
      req
    );
    expect(q(f, 'check-ACTIVE_CONTRACTS')).toBeNull();
    expect(q(f, 'forced-confirm')).not.toBeNull();
  });
});

import { HttpTestingController } from '@angular/common/http/testing';
import { ComponentFixture, TestBed, fakeAsync, tick } from '@angular/core/testing';
import { ForcedOffboardingRequest, Offboarding, Participant } from '../core/models';
import { RunningService } from '../core/running.service';
import { FakeAuth, a11y, INSTANCE, PID, REASON, attempt, participant, testProviders } from '../testing/test-support';
import { DialogClose, DialogStart, OffboardingDialogComponent } from './offboarding-dialog.component';

const OFFBOARD_URL = `/v1/participants/${PID}/offboardings`;
const PARTICIPANT_URL = `/tier1/v2/participants/${PID}`;
const REQUEST: ForcedOffboardingRequest = {
  id: '99999999-8888-4777-8666-555555555555',
  participantId: PID,
  state: 'PENDING',
  reason: 'The agent of the participant is gone for good, case GA-2026-200.',
  basedOnOffboardingId: '11111111-2222-4333-8444-555555555555',
  requestedBy: 'operator2-sub',
  requestedAt: '2026-12-10T09:00:00Z',
  expiresAt: '2026-12-15T09:00:00Z',
};

describe('OffboardingDialogComponent (D1, D2)', () => {
  let fixture: ComponentFixture<OffboardingDialogComponent>;
  let http: HttpTestingController;
  let auth: FakeAuth;
  let closed: DialogClose[];
  let changed: number;

  function create(start: DialogStart = 'confirm', request: ForcedOffboardingRequest | null = null): void {
    auth = auth ?? new FakeAuth();
    TestBed.configureTestingModule({ providers: testProviders(auth) });
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(OffboardingDialogComponent);
    fixture.componentRef.setInput('participant', { id: PID, organization: 'Initech Analytics', status: 'ACTIVE' });
    fixture.componentRef.setInput('start', start);
    fixture.componentRef.setInput('forcedRequest', request);
    closed = [];
    changed = 0;
    fixture.componentInstance.closed.subscribe((how) => closed.push(how));
    fixture.componentInstance.changed.subscribe(() => changed++);
    fixture.detectChanges();
  }

  const el = (selector: string) => fixture.nativeElement.querySelector(selector) as HTMLElement | null;
  const text = () => (fixture.nativeElement.textContent as string).replace(/\s+/g, ' ');
  const click = (selector: string) => {
    el(selector)!.click();
    fixture.detectChanges();
  };
  function typeReason(value: string, selector = '#offb-reason'): void {
    const area = el(selector) as HTMLTextAreaElement;
    area.value = value;
    area.dispatchEvent(new Event('input'));
    fixture.detectChanges();
  }
  function confirmWith(reason = REASON): void {
    typeReason(reason);
    click('#offb-submit');
  }
  function answer(body: Offboarding): void {
    http.expectOne(OFFBOARD_URL).flush(body);
    fixture.detectChanges();
  }
  function fail(status: number, code: string | null, url = OFFBOARD_URL): void {
    const body =
      code === null
        ? null
        : {
            type: `urn:problem-type:simpl:offboarding:${code}`,
            title: 't',
            status,
            detail: 'Detail text not for operators',
            instance: INSTANCE,
          };
    http.expectOne(url).flush(body, { status, statusText: 'x' });
    fixture.detectChanges();
  }
  function reRead(read: Partial<Participant> = {}): void {
    http.expectOne(PARTICIPANT_URL).flush(participant(read));
    fixture.detectChanges();
  }

  beforeEach(() => {
    auth = new FakeAuth();
  });
  afterEach(() => http.verify());

  describe('D1.1 confirmation (OFFB-18)', () => {
    it('opens without any call, focus on Cancel, final text described (AC3, M20)', async () => {
      create();
      fixture.componentInstance.ngAfterViewInit();
      expect(text()).toContain('Off-board Initech Analytics?');
      expect(text()).toContain(`Participant id: ${PID}`);
      expect(document.activeElement?.id).toBe('offb-cancel');
      expect(el('#offb-dialog')!.getAttribute('aria-describedby')).toBe('offb-intro offb-final');
      expect((el('#offb-submit') as HTMLButtonElement).disabled).toBe(true);
      expect(await a11y(fixture.nativeElement)).toHaveNoViolations();
    });

    it('keeps confirm disabled for an empty, short or blank reason and shows the linked error on leaving (AC9)', () => {
      create();
      typeReason('too short');
      expect((el('#offb-submit') as HTMLButtonElement).disabled).toBe(true);
      expect(el('#offb-reason-error')).toBeNull();
      el('#offb-reason')!.dispatchEvent(new Event('blur'));
      fixture.detectChanges();
      expect(el('#offb-reason-error')!.textContent).toContain('Give a reason of at least 20 characters.');
      expect(el('#offb-reason')!.getAttribute('aria-describedby')).toContain('offb-reason-error');
      typeReason(' '.repeat(30));
      expect((el('#offb-submit') as HTMLButtonElement).disabled).toBe(true);
      click('#offb-submit');
      http.expectNone(OFFBOARD_URL);
    });

    it('Cancel and Escape close without a call (AC5)', () => {
      create();
      click('#offb-cancel');
      el('#offb-dialog')!.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape' }));
      expect(closed).toEqual(['cancel', 'cancel']);
      http.expectNone(OFFBOARD_URL);
    });

    it('sends one POST with the reason and shows the running state (AC4, AC8, AC10, AC11)', () => {
      create();
      confirmWith();
      fixture.componentInstance.submitOffboarding();
      const req = http.expectOne(OFFBOARD_URL);
      expect(req.request.method).toBe('POST');
      expect(req.request.body).toEqual({ reason: REASON });
      expect(text()).toContain('Off-boarding Initech Analytics');
      expect(text()).toContain('Checking contracts and resource descriptions');
      expect(text()).toContain('Keep this page open until the result is shown.');
      expect(document.activeElement?.id).toBe('offb-dialog');
      expect(TestBed.inject(RunningService).running()).toBe(true);
      el('#offb-dialog')!.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape' }));
      expect(closed).toEqual([]);
      el('#offb-dialog')!.dispatchEvent(new KeyboardEvent('keydown', { key: 'Tab', cancelable: true }));
      expect(document.activeElement?.id).toBe('offb-dialog');
      req.flush(attempt());
      fixture.detectChanges();
      expect(TestBed.inject(RunningService).running()).toBe(false);
      expect(document.activeElement?.id).toBe('offb-heading');
      expect(changed).toBe(1);
    });
  });

  describe('D1.4 to D1.6 results (OFFB-19)', () => {
    it('completed: text, status Offboarded, counts and e-mail state (AC1)', async () => {
      create();
      confirmWith();
      answer(attempt());
      expect(text()).toContain('Initech Analytics is offboarded');
      expect(text()).toContain('Status now: Offboarded');
      expect(text()).toContain('Credentials revoked in this attempt: 2');
      expect(text()).toContain('Accounts disabled in this attempt: 3');
      expect(text()).toContain('Queued for sending');
      expect(text()).toContain('Passed: none found');
      expect(text()).toContain('Attempt reference: 11111111-2222-4333-8444-555555555555');
      expect(await a11y(fixture.nativeElement)).toHaveNoViolations();
      click('#offb-close');
      expect(closed).toEqual(['close']);
    });

    it('completed with NO_ADDRESS tells to inform the participant another way (AC12)', () => {
      create();
      confirmWith();
      answer(attempt({ notification: 'NO_ADDRESS', revokedCredentials: 1, disabledAccounts: 0, checks: [] }));
      expect(text()).toContain('Not sent: the participant has no registered contact address. Inform it another way.');
      expect(text()).toContain('Credentials revoked in this attempt: 1');
      expect(text()).toContain('Accounts disabled in this attempt: 0');
      expect(text()).toContain('Not run again: the checks passed in an earlier attempt.');
    });

    it('stopped with a failed contract check shows the count and only the failed what-next (AC2, AC18, OFFB-27 AC1)', () => {
      create();
      confirmWith();
      answer(
        attempt({
          result: 'STOPPED',
          participant: { id: PID, status: 'ACTIVE' },
          checks: [
            { check: 'ACTIVE_CONTRACTS', outcome: 'FAILED', activeCount: 2 },
            { check: 'ACTIVE_RESOURCE_DESCRIPTIONS', outcome: 'PASSED' },
          ],
        }),
      );
      expect(text()).toContain('Off-boarding stopped: nothing has changed');
      expect(text()).toContain('Status now: Active');
      expect(text()).toContain('Active contracts and negotiations: Failed: 2 still active');
      expect(text()).toContain('Tell the participant what the failed checks found');
      expect(text()).not.toContain('wait a few minutes and try again');
      expect(el('#offb-request-forced')).toBeNull();
    });

    it('stopped with both checks failed shows both counts (AC4)', () => {
      create();
      confirmWith();
      answer(
        attempt({
          result: 'STOPPED',
          participant: { id: PID, status: 'ACTIVE' },
          checks: [
            { check: 'ACTIVE_CONTRACTS', outcome: 'FAILED', activeCount: 2 },
            { check: 'ACTIVE_RESOURCE_DESCRIPTIONS', outcome: 'FAILED', activeCount: 5 },
          ],
        }),
      );
      expect(text()).toContain('Failed: 2 still active');
      expect(text()).toContain('Failed: 5 still active');
    });

    it('stopped with not possible and not applicable: distinct texts, wait text and forced request (AC3, AC7, AC18)', async () => {
      create();
      confirmWith();
      answer(
        attempt({
          result: 'STOPPED',
          participant: { id: PID, status: 'ACTIVE' },
          checks: [
            { check: 'ACTIVE_CONTRACTS', outcome: 'NOT_POSSIBLE' },
            { check: 'ACTIVE_RESOURCE_DESCRIPTIONS', outcome: 'NOT_APPLICABLE' },
          ],
        }),
      );
      const rows = fixture.nativeElement.querySelectorAll('li[data-check]');
      expect(rows[0].textContent).toContain('Could not be performed');
      expect(rows[0].textContent).not.toContain('Failed');
      expect(rows[1].textContent).toContain('Not applicable');
      expect(rows[1].textContent).toContain('The participant is not a provider');
      expect(text()).toContain('wait a few minutes and try again');
      expect(text()).not.toContain('Tell the participant what the failed checks found');
      expect(text()).toContain('you can request a forced off-boarding');
      expect(el('#offb-request-forced')!.textContent).toContain('Request forced off-boarding');
      expect(await a11y(fixture.nativeElement)).toHaveNoViolations();
    });

    it('stopped with one failed and one not possible shows both what-next texts and no forced request (AC18)', () => {
      create();
      confirmWith();
      answer(
        attempt({
          result: 'STOPPED',
          participant: { id: PID, status: 'ACTIVE' },
          checks: [
            { check: 'ACTIVE_CONTRACTS', outcome: 'NOT_POSSIBLE' },
            { check: 'ACTIVE_RESOURCE_DESCRIPTIONS', outcome: 'FAILED', activeCount: 1 },
          ],
        }),
      );
      expect(text()).toContain('Tell the participant what the failed checks found');
      expect(text()).toContain('wait a few minutes and try again');
      expect(el('#offb-request-forced')).toBeNull();
    });

    it('interrupted shows Offboarding, the failed counts and leads to the repeat confirmation (AC5, AC6)', () => {
      create();
      confirmWith();
      answer(
        attempt({
          result: 'INTERRUPTED',
          participant: { id: PID, status: 'OFFBOARDING' },
          failedRevocations: 1,
          failedAccounts: 2,
          notification: 'NOT_APPLICABLE',
        }),
      );
      expect(text()).toContain('Off-boarding not finished');
      expect(text()).toContain('Status now: Offboarding');
      expect(text()).toContain('Credentials that could not be revoked: 1');
      expect(text()).toContain('Accounts that could not be disabled: 2');
      expect(text()).not.toContain('E-mail to the participant');
      click('#offb-repeat');
      expect(text()).toContain('Repeat the off-boarding of Initech Analytics?');
      expect((el('#offb-reason') as HTMLTextAreaElement).value).toBe('');
      http.expectNone(OFFBOARD_URL);
      confirmWith('Second attempt after the interruption, case GA-1.');
      expect(text()).toContain('The checks are not run again.');
      answer(attempt());
      expect(text()).toContain('Initech Analytics is offboarded');
    });

    it('Escape in a result state acts as Close', () => {
      create();
      confirmWith();
      answer(attempt());
      el('#offb-dialog')!.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape' }));
      expect(closed).toEqual(['close']);
    });
  });

  describe('D1.7 errors: one decided text per problem type of the contract (P5)', () => {
    const cases: [string, number, string][] = [
      ['invalidInput', 400, 'The request was not valid. Reload the page and try again.'],
      ['accessDenied', 403, 'You are not allowed to off-board participants.'],
      ['notAcceptable', 406, 'The request could not be answered in a supported format.'],
      ['methodNotAllowed', 405, 'The off-boarding gave an unexpected answer.'],
      ['invalidState', 409, 'The off-boarding is not allowed for Initech Analytics in its current status.'],
      ['resourceInUse', 409, 'Another off-boarding of Initech Analytics is running.'],
      ['sameOperator', 409, 'You asked for this forced off-boarding yourself. Another operator must confirm it.'],
      ['payloadTooLarge', 413, 'The request was too large. Shorten the reason and try again.'],
      ['unsupportedMediaType', 415, 'The request was sent in a format that is not supported.'],
      ['internalError', 500, 'Something went wrong before anything was changed. Try again later.'],
      ['dependencyUnavailable', 503, 'A service the off-boarding needs is not available.'],
    ];

    it.each(cases)('%s (%i) shows its text and the status read again', (code, status, expected) => {
      create();
      confirmWith();
      fail(status, code);
      expect(el('#offb-heading')).toBeNull();
      reRead();
      expect(text()).toContain('The off-boarding could not be carried out');
      expect(text()).toContain(expected);
      expect(text()).not.toContain('Detail text not for operators');
      expect(text()).toContain('Status now: Active');
      expect(text()).toContain(`Reference: ${INSTANCE}`);
      expect(document.activeElement?.id).toBe('offb-heading');
      http.expectNone(OFFBOARD_URL);
    });

    it('authenticationRequired (401) shows the session text without a status line; Close goes to the login (AC13)', async () => {
      create();
      confirmWith();
      fail(401, 'authenticationRequired');
      http.expectNone(PARTICIPANT_URL);
      expect(text()).toContain('Your session has ended. Log in again, then check the participant');
      expect(text()).not.toContain('Status now');
      expect(await a11y(fixture.nativeElement)).toHaveNoViolations();
      click('#offb-close');
      expect(auth.login).toHaveBeenCalled();
      expect(closed).toEqual([]);
    });

    it('resourceNotFound (404) shows its text and closes towards the list (AC10, U14)', () => {
      create();
      confirmWith();
      fail(404, 'resourceNotFound');
      http.expectNone(PARTICIPANT_URL);
      expect(text()).toContain('This participant no longer exists.');
      expect(text()).not.toContain('Status now');
      click('#offb-close');
      expect(closed).toEqual(['notFound']);
    });

    it('invalidState names an offboarded participant from the re-read (AC16)', () => {
      create();
      confirmWith();
      fail(409, 'invalidState');
      reRead({ status: 'OFFBOARDED' });
      expect(text()).toContain('Initech Analytics is already offboarded.');
      expect(text()).toContain('Status now: Offboarded');
    });

    it('invalidState names the governance authority from the re-read (AC16)', () => {
      create();
      confirmWith();
      fail(409, 'invalidState');
      reRead({ isAuthority: true });
      expect(text()).toContain('is the governance authority of this data space');
    });

    it('a 503 whose re-read gives Offboarding offers repeat off-boarding (AC17, dependency down)', () => {
      create();
      confirmWith();
      fail(503, 'dependencyUnavailable');
      reRead({ status: 'OFFBOARDING' });
      expect(text()).toContain('Status now: Offboarding');
      click('#offb-repeat');
      expect(text()).toContain('Repeat the off-boarding of Initech Analytics?');
      http.expectNone(OFFBOARD_URL);
    });

    it('a failed re-read shows that the status could not be read', () => {
      create();
      confirmWith();
      fail(500, 'internalError');
      http.expectOne(PARTICIPANT_URL).flush(null, { status: 503, statusText: 'x' });
      fixture.detectChanges();
      expect(text()).toContain('The current status of Initech Analytics could not be read.');
    });

    it.each([
      [400, 'notAcceptable'],
      [406, 'invalidInput'],
      [418, null],
      [409, 'somethingNew'],
    ])('an answer the UI does not know (%i %s) shows the unexpected-answer text (AC14, C29)', (status, code) => {
      create();
      confirmWith();
      fail(status, code);
      reRead();
      expect(text()).toContain('The off-boarding gave an unexpected answer.');
    });

    it('a failed connection shows that no answer came (AC15)', () => {
      create();
      confirmWith();
      http.expectOne(OFFBOARD_URL).error(new ProgressEvent('error'));
      fixture.detectChanges();
      reRead();
      expect(text()).toContain(
        'No answer was received. The off-boarding may still be running or may have run. Wait a minute',
      );
    });

    it('no answer within 75 seconds shows the no-answer text and reads P again (AC8, AC15, U4)', fakeAsync(() => {
      create();
      confirmWith();
      http.expectOne(OFFBOARD_URL);
      tick(74000);
      fixture.detectChanges();
      expect(text()).toContain('Keep this page open until the result is shown.');
      tick(1001);
      fixture.detectChanges();
      reRead();
      expect(text()).toContain('No answer was received.');
      expect(text()).toContain('Status now: Active');
      http.expectNone(OFFBOARD_URL);
    }));
  });

  describe('D2 forced off-boarding (OFFB-27)', () => {
    function toForcedRequest(): void {
      create();
      confirmWith();
      answer(
        attempt({
          result: 'STOPPED',
          participant: { id: PID, status: 'ACTIVE' },
          checks: [
            { check: 'ACTIVE_CONTRACTS', outcome: 'NOT_POSSIBLE' },
            { check: 'ACTIVE_RESOURCE_DESCRIPTIONS', outcome: 'PASSED' },
          ],
        }),
      );
      click('#offb-request-forced');
    }

    it('request dialog lists the checks, four eyes and the reason rule; Cancel goes back without a call (AC2)', async () => {
      toForcedRequest();
      expect(text()).toContain('Request a forced off-boarding of Initech Analytics?');
      expect(text()).toContain('Active contracts and negotiations: Could not be performed');
      expect(text()).toContain('Another operator must confirm the request');
      expect(text()).toContain('20 to 2000 characters');
      expect((el('#offb-forced-send') as HTMLButtonElement).disabled).toBe(true);
      expect(await a11y(fixture.nativeElement)).toHaveNoViolations();
      el('#offb-forced-reason')!.dispatchEvent(new Event('blur'));
      fixture.detectChanges();
      expect(text()).toContain('Give a reason of at least 20 characters.');
      click('#offb-cancel');
      expect(text()).toContain('Off-boarding stopped: nothing has changed');
      http.expectNone(`/v1/participants/${PID}/forcedOffboardingRequests`);
    });

    it('Send request sends once and shows that it waits for a second operator (AC2)', () => {
      toForcedRequest();
      typeReason(REQUEST.reason, '#offb-forced-reason');
      click('#offb-forced-send');
      click('#offb-forced-send');
      const req = http.expectOne(`/v1/participants/${PID}/forcedOffboardingRequests`);
      expect(req.request.body).toEqual({ reason: REQUEST.reason });
      req.flush({ ...REQUEST, requestedBy: 'operator1-sub' });
      fixture.detectChanges();
      expect(text()).toContain('Forced off-boarding requested');
      expect(text()).toContain('The request waits for a second operator until 2026-12-15');
      expect(text()).toContain(`Request reference: ${REQUEST.id}`);
      click('#offb-close');
      expect(closed).toEqual(['close']);
    });

    it.each([
      [409, 'invalidState', 'A forced off-boarding is only possible after an off-boarding stopped'],
      [409, 'resourceInUse', 'A forced off-boarding request for Initech Analytics is already waiting'],
    ])('request answered %i %s shows its text', (status, code, expected) => {
      toForcedRequest();
      typeReason(REQUEST.reason, '#offb-forced-reason');
      click('#offb-forced-send');
      fail(status, code, `/v1/participants/${PID}/forcedOffboardingRequests`);
      reRead();
      expect(text()).toContain(expected);
    });

    function review(request = REQUEST): void {
      create('forcedReview', request);
      http.expectOne(`/v1/participants/${PID}/offboardings/${request.basedOnOffboardingId}`).flush(
        attempt({
          result: 'STOPPED',
          checks: [
            { check: 'ACTIVE_CONTRACTS', outcome: 'NOT_POSSIBLE' },
            { check: 'ACTIVE_RESOURCE_DESCRIPTIONS', outcome: 'PASSED' },
          ],
        }),
      );
      fixture.detectChanges();
    }

    it('review by another operator shows requester, time, reason, expiry and the unperformed checks (AC4)', async () => {
      review();
      fixture.componentInstance.ngAfterViewInit();
      expect(text()).toContain('Forced off-boarding of Initech Analytics');
      expect(text()).toContain('operator2-sub asked for a forced off-boarding on 2026-12-10');
      expect(text()).toContain(`Reason: ${REQUEST.reason}`);
      expect(text()).toContain('The request expires on 2026-12-15');
      expect(text()).toContain('Active contracts and negotiations: Could not be performed');
      expect(text()).not.toContain('Published resource descriptions');
      expect(document.activeElement?.id).toBe('offb-close');
      expect(await a11y(fixture.nativeElement)).toHaveNoViolations();
      click('#offb-close');
      expect(closed).toEqual(['close']);
    });

    it('Confirm sends once, runs and shows the forced result (AC4, AC6)', () => {
      review();
      click('#offb-forced-confirm');
      expect(text()).toContain('Off-boarding Initech Analytics');
      const req = http.expectOne(`/v1/participants/${PID}/forcedOffboardingRequests/${REQUEST.id}/confirmation`);
      req.flush(
        attempt({
          result: 'FORCED',
          checks: [
            { check: 'ACTIVE_CONTRACTS', outcome: 'NOT_POSSIBLE' },
            { check: 'ACTIVE_RESOURCE_DESCRIPTIONS', outcome: 'PASSED' },
          ],
          notification: 'SENT',
          forcedRequest: {
            id: REQUEST.id,
            requestedBy: 'operator2-sub',
            confirmedBy: 'operator1-sub',
            reason: REQUEST.reason,
          },
        }),
      );
      fixture.detectChanges();
      expect(text()).toContain('Initech Analytics is offboarded (forced)');
      expect(text()).toContain('Requested by: operator2-sub');
      expect(text()).toContain('Confirmed by: operator1-sub');
      expect(text()).toContain(`Reason: ${REQUEST.reason}`);
      expect(text()).toContain('Could not be performed');
      expect(text()).toContain('Credentials revoked in this attempt: 2');
      expect(text()).toContain('Handed over for sending');
      expect(text()).toContain('Status now: Offboarded');
    });

    it('the requester sees that another operator must confirm, no confirm button, and can cancel (AC5)', () => {
      review({ ...REQUEST, requestedBy: 'operator1-sub' });
      expect(text()).toContain('You asked for this forced off-boarding. Another operator must confirm it.');
      expect(el('#offb-forced-confirm')).toBeNull();
      fixture.componentInstance.confirmForced();
      click('#offb-forced-cancel');
      http
        .expectOne(`/v1/participants/${PID}/forcedOffboardingRequests/${REQUEST.id}/cancellation`)
        .flush({ ...REQUEST, state: 'CANCELLED' });
      fixture.detectChanges();
      expect(text()).toContain('The forced off-boarding request is cancelled. Nothing has changed.');
    });

    it.each([
      ['confirmation', 409, 'sameOperator', 'You asked for this forced off-boarding yourself.'],
      ['confirmation', 409, 'invalidState', 'This forced off-boarding request is no longer waiting'],
      ['confirmation', 409, 'resourceInUse', 'A forced off-boarding request for Initech Analytics is already waiting'],
      ['cancellation', 409, 'invalidState', 'This forced off-boarding request is no longer waiting'],
    ])('%s answered %i %s shows its text and the status read again (AC7)', (op, status, code, expected) => {
      review();
      click(op === 'confirmation' ? '#offb-forced-confirm' : '#offb-forced-cancel');
      fail(status, code, `/v1/participants/${PID}/forcedOffboardingRequests/${REQUEST.id}/${op}`);
      reRead();
      expect(text()).toContain(expected);
      expect(text()).toContain('Status now: Active');
      http.expectNone(`/v1/participants/${PID}/forcedOffboardingRequests/${REQUEST.id}/${op}`);
    });

    it('a failed read of the earlier attempt shows the review without checks', () => {
      create('forcedReview', REQUEST);
      http
        .expectOne(`/v1/participants/${PID}/offboardings/${REQUEST.basedOnOffboardingId}`)
        .flush(null, { status: 404, statusText: 'x' });
      fixture.detectChanges();
      expect(text()).not.toContain('Could not be performed');
    });
  });

  describe('focus stays in the dialog (P8)', () => {
    it('Tab from the last control goes to the first, Shift+Tab from the first to the last', () => {
      create();
      typeReason(REASON);
      const submit = el('#offb-submit')!;
      submit.focus();
      el('#offb-dialog')!.dispatchEvent(new KeyboardEvent('keydown', { key: 'Tab', cancelable: true }));
      expect(document.activeElement?.id).toBe('offb-reason');
      el('#offb-dialog')!.dispatchEvent(new KeyboardEvent('keydown', { key: 'Tab', shiftKey: true, cancelable: true }));
      expect(document.activeElement?.id).toBe('offb-submit');
    });

    it('focus that leaves the dialog is brought back', () => {
      create();
      const outside = document.createElement('button');
      document.body.appendChild(outside);
      outside.focus();
      expect(document.activeElement?.id).toBe('offb-cancel');
      outside.remove();
    });
  });
});

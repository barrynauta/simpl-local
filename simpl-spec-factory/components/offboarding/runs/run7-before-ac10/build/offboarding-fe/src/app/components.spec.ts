import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Observable, NEVER, of, throwError } from 'rxjs';
import { ActionButtonComponent } from './action-button.component';
import { ReasonFieldComponent, isReasonValid } from './reason-field.component';
import { OffboardDialogComponent, DialogStart } from './offboard-dialog.component';
import { ApiService } from './api.service';
import { SESSION } from './auth.service';
import { CloseAction } from './offboard-flow';
import { REASON, axeViolations, attempt, fakeApi, forcedRequest, participant, problem, session } from './testing';
import { ForcedRequest, Offboarding } from './models';

const q = (f: ComponentFixture<unknown>, sel: string) => f.nativeElement.querySelector(sel) as HTMLElement | null;
const text = (f: ComponentFixture<unknown>) => (f.nativeElement as HTMLElement).textContent!.replace(/\s+/g, ' ');
const settle = async (f: ComponentFixture<unknown>) => {
  f.detectChanges();
  await f.whenStable();
  await new Promise((r) => setTimeout(r, 0));
  f.detectChanges();
  await f.whenStable();
};

describe('ActionButtonComponent (P2)', () => {
  function build(reason: string | null) {
    const f = TestBed.createComponent(ActionButtonComponent);
    f.componentRef.setInput('label', 'Suspend');
    f.componentRef.setInput('reason', reason);
    f.detectChanges();
    return f;
  }
  it('is an ordinary button without a reason', () => {
    const f = build(null);
    const spy = jest.fn();
    f.componentInstance.pressed.subscribe(spy);
    const b = q(f, 'button')!;
    expect(b.getAttribute('aria-disabled')).toBeNull();
    b.click();
    expect(spy).toHaveBeenCalledTimes(1);
    expect(q(f, '[role=tooltip]')).toBeNull();
  });
  it('stays focusable, never acts, and shows its reason on hover and on keyboard focus', async () => {
    const f = build('Not available while the off-boarding is not finished.');
    const spy = jest.fn();
    f.componentInstance.pressed.subscribe(spy);
    const b = q(f, 'button') as HTMLButtonElement;
    const tip = q(f, '[role=tooltip]')!;
    expect(b.disabled).toBe(false);
    expect(b.getAttribute('aria-disabled')).toBe('true');
    expect(b.getAttribute('aria-describedby')).toBe(tip.id);
    expect(tip.hidden).toBe(true);
    b.focus();
    f.detectChanges();
    expect(tip.hidden).toBe(false);
    expect(tip.textContent).toContain('Not available while the off-boarding is not finished.');
    b.blur();
    f.detectChanges();
    expect(tip.hidden).toBe(true);
    (f.nativeElement as HTMLElement).dispatchEvent(new Event('mouseenter'));
    f.detectChanges();
    expect(tip.hidden).toBe(false);
    (f.nativeElement as HTMLElement).dispatchEvent(new Event('mouseleave'));
    f.detectChanges();
    expect(tip.hidden).toBe(true);
    b.click();
    f.detectChanges();
    expect(spy).not.toHaveBeenCalled();
    expect(tip.hidden).toBe(false);
  });
  it('closes the tooltip with Escape without moving focus (WCAG 1.4.13)', () => {
    const f = build('reason');
    const b = q(f, 'button') as HTMLButtonElement;
    b.focus();
    f.detectChanges();
    b.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }));
    f.detectChanges();
    expect(q(f, '[role=tooltip]')!.hidden).toBe(true);
    expect(document.activeElement).toBe(b);
  });
});

describe('reason rule', () => {
  it('needs 20 to 2000 characters that are not only spaces (OFFB-18 AC9)', () => {
    expect(isReasonValid('')).toBe(false);
    expect(isReasonValid('a'.repeat(19))).toBe(false);
    expect(isReasonValid(' '.repeat(30))).toBe(false);
    expect(isReasonValid('a'.repeat(20))).toBe(true);
    expect(isReasonValid('a'.repeat(2000))).toBe(true);
    expect(isReasonValid('a'.repeat(2001))).toBe(false);
  });
  it('shows its error after the field is left, linked to the field', () => {
    const f = TestBed.createComponent(ReasonFieldComponent);
    f.componentRef.setInput('label', 'Reason');
    f.componentRef.setInput('help', 'Help');
    f.componentRef.setInput('error', 'Give a reason of at least 20 characters.');
    f.detectChanges();
    const ta = q(f, 'textarea') as HTMLTextAreaElement;
    expect(q(f, '.field-error')).toBeNull();
    ta.dispatchEvent(new Event('blur'));
    f.detectChanges();
    expect(q(f, '.field-error')!.textContent).toBe('Give a reason of at least 20 characters.');
    expect(ta.getAttribute('aria-describedby')).toContain(q(f, '.field-error')!.id);
    expect(ta.getAttribute('aria-invalid')).toBe('true');
    const emitted: string[] = [];
    f.componentInstance.valueChange.subscribe((v) => emitted.push(v));
    ta.value = 'x';
    ta.dispatchEvent(new Event('input'));
    expect(emitted).toEqual(['x']);
  });
});

describe('OffboardDialogComponent', () => {
  let api: ReturnType<typeof fakeApi>;

  function open(start: DialogStart = 'confirm', request: ForcedRequest | null = null, roles = ['IATTR_M'], over = {}) {
    api = fakeApi(over);
    TestBed.configureTestingModule({
      providers: [
        { provide: ApiService, useValue: api },
        { provide: SESSION, useValue: session(roles) },
      ],
    });
    const f = TestBed.createComponent(OffboardDialogComponent);
    f.componentRef.setInput('participantId', 'p-1');
    f.componentRef.setInput('organization', 'Acme Data');
    f.componentRef.setInput('start', start);
    f.componentRef.setInput('request', request);
    const closed: CloseAction[] = [];
    f.componentInstance.closed.subscribe((c) => closed.push(c));
    return { f, closed };
  }
  async function type(f: ComponentFixture<unknown>, value: string) {
    const ta = q(f, 'textarea') as HTMLTextAreaElement;
    ta.value = value;
    ta.dispatchEvent(new Event('input'));
    await settle(f);
  }
  const click = async (f: ComponentFixture<unknown>, label: string) => {
    const b = Array.from((f.nativeElement as HTMLElement).querySelectorAll('button')).find(
      (x) => x.textContent!.trim() === label,
    );
    if (!b) throw new Error('no button ' + label + ' in: ' + text(f));
    b.click();
    await settle(f);
  };

  it('opens the confirmation with the final warning, the participant id and focus on Cancel (OFFB-18 AC3)', async () => {
    const { f } = open();
    await settle(f);
    expect(text(f)).toContain('Off-board Acme Data?');
    expect(text(f)).toContain(
      'This cannot be undone. To return, the participant must be onboarded again as a new participant.',
    );
    expect(text(f)).toContain('Participant id: p-1');
    const dialog = q(f, '[role=dialog]')!;
    expect(dialog.getAttribute('aria-modal')).toBe('true');
    expect(dialog.getAttribute('aria-labelledby')).toBe('dlg-title');
    expect(dialog.getAttribute('aria-describedby')).toBe('dlg-intro dlg-final');
    expect(document.activeElement).toBe(q(f, '#dlg-cancel'));
    expect(api.offboard).not.toHaveBeenCalled();
  });

  it('keeps the confirm button disabled until the reason is valid and shows the error when the field is left (OFFB-18 AC9)', async () => {
    const { f } = open();
    await settle(f);
    const submit = q(f, '#dlg-submit') as HTMLButtonElement;
    expect(submit.disabled).toBe(true);
    await type(f, 'too short');
    expect(submit.disabled).toBe(true);
    (q(f, 'textarea') as HTMLElement).dispatchEvent(new Event('blur'));
    await settle(f);
    expect(text(f)).toContain('Give a reason of at least 20 characters.');
    await type(f, REASON);
    expect(submit.disabled).toBe(false);
  });

  it('sends one call with the reason, shows running with focus on the dialog, then the result (OFFB-18 AC4, AC8, AC11)', async () => {
    let finish!: (v: Offboarding) => void;
    const { f } = open('confirm', null, ['IATTR_M'], {
      offboard: () =>
        new Observable<Offboarding>((s) => {
          finish = (v) => {
            s.next(v);
            s.complete();
          };
        }),
    });
    await settle(f);
    await type(f, REASON);
    await click(f, 'Off-board');
    expect(text(f)).toContain('Off-boarding in progress');
    expect(text(f)).toContain('Keep this page open until the result is shown.');
    expect(q(f, 'button')).toBeNull();
    expect(document.activeElement).toBe(q(f, '[role=dialog]'));
    finish(attempt());
    await settle(f);
    expect(api.offboard).toHaveBeenCalledTimes(1);
    expect(api.offboard).toHaveBeenCalledWith('p-1', REASON);
    expect(document.activeElement).toBe(q(f, '#dlg-heading'));
    expect(text(f)).toContain('Acme Data is offboarded');
    expect(text(f)).toContain('Status now: Offboarded');
    expect(text(f)).toContain('Credentials revoked in this attempt: 2');
    expect(text(f)).toContain('Accounts disabled in this attempt: 1');
    expect(text(f)).toContain('E-mail to the participant: Queued for sending');
    expect(text(f)).toContain('Attempt reference: 11111111-1111-4111-8111-111111111111');
  });

  it('ignores Escape and keeps the dialog while running, and Escape cancels the confirmation (U3, OFFB-18 AC5, AC10)', async () => {
    const { f, closed } = open('confirm', null, ['IATTR_M'], { offboard: () => NEVER });
    await settle(f);
    q(f, '[role=dialog]')!.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }));
    expect(closed).toEqual(['cancel']);
    await type(f, REASON);
    await click(f, 'Off-board');
    q(f, '[role=dialog]')!.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }));
    expect(closed).toEqual(['cancel']);
    expect(q(f, '[role=dialog]')).not.toBeNull();
  });

  it('closes with Cancel without a call (OFFB-18 AC5)', async () => {
    const { f, closed } = open();
    await settle(f);
    await click(f, 'Cancel');
    expect(closed).toEqual(['cancel']);
    expect(api.offboard).not.toHaveBeenCalled();
  });

  it('shows the stopped result with both failed checks and what to do next (OFFB-19 AC2, AC4, AC18)', async () => {
    const { f } = open('confirm', null, ['IATTR_M'], {
      offboard: () =>
        of(
          attempt({
            result: 'STOPPED',
            participant: { id: 'p-1', status: 'ACTIVE' },
            checks: [
              { check: 'ACTIVE_CONTRACTS', outcome: 'FAILED', activeCount: 2 },
              { check: 'ACTIVE_RESOURCE_DESCRIPTIONS', outcome: 'FAILED', activeCount: 3 },
            ],
          }),
        ),
    });
    await settle(f);
    await type(f, REASON);
    await click(f, 'Off-board');
    expect(text(f)).toContain('Off-boarding stopped: nothing has changed');
    expect(text(f)).toContain('Failed: 2 still active');
    expect(text(f)).toContain('Failed: 3 still active');
    expect(text(f)).toContain('Status now: Active');
    expect(text(f)).toContain('Tell the participant what the failed checks found');
    expect(text(f)).not.toContain('wait a few minutes and try again');
    expect(text(f)).not.toContain('Request forced off-boarding');
  });

  it('shows NOT_POSSIBLE apart from FAILED and NOT_APPLICABLE, with their help, and offers the forced request (OFFB-19 AC3, AC7, OFFB-27 AC1)', async () => {
    const { f } = open('confirm', null, ['IATTR_M'], {
      offboard: () =>
        of(
          attempt({
            result: 'STOPPED',
            participant: { id: 'p-1', status: 'ACTIVE' },
            checks: [
              { check: 'ACTIVE_CONTRACTS', outcome: 'NOT_POSSIBLE' },
              { check: 'ACTIVE_RESOURCE_DESCRIPTIONS', outcome: 'NOT_APPLICABLE' },
            ],
          }),
        ),
    });
    await settle(f);
    await type(f, REASON);
    await click(f, 'Off-board');
    const rows = (f.nativeElement as HTMLElement).querySelectorAll('.check');
    expect(rows[0].getAttribute('data-outcome')).toBe('NOT_POSSIBLE');
    expect(rows[0].textContent).toContain('Could not be performed');
    expect(rows[0].textContent).toContain('This counts as failed.');
    expect(rows[1].textContent).toContain('Not applicable');
    expect(rows[1].textContent).toContain('The participant is not a provider');
    expect(rows[1].textContent).not.toContain('Failed');
    expect(text(f)).toContain('wait a few minutes and try again');
    expect(text(f)).toContain('you can request a forced off-boarding');
    expect(await axeViolations(f.nativeElement)).toEqual([]);
    await click(f, 'Request forced off-boarding');
    expect(text(f)).toContain('Request a forced off-boarding of Acme Data?');
    expect(text(f)).toContain('Could not be performed');
    expect(text(f)).toContain('The request expires after 3 working days.');
    const send = q(f, '#dlg-submit') as HTMLButtonElement;
    expect(send.disabled).toBe(true);
    expect(await axeViolations(f.nativeElement)).toEqual([]);
    await type(f, REASON);
    await click(f, 'Send request');
    expect(api.createForcedRequest).toHaveBeenCalledWith('p-1', REASON);
    expect(text(f)).toContain('Forced off-boarding requested');
    expect(text(f)).toContain('Request reference: 22222222-2222-4222-8222-222222222222');
    expect(text(f)).toContain('Nothing has changed yet.');
  });

  it('shows the interrupted result with exact counts and a repeat that asks again with an empty reason (OFFB-19 AC5, AC6, OFFB-18 AC9)', async () => {
    const { f } = open('confirm', null, ['IATTR_M'], {
      offboard: () =>
        of(
          attempt({
            result: 'INTERRUPTED',
            participant: { id: 'p-1', status: 'OFFBOARDING' },
            failedRevocations: 1,
            failedAccounts: 0,
            notification: 'NOT_APPLICABLE',
          }),
        ),
    });
    await settle(f);
    await type(f, REASON);
    await click(f, 'Off-board');
    expect(text(f)).toContain('Off-boarding not finished');
    expect(text(f)).toContain('Status now: Offboarding');
    expect(text(f)).toContain('Credentials that could not be revoked: 1');
    expect(text(f)).not.toContain('Accounts that could not be disabled');
    expect(text(f)).not.toContain('E-mail to the participant');
    await click(f, 'Repeat off-boarding');
    expect(text(f)).toContain('Repeat the off-boarding of Acme Data?');
    expect((q(f, 'textarea') as HTMLTextAreaElement).value).toBe('');
    expect((q(f, '#dlg-submit') as HTMLButtonElement).disabled).toBe(true);
    expect(api.offboard).toHaveBeenCalledTimes(1);
  });

  it('shows the checks as not run after a repeat, and the no-address e-mail line (OFFB-19 AC12)', async () => {
    const { f } = open('confirmRepeat', null, ['IATTR_M'], {
      offboard: () => of(attempt({ checks: [], notification: 'NO_ADDRESS' })),
    });
    await settle(f);
    expect(text(f)).toContain('Repeat the off-boarding of Acme Data?');
    await type(f, REASON);
    await click(f, 'Repeat off-boarding');
    expect(text(f)).toContain('Not run again: the checks passed in an earlier attempt.');
    expect(text(f)).toContain('Not sent: the participant has no registered contact address. Inform it another way.');
  });

  it('shows the forced result with who asked, who confirmed and why (OFFB-27 AC6)', async () => {
    const { f } = open('review', forcedRequest());
    await settle(f);
    api.confirmForcedRequest.mockReturnValue(
      of(
        attempt({
          result: 'FORCED',
          forcedRequest: {
            id: 'r',
            requestedBy: 'user-op1',
            confirmedBy: 'user-op2',
            reason: 'Agent shut down for good.',
          },
          checks: [
            { check: 'ACTIVE_CONTRACTS', outcome: 'NOT_POSSIBLE' },
            { check: 'ACTIVE_RESOURCE_DESCRIPTIONS', outcome: 'PASSED' },
          ],
        }),
      ),
    );
    await click(f, 'Confirm forced off-boarding');
    expect(text(f)).toContain('Acme Data is offboarded (forced)');
    expect(text(f)).toContain('Requested by: user-op1');
    expect(text(f)).toContain('Confirmed by: user-op2');
    expect(text(f)).toContain('Reason: Agent shut down for good.');
    expect(text(f)).toContain('Could not be performed');
    expect(text(f)).toContain('Status now: Offboarded');
  });

  it('shows the review for another operator: requester, time, reason, expiry, checks and three buttons (OFFB-27 AC4)', async () => {
    const { f, closed } = open('review', forcedRequest());
    await settle(f);
    expect(text(f)).toContain('Forced off-boarding of Acme Data');
    expect(text(f)).toContain('user-op1 asked for a forced off-boarding on');
    expect(text(f)).toContain('Reason: The agent of the participant has been shut down for good.');
    expect(text(f)).toContain('The request expires on');
    expect(text(f)).toContain('Could not be performed');
    expect(text(f)).toContain('If you confirm, the checks are run again.');
    expect(document.activeElement).toBe(q(f, '#dlg-close'));
    expect(api.getOffboarding).toHaveBeenCalledWith('p-1', '33333333-3333-4333-8333-333333333333');
    expect(await axeViolations(f.nativeElement)).toEqual([]);
    await click(f, 'Cancel request');
    expect(text(f)).toContain('The forced off-boarding request is cancelled. Nothing has changed.');
    await click(f, 'Close');
    expect(closed).toEqual(['reload']);
  });

  it('shows the review for the requester without a confirm button (OFFB-27 AC5)', async () => {
    const { f } = open('review', forcedRequest({ requestedBy: 'user-op2' }));
    await settle(f);
    expect(text(f)).toContain('You asked for this forced off-boarding. Another operator must confirm it.');
    expect(text(f)).not.toContain('Confirm forced off-boarding');
    expect(text(f)).toContain('Cancel request');
    expect(text(f)).toContain('Close');
  });

  it('shows the error text after reading the participant again, with the status line and the reference (OFFB-19 AC8, AC10)', async () => {
    const { f, closed } = open('confirm', null, ['IATTR_M'], {
      offboard: () => throwError(() => problem(409, 'resourceInUse', 'urn:uuid:42')),
      rereadParticipant: () => of(participant({ status: 'ACTIVE' })),
    });
    await settle(f);
    await type(f, REASON);
    await click(f, 'Off-board');
    expect(api.rereadParticipant).toHaveBeenCalledWith('p-1');
    expect(text(f)).toContain('The off-boarding could not be carried out');
    expect(text(f)).toContain('Another off-boarding of Acme Data is running.');
    expect(text(f)).toContain('Status now: Active');
    expect(text(f)).toContain('Reference: urn:uuid:42');
    expect(q(f, '#dlg-heading')).toBe(document.activeElement);
    expect(await axeViolations(f.nativeElement)).toEqual([]);
    await click(f, 'Close');
    expect(closed).toEqual(['reload']);
  });

  it('shows the unreadable status when the re-read fails, and offers the repeat when it reads OFFBOARDING', async () => {
    const a = open('confirm', null, ['IATTR_M'], {
      offboard: () => throwError(() => problem(503, 'dependencyUnavailable')),
      rereadParticipant: () => throwError(() => problem(503, 'dependencyUnavailable')),
    });
    await settle(a.f);
    await type(a.f, REASON);
    await click(a.f, 'Off-board');
    expect(text(a.f)).toContain('The current status of Acme Data could not be read. Refresh the page to see it.');
    expect(text(a.f)).not.toContain('Repeat off-boarding');
    TestBed.resetTestingModule();
    const b = open('confirm', null, ['IATTR_M'], {
      offboard: () => throwError(() => problem(500, 'internalError')),
      rereadParticipant: () => of(participant({ status: 'OFFBOARDING' })),
    });
    await settle(b.f);
    await type(b.f, REASON);
    await click(b.f, 'Off-board');
    await click(b.f, 'Repeat off-boarding');
    expect(text(b.f)).toContain('Repeat the off-boarding of Acme Data?');
  });

  it('leads Close after a 401 to the login, and after a 404 to the list (D129, U14)', async () => {
    const a = open('confirm', null, ['IATTR_M'], {
      offboard: () => throwError(() => problem(401, 'authenticationRequired')),
    });
    await settle(a.f);
    await type(a.f, REASON);
    await click(a.f, 'Off-board');
    expect(text(a.f)).toContain('Your session has ended.');
    expect(text(a.f)).not.toContain('Status now');
    await click(a.f, 'Close');
    expect(a.closed).toEqual(['login']);
    TestBed.resetTestingModule();
    const b = open('confirm', null, ['IATTR_M'], {
      offboard: () => throwError(() => problem(404, 'resourceNotFound')),
      rereadParticipant: () => throwError(() => problem(404, 'resourceNotFound')),
    });
    await settle(b.f);
    await type(b.f, REASON);
    await click(b.f, 'Off-board');
    await click(b.f, 'Close');
    expect(b.closed).toEqual(['list']);
  });

  it('traps Tab inside the dialog', async () => {
    const { f } = open();
    await settle(f);
    await type(f, REASON);
    const last = q(f, '#dlg-submit') as HTMLElement;
    last.focus();
    const tab = new KeyboardEvent('keydown', { key: 'Tab', bubbles: true, cancelable: true });
    last.dispatchEvent(tab);
    expect(document.activeElement).toBe(q(f, 'textarea'));
    expect(tab.defaultPrevented).toBe(true);
    (q(f, 'textarea') as HTMLElement).focus();
    const back = new KeyboardEvent('keydown', { key: 'Tab', shiftKey: true, bubbles: true, cancelable: true });
    q(f, 'textarea')!.dispatchEvent(back);
    expect(document.activeElement).not.toBe(document.body);
  });

  it('has no axe violations in the confirmation, the repeat confirmation and the running state', async () => {
    const a = open();
    await settle(a.f);
    expect(await axeViolations(a.f.nativeElement)).toEqual([]);
    await type(a.f, REASON);
    expect(await axeViolations(a.f.nativeElement)).toEqual([]);
    TestBed.resetTestingModule();
    const b = open('confirmRepeat', null, ['IATTR_M'], { offboard: () => NEVER });
    await settle(b.f);
    expect(await axeViolations(b.f.nativeElement)).toEqual([]);
    await type(b.f, REASON);
    await click(b.f, 'Repeat off-boarding');
    expect(await axeViolations(b.f.nativeElement)).toEqual([]);
  });

  it('has no axe violations in the results', async () => {
    for (const result of ['COMPLETED', 'STOPPED', 'INTERRUPTED'] as const) {
      TestBed.resetTestingModule();
      const { f } = open('confirm', null, ['IATTR_M'], {
        offboard: () =>
          of(
            attempt({
              result,
              checks: [
                { check: 'ACTIVE_CONTRACTS', outcome: 'FAILED', activeCount: 1 },
                { check: 'ACTIVE_RESOURCE_DESCRIPTIONS', outcome: 'PASSED' },
              ],
            }),
          ),
      });
      await settle(f);
      await type(f, REASON);
      await click(f, 'Off-board');
      expect(await axeViolations(f.nativeElement)).toEqual([]);
    }
  });
});

import { HttpErrorResponse } from '@angular/common/http';
import { NEVER, Observable, of, throwError, TimeoutError } from 'rxjs';
import { ApiService } from './api.service';
import { OffboardFlow, canRequestForced, hasFailed, hasNotPossible } from './offboard-flow';
import { RunningState } from './running-state';
import { REASON, attempt, fakeApi, forcedRequest, participant, problem } from './testing';

function make(api = fakeApi(), isOperator = true) {
  const running = new RunningState();
  const flow = new OffboardFlow(api as unknown as ApiService, running, {
    participantId: 'p-1',
    organization: 'Acme Data',
    isOperator,
  });
  return { flow, api, running };
}
const stopped = (outcomes: [string, string][]) =>
  attempt({
    result: 'STOPPED',
    participant: { id: 'p-1', status: 'ACTIVE' },
    checks: outcomes.map(([check, outcome]) => ({ check, outcome } as any)),
  });

describe('OffboardFlow: D1', () => {
  it('moves from the confirmation to running to the result and sends one call (OFFB-18 AC4, AC8)', async () => {
    let finish!: (v: unknown) => void;
    const api = fakeApi({
      offboard: () =>
        new Observable((s: any) => {
          finish = (v) => {
            s.next(v);
            s.complete();
          };
        }),
    });
    const { flow, running } = make(api);
    const first = flow.submitOffboard(REASON);
    const second = flow.submitOffboard(REASON);
    expect(flow.state().kind).toBe('running');
    expect(running.running()).toBe(true);
    finish(attempt());
    await Promise.all([first, second]);
    expect(api.offboard).toHaveBeenCalledTimes(1);
    expect(api.offboard).toHaveBeenCalledWith('p-1', REASON);
    expect(flow.state().kind).toBe('result');
    expect(running.running()).toBe(false);
  });

  it('shows the 201 answer of every result as it is, with the status of the answer (P6)', async () => {
    for (const result of ['COMPLETED', 'STOPPED', 'INTERRUPTED', 'FORCED'] as const) {
      const { flow } = make(fakeApi({ offboard: () => of(attempt({ result })) }));
      await flow.submitOffboard(REASON);
      expect(flow.state()).toMatchObject({ kind: 'result', attempt: { result } });
    }
  });

  it('treats a 201 without a result as an unexpected answer', async () => {
    const { flow } = make(fakeApi({ offboard: () => of({} as any) }));
    await flow.submitOffboard(REASON);
    expect(flow.state()).toMatchObject({ kind: 'error', textKey: 'offb.error.unknown' });
  });

  it('reads the participant again before it shows the error text (OFFB-19 AC8)', async () => {
    let reads = 0;
    const api = fakeApi({
      offboard: () => throwError(() => problem(409, 'invalidState')),
      rereadParticipant: () => {
        reads++;
        return of(participant({ status: 'OFFBOARDED' }));
      },
    });
    const { flow } = make(api);
    const done = flow.submitOffboard(REASON);
    expect(flow.state().kind).toBe('running');
    await done;
    expect(reads).toBe(1);
    expect(flow.state()).toMatchObject({
      kind: 'error',
      textKey: 'offb.error.invalidState.offboarded',
      line: { kind: 'status', status: 'OFFBOARDED' },
      canRepeat: false,
    });
  });

  it('chooses the authority text and the general text from the re-read (OFFB-19 AC16)', async () => {
    const authority = make(
      fakeApi({
        offboard: () => throwError(() => problem(409, 'invalidState')),
        rereadParticipant: () => of(participant({ isAuthority: true })),
      }),
    );
    await authority.flow.submitOffboard(REASON);
    expect(authority.flow.state()).toMatchObject({ textKey: 'offb.error.invalidState.authority' });
    const plain = make(
      fakeApi({
        offboard: () => throwError(() => problem(409, 'invalidState')),
        rereadParticipant: () => throwError(() => problem(503, 'dependencyUnavailable')),
      }),
    );
    await plain.flow.submitOffboard(REASON);
    expect(plain.flow.state()).toMatchObject({ textKey: 'offb.error.invalidState', line: { kind: 'unreadable' } });
  });

  it('offers a repeat when the participant reads OFFBOARDING, only to an operator (OFFB-19 AC17)', async () => {
    const call = (isOperator: boolean) => {
      const m = make(
        fakeApi({
          offboard: () => throwError(() => problem(500, 'internalError')),
          rereadParticipant: () => of(participant({ status: 'OFFBOARDING' })),
        }),
        isOperator,
      );
      return m.flow.submitOffboard(REASON).then(() => m.flow);
    };
    expect((await call(true)).state()).toMatchObject({ canRepeat: true });
    expect((await call(false)).state()).toMatchObject({ canRepeat: false });
    const flow = await call(true);
    flow.repeat();
    expect(flow.state()).toEqual({ kind: 'confirm', repeat: true });
  });

  it('on 401 shows no status line and leads to the login on Close (OFFB-19 AC13, D129)', async () => {
    const { flow, api } = make(fakeApi({ offboard: () => throwError(() => problem(401, 'authenticationRequired')) }));
    await flow.submitOffboard(REASON);
    expect(api.rereadParticipant).not.toHaveBeenCalled();
    expect(flow.state()).toMatchObject({
      kind: 'error',
      textKey: 'offb.error.authenticationRequired',
      line: { kind: 'none' },
      login: true,
    });
    expect(flow.close()).toBe('login');
  });

  it('on 404 Close leads to the list (OFFB-19 AC10, U14)', async () => {
    const { flow } = make(
      fakeApi({
        offboard: () => throwError(() => problem(404, 'resourceNotFound')),
        rereadParticipant: () => throwError(() => problem(404, 'resourceNotFound')),
      }),
    );
    await flow.submitOffboard(REASON);
    expect(flow.state()).toMatchObject({ textKey: 'offb.error.resourceNotFound', line: { kind: 'none' }, gone: true });
    expect(flow.close()).toBe('list');
  });

  it('shows the no-answer text when the 75 seconds pass or the connection fails (OFFB-19 AC15)', async () => {
    for (const failure of [new TimeoutError(), new HttpErrorResponse({ status: 0 })]) {
      const { flow, running } = make(fakeApi({ offboard: () => throwError(() => failure) }));
      await flow.submitOffboard(REASON);
      expect(flow.state()).toMatchObject({
        kind: 'error',
        textKey: 'offb.error.noAnswer',
        line: { kind: 'status', status: 'ACTIVE' },
      });
      expect(running.running()).toBe(false);
    }
  });

  it('keeps the problem instance for the reference and never calls again by itself (OFFB-19 AC9)', async () => {
    const { flow, api } = make(
      fakeApi({ offboard: () => throwError(() => problem(409, 'resourceInUse', 'urn:uuid:77')) }),
    );
    await flow.submitOffboard(REASON);
    expect(flow.state()).toMatchObject({ textKey: 'offb.error.resourceInUse', instance: 'urn:uuid:77' });
    expect(api.offboard).toHaveBeenCalledTimes(1);
  });

  it('does nothing when submitted outside a confirmation', async () => {
    const { flow, api } = make();
    await flow.submitOffboard(REASON);
    await flow.submitOffboard(REASON);
    expect(api.offboard).toHaveBeenCalledTimes(1);
    await flow.submitForcedRequest(REASON);
    await flow.cancelRequest();
    await flow.confirmForced();
    expect(api.createForcedRequest).not.toHaveBeenCalled();
  });

  it('closes with the right follow-up in each state', async () => {
    const { flow } = make();
    expect(flow.close()).toBe('cancel');
    expect(flow.escape()).toBe('cancel');
    await flow.submitOffboard(REASON);
    expect(flow.close()).toBe('reload');
    expect(flow.escape()).toBe('reload');
  });

  it('ignores Escape while running (U3)', () => {
    const { flow } = make(fakeApi({ offboard: () => NEVER }));
    void flow.submitOffboard(REASON);
    expect(flow.escape()).toBeNull();
    expect(flow.state().kind).toBe('running');
  });
});

describe('OffboardFlow: D2', () => {
  it('offers the forced request only without a failed check and with a check not possible (OFFB-27 AC1)', () => {
    expect(
      canRequestForced(
        stopped([
          ['ACTIVE_CONTRACTS', 'NOT_POSSIBLE'],
          ['ACTIVE_RESOURCE_DESCRIPTIONS', 'NOT_APPLICABLE'],
        ]),
      ),
    ).toBe(true);
    expect(
      canRequestForced(
        stopped([
          ['ACTIVE_CONTRACTS', 'NOT_POSSIBLE'],
          ['ACTIVE_RESOURCE_DESCRIPTIONS', 'FAILED'],
        ]),
      ),
    ).toBe(false);
    expect(canRequestForced(stopped([['ACTIVE_CONTRACTS', 'FAILED']]))).toBe(false);
    expect(canRequestForced(attempt({ result: 'COMPLETED' }))).toBe(false);
    expect(hasFailed(stopped([['ACTIVE_CONTRACTS', 'FAILED']]))).toBe(true);
    expect(hasNotPossible(stopped([['ACTIVE_CONTRACTS', 'FAILED']]))).toBe(false);
  });

  it('goes from the stopped result to the request, back with Cancel, and sends the request once (OFFB-27 AC2)', async () => {
    const { flow, api } = make(fakeApi({ offboard: () => of(stopped([['ACTIVE_CONTRACTS', 'NOT_POSSIBLE']])) }));
    await flow.submitOffboard(REASON);
    flow.requestForced();
    expect(flow.state().kind).toBe('forcedRequest');
    expect(flow.escape()).toBeNull();
    expect(flow.state().kind).toBe('result');
    flow.requestForced();
    expect(flow.close()).toBe('cancel');
    await Promise.all([flow.submitForcedRequest(REASON), flow.submitForcedRequest(REASON)]);
    expect(api.createForcedRequest).toHaveBeenCalledTimes(1);
    expect(flow.state()).toMatchObject({ kind: 'forcedSent', reason: REASON });
    expect(flow.close()).toBe('reload');
  });

  it('does not open the request after a failed check', async () => {
    const { flow } = make(fakeApi({ offboard: () => of(stopped([['ACTIVE_CONTRACTS', 'FAILED']])) }));
    await flow.submitOffboard(REASON);
    flow.requestForced();
    flow.backToResult();
    expect(flow.state().kind).toBe('result');
  });

  it('maps the D2 errors and reads the participant again (OFFB-27 AC7)', async () => {
    const cases: [string, number, string, string][] = [
      ['submitForcedRequest', 409, 'invalidState', 'offb.error.invalidState.notForceable'],
      ['submitForcedRequest', 409, 'resourceInUse', 'offb.error.resourceInUse.forced'],
      ['cancelRequest', 409, 'invalidState', 'offb.error.invalidState.forcedNotPending'],
      ['confirmForced', 409, 'sameOperator', 'offb.error.sameOperator'],
      ['confirmForced', 409, 'invalidState', 'offb.error.invalidState.forcedNotPending'],
    ];
    for (const [method, status, code, key] of cases) {
      const fail = () => throwError(() => problem(status, code));
      const m = make(
        fakeApi({
          offboard: () => of(stopped([['ACTIVE_CONTRACTS', 'NOT_POSSIBLE']])),
          createForcedRequest: fail,
          cancelForcedRequest: fail,
          confirmForcedRequest: fail,
        }),
      );
      if (method === 'submitForcedRequest') {
        await m.flow.submitOffboard(REASON);
        m.flow.requestForced();
        await m.flow.submitForcedRequest(REASON);
      } else {
        m.flow.openReview(forcedRequest({ requestedBy: 'someone' }), 'me');
        await (m.flow as any)[method]();
      }
      expect(m.flow.state()).toMatchObject({ kind: 'error', textKey: key, line: { kind: 'status', status: 'ACTIVE' } });
      expect(m.api.rereadParticipant).toHaveBeenCalled();
    }
  });

  it('opens the review for another operator with the checks that could not be performed (OFFB-27 AC4)', async () => {
    const { flow, api } = make();
    flow.openReview(forcedRequest(), 'user-op2');
    expect(flow.state()).toMatchObject({ kind: 'review', own: false });
    expect(api.getOffboarding).toHaveBeenCalledWith('p-1', '33333333-3333-4333-8333-333333333333');
    expect(flow.state()).toMatchObject({ checks: [{ check: 'ACTIVE_CONTRACTS', outcome: 'NOT_POSSIBLE' }] });
    expect(flow.escape()).toBe('reload');
  });

  it('opens the review for the requester, who cannot confirm (OFFB-27 AC5)', async () => {
    const { flow, api } = make();
    flow.openReview(forcedRequest({ requestedBy: 'user-op1' }), 'user-op1');
    expect(flow.state()).toMatchObject({ own: true });
    await flow.confirmForced();
    expect(api.confirmForcedRequest).not.toHaveBeenCalled();
  });

  it('keeps the review when the checks cannot be read', () => {
    const { flow } = make(fakeApi({ getOffboarding: () => throwError(() => problem(500, 'internalError')) }));
    flow.openReview(forcedRequest(), 'me');
    expect(flow.state()).toMatchObject({ kind: 'review', checks: [] });
  });

  it('confirms through running to the forced result (OFFB-27 AC6)', async () => {
    const { flow, api } = make();
    flow.openReview(forcedRequest(), 'me');
    const done = flow.confirmForced();
    expect(flow.state().kind).toBe('running');
    await done;
    expect(api.confirmForcedRequest).toHaveBeenCalledWith('p-1', '22222222-2222-4222-8222-222222222222');
    expect(flow.state()).toMatchObject({ kind: 'result', attempt: { result: 'FORCED' } });
  });

  it('cancels a request and shows that it is cancelled', async () => {
    const { flow, api } = make();
    flow.openReview(forcedRequest(), 'me');
    await flow.cancelRequest();
    expect(api.cancelForcedRequest).toHaveBeenCalledTimes(1);
    expect(flow.state().kind).toBe('cancelled');
  });
});

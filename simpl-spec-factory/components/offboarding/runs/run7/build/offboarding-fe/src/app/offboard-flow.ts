import { HttpErrorResponse } from '@angular/common/http';
import { signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { ApiService, asApiError } from './api.service';
import { CheckOutcome, ForcedRequest, Offboarding, ParticipantStatus } from './models';
import { Reread, errorTextKey } from './problem';
import { RunningState } from './running-state';

export interface FlowContext {
  participantId: string;
  organization: string;
  isOperator: boolean;
}

export type StatusLine = { kind: 'status'; status: ParticipantStatus } | { kind: 'unreadable' } | { kind: 'none' };

export type FlowState =
  | { kind: 'confirm'; repeat: boolean }
  | { kind: 'running'; repeat: boolean }
  | { kind: 'result'; attempt: Offboarding }
  | { kind: 'forcedRequest'; from: Offboarding }
  | { kind: 'forcedSent'; request: ForcedRequest; reason: string }
  | { kind: 'review'; request: ForcedRequest; own: boolean; checks: CheckOutcome[] | null }
  | { kind: 'cancelled' }
  | {
      kind: 'error';
      textKey: string;
      instance?: string;
      line: StatusLine;
      canRepeat: boolean;
      login: boolean;
      gone: boolean;
    };

/** What the dialog asks its parent to do when it ends (P6): nothing, read again, go to the login or to the list. */
export type CloseAction = 'cancel' | 'reload' | 'login' | 'list';

/** The state machine of D1 (off-boarding) and D2 (forced request); the UI never repeats a failed call by itself. */
export class OffboardFlow {
  readonly state = signal<FlowState>({ kind: 'confirm', repeat: false });
  readonly busy = signal(false);

  constructor(
    private readonly api: ApiService,
    private readonly running: RunningState,
    private readonly context: FlowContext,
  ) {}

  openConfirm(repeat: boolean): void {
    this.state.set({ kind: 'confirm', repeat });
  }

  /** D2.3 (another operator) or D2.4 (the requester); the checks that could not be performed are read from the stopped attempt. */
  openReview(request: ForcedRequest, currentUserId: string): void {
    this.state.set({ kind: 'review', request, own: request.requestedBy === currentUserId, checks: null });
    this.api.getOffboarding(this.context.participantId, request.basedOnOffboardingId).subscribe({
      next: (attempt) => this.setChecks(request.id, attempt.checks ?? []),
      error: () => this.setChecks(request.id, []),
    });
  }

  private setChecks(requestId: string, checks: CheckOutcome[]): void {
    const current = this.state();
    if (current.kind === 'review' && current.request.id === requestId) {
      this.state.set({ ...current, checks });
    }
  }

  async submitOffboard(reason: string): Promise<void> {
    const current = this.state();
    if (current.kind !== 'confirm' || this.busy()) {
      return;
    }
    await this.runAttempt(current.repeat, () => this.api.offboard(this.context.participantId, reason), 'offboard');
  }

  async confirmForced(): Promise<void> {
    const current = this.state();
    if (current.kind !== 'review' || current.own || this.busy()) {
      return;
    }
    const request = current.request;
    await this.runAttempt(
      false,
      () => this.api.confirmForcedRequest(this.context.participantId, request.id),
      'forcedReview',
    );
  }

  requestForced(): void {
    const current = this.state();
    if (current.kind === 'result' && canRequestForced(current.attempt)) {
      this.state.set({ kind: 'forcedRequest', from: current.attempt });
    }
  }

  /** Cancel in D2.1: back to the stopped result. */
  backToResult(): void {
    const current = this.state();
    if (current.kind === 'forcedRequest') {
      this.state.set({ kind: 'result', attempt: current.from });
    }
  }

  repeat(): void {
    this.state.set({ kind: 'confirm', repeat: true });
  }

  async submitForcedRequest(reason: string): Promise<void> {
    const current = this.state();
    if (current.kind !== 'forcedRequest' || this.busy()) {
      return;
    }
    this.busy.set(true);
    try {
      const request = await firstValueFrom(this.api.createForcedRequest(this.context.participantId, reason));
      this.state.set({ kind: 'forcedSent', request, reason });
    } catch (error) {
      await this.fail(error, 'forcedRequest');
    } finally {
      this.busy.set(false);
    }
  }

  async cancelRequest(): Promise<void> {
    const current = this.state();
    if (current.kind !== 'review' || this.busy()) {
      return;
    }
    this.busy.set(true);
    try {
      await firstValueFrom(this.api.cancelForcedRequest(this.context.participantId, current.request.id));
      this.state.set({ kind: 'cancelled' });
    } catch (error) {
      await this.fail(error, 'forcedReview');
    } finally {
      this.busy.set(false);
    }
  }

  /** Escape: Cancel in a confirmation, Close in a result or error state, nothing while running (U3, m32). */
  escape(): CloseAction | null {
    const current = this.state();
    switch (current.kind) {
      case 'running':
        return null;
      case 'confirm':
        return 'cancel';
      case 'forcedRequest':
        this.backToResult();
        return null;
      default:
        return this.close();
    }
  }

  /** Close: where the parent goes next (P6, D129). */
  close(): CloseAction {
    const current = this.state();
    if (current.kind === 'confirm' || current.kind === 'forcedRequest') {
      return 'cancel';
    }
    if (current.kind === 'error') {
      if (current.login) return 'login';
      if (current.gone) return 'list';
    }
    return 'reload';
  }

  private async runAttempt(
    repeat: boolean,
    call: () => ReturnType<ApiService['offboard']>,
    flow: 'offboard' | 'forcedReview',
  ): Promise<void> {
    this.busy.set(true);
    this.state.set({ kind: 'running', repeat });
    this.running.set(true);
    try {
      const attempt = await firstValueFrom(call());
      if (!attempt || typeof attempt !== 'object' || typeof attempt.result !== 'string') {
        throw new HttpErrorResponse({ status: 200 });
      }
      this.state.set({ kind: 'result', attempt: { ...attempt, checks: attempt.checks ?? [] } });
    } catch (error) {
      await this.fail(error, flow);
    } finally {
      this.running.set(false);
      this.busy.set(false);
    }
  }

  /** An error: the participant is read again first, then the text is chosen (P5, P6). */
  private async fail(error: unknown, flow: 'offboard' | 'forcedRequest' | 'forcedReview'): Promise<void> {
    const apiError = asApiError(error);
    if (apiError.status === 401) {
      this.state.set({
        kind: 'error',
        textKey: errorTextKey(apiError, flow),
        instance: apiError.instance,
        line: { kind: 'none' },
        canRepeat: false,
        login: true,
        gone: false,
      });
      return;
    }
    let line: StatusLine;
    let reread: Reread = {};
    let gone = false;
    try {
      const participant = await firstValueFrom(this.api.rereadParticipant(this.context.participantId));
      reread = { status: participant.status, isAuthority: participant.isAuthority };
      line = { kind: 'status', status: participant.status };
    } catch (readError) {
      const readFailure = asApiError(readError);
      gone = readFailure.status === 404;
      line = gone ? { kind: 'none' } : { kind: 'unreadable' };
    }
    const textKey = errorTextKey(apiError, flow, reread);
    this.state.set({
      kind: 'error',
      textKey,
      instance: apiError.instance,
      line,
      canRepeat: this.context.isOperator && reread.status === 'OFFBOARDING',
      login: false,
      gone: gone || textKey === 'offb.error.resourceNotFound',
    });
  }
}

/** Request forced off-boarding is offered when a check could not be performed and none found anything active (F2, OFFB-27 AC1). */
export function canRequestForced(attempt: Offboarding): boolean {
  const outcomes = attempt.checks.map((c) => c.outcome);
  return attempt.result === 'STOPPED' && outcomes.includes('NOT_POSSIBLE') && !outcomes.includes('FAILED');
}

export function hasFailed(attempt: Offboarding): boolean {
  return attempt.checks.some((c) => c.outcome === 'FAILED');
}

export function hasNotPossible(attempt: Offboarding): boolean {
  return attempt.checks.some((c) => c.outcome === 'NOT_POSSIBLE');
}

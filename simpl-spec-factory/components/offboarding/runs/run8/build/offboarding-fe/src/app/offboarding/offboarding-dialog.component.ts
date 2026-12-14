import { DatePipe, NgTemplateOutlet } from '@angular/common';
import {
  AfterViewInit,
  ChangeDetectorRef,
  Component,
  ElementRef,
  OnDestroy,
  OnInit,
  computed,
  inject,
  input,
  output,
  signal,
} from '@angular/core';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import {
  CheckOutcome,
  DialogParticipant,
  ForcedOffboardingRequest,
  Offboarding,
  ParticipantStatus,
  isValidReason,
} from '../core/models';
import { ErrorContext, Failure, classify, errorTextKey, knownCode } from '../core/problem';
import { RunningService } from '../core/running.service';
import { TextsService } from '../core/texts.service';

export type DialogState =
  | 'confirm'
  | 'confirmRepeat'
  | 'running'
  | 'result'
  | 'error'
  | 'forcedRequest'
  | 'forcedSent'
  | 'forcedReview'
  | 'forcedCancelled';

export type DialogStart = 'confirm' | 'confirmRepeat' | 'forcedReview';

/** How the dialog was closed; the page reads its data again in every case (P6). */
export type DialogClose = 'cancel' | 'close' | 'notFound';

export interface ErrorView {
  textKey: string;
  context: ErrorContext;
  instance?: string;
  statusLine: 'none' | 'status' | 'unreadable';
  status?: ParticipantStatus;
  showRepeat: boolean;
  notFound: boolean;
  loginOnClose: boolean;
}

const FOCUSABLE = 'button, [href], input, textarea, select, [tabindex]:not([tabindex="-1"])';

/** D1 off-boarding dialog and D2 forced off-boarding dialog (SCREENS.md), one modal with its states. */
@Component({
  selector: 'app-offboarding-dialog',
  standalone: true,
  imports: [DatePipe, NgTemplateOutlet],
  templateUrl: './offboarding-dialog.component.html',
})
export class OffboardingDialogComponent implements OnInit, AfterViewInit, OnDestroy {
  readonly texts = inject(TextsService);
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthService);
  private readonly running = inject(RunningService);
  private readonly host = inject(ElementRef<HTMLElement>);
  private readonly cdr = inject(ChangeDetectorRef);

  readonly participant = input.required<DialogParticipant>();
  readonly start = input<DialogStart>('confirm');
  readonly forcedRequest = input<ForcedOffboardingRequest | null>(null);
  readonly closed = output<DialogClose>();
  /** An attempt ended (result or error): the page behind may read its data again. */
  readonly changed = output<void>();

  readonly state = signal<DialogState>('confirm');
  readonly reason = signal('');
  readonly reasonTouched = signal(false);
  readonly forcedReason = signal('');
  readonly forcedReasonTouched = signal(false);
  readonly busy = signal(false);
  readonly repeatRun = signal(false);
  readonly result = signal<Offboarding | null>(null);
  readonly error = signal<ErrorView | null>(null);
  readonly request = signal<ForcedOffboardingRequest | null>(null);
  readonly reviewChecks = signal<CheckOutcome[]>([]);
  private stoppedResult: Offboarding | null = null;
  private destroyed = false;
  private readonly focusListener = (event: FocusEvent) => this.keepFocusInside(event);

  readonly org = computed(() => this.participant().organization);
  readonly reasonValid = computed(() => isValidReason(this.reason()));
  readonly forcedReasonValid = computed(() => isValidReason(this.forcedReason()));
  readonly ownRequest = computed(() => {
    const request = this.request();
    return !!request && this.auth.identities().includes(request.requestedBy);
  });

  readonly title = computed(() => {
    const organization = this.org();
    switch (this.state()) {
      case 'confirm':
        return this.texts.t('offb.confirm.title', { organization });
      case 'confirmRepeat':
        return this.texts.t('offb.confirmRepeat.title', { organization });
      case 'running':
        return this.texts.t('offb.running.title', { organization });
      case 'forcedRequest':
        return this.texts.t('offb.forced.request.title', { organization });
      case 'forcedSent':
      case 'forcedReview':
      case 'forcedCancelled':
        return this.texts.t('offb.forced.review.title', { organization });
      case 'error':
        return this.error()?.context === 'offboard' || this.error()?.context === undefined
          ? this.texts.t('offb.result.title', { organization })
          : this.texts.t('offb.forced.review.title', { organization });
      default:
        return this.texts.t('offb.result.title', { organization });
    }
  });

  readonly describedBy = computed(() => {
    switch (this.state()) {
      case 'confirm':
        return 'offb-intro offb-final';
      case 'confirmRepeat':
        return 'offb-intro-repeat offb-final';
      case 'forcedRequest':
        return 'offb-forced-intro offb-forced-four-eyes';
      default:
        return null;
    }
  });

  readonly notPossibleOnly = computed(() => {
    const checks = this.result()?.checks ?? [];
    return checks.some((c) => c.outcome === 'NOT_POSSIBLE') && !checks.some((c) => c.outcome === 'FAILED');
  });
  readonly anyFailed = computed(() => (this.result()?.checks ?? []).some((c) => c.outcome === 'FAILED'));
  readonly anyNotPossible = computed(() => (this.result()?.checks ?? []).some((c) => c.outcome === 'NOT_POSSIBLE'));
  readonly requestChecks = computed(() =>
    (this.stoppedResult?.checks ?? this.result()?.checks ?? []).filter((c) => c.outcome === 'NOT_POSSIBLE'),
  );

  ngOnInit(): void {
    const start = this.start();
    if (start === 'forcedReview') {
      const request = this.forcedRequest();
      this.request.set(request);
      this.state.set('forcedReview');
      if (request) {
        this.loadReviewChecks(request);
      }
    } else {
      this.state.set(start);
    }
    document.addEventListener('focusin', this.focusListener);
  }

  ngAfterViewInit(): void {
    this.focusForState();
  }

  ngOnDestroy(): void {
    this.destroyed = true;
    document.removeEventListener('focusin', this.focusListener);
    if (this.state() === 'running') {
      // The page was left anyway: the call goes on, the status column shows its outcome later (U3).
      this.running.running.set(false);
    }
  }

  private loadReviewChecks(request: ForcedOffboardingRequest): void {
    this.api.getOffboarding(this.participant().id, request.basedOnOffboardingId).subscribe({
      next: (attempt) => this.reviewChecks.set((attempt.checks ?? []).filter((c) => c.outcome === 'NOT_POSSIBLE')),
      error: () => this.reviewChecks.set([]),
    });
  }

  // ----- state changes -----

  private go(state: DialogState): void {
    this.state.set(state);
    this.running.running.set(state === 'running');
    if (this.destroyed) {
      return;
    }
    this.cdr.detectChanges();
    this.focusForState();
  }

  /** Focus at every state (P8, M20). */
  focusForState(): void {
    const root = this.host.nativeElement as HTMLElement;
    let target: HTMLElement | null = null;
    switch (this.state()) {
      case 'confirm':
      case 'confirmRepeat':
      case 'forcedRequest':
        target = root.querySelector('#offb-cancel');
        break;
      case 'forcedReview':
        target = root.querySelector('#offb-close');
        break;
      case 'running':
        target = root.querySelector('#offb-dialog');
        break;
      default:
        target = root.querySelector('#offb-heading');
    }
    target?.focus();
  }

  private keepFocusInside(event: FocusEvent): void {
    const dialog = (this.host.nativeElement as HTMLElement).querySelector('#offb-dialog');
    const target = event.target as Node | null;
    if (dialog && target && !dialog.contains(target)) {
      this.focusForState();
    }
  }

  onKeydown(event: KeyboardEvent): void {
    if (event.key === 'Escape') {
      event.preventDefault();
      this.onEscape();
      return;
    }
    if (event.key === 'Tab') {
      this.trapTab(event);
    }
  }

  private trapTab(event: KeyboardEvent): void {
    const dialog = (this.host.nativeElement as HTMLElement).querySelector('#offb-dialog') as HTMLElement | null;
    if (!dialog) {
      return;
    }
    const items = Array.from(dialog.querySelectorAll<HTMLElement>(FOCUSABLE)).filter(
      (el) => !(el as HTMLButtonElement).disabled,
    );
    if (items.length === 0) {
      event.preventDefault();
      dialog.focus();
      return;
    }
    const first = items[0];
    const last = items[items.length - 1];
    const active = document.activeElement;
    if (event.shiftKey && (active === first || active === dialog)) {
      event.preventDefault();
      last.focus();
    } else if (!event.shiftKey && active === last) {
      event.preventDefault();
      first.focus();
    }
  }

  onEscape(): void {
    switch (this.state()) {
      case 'running':
        return;
      case 'confirm':
      case 'confirmRepeat':
        this.cancel();
        return;
      case 'forcedRequest':
        this.cancelForcedRequestDialog();
        return;
      default:
        this.close();
    }
  }

  // ----- D1 -----

  onReasonInput(value: string): void {
    this.reason.set(value);
  }

  onForcedReasonInput(value: string): void {
    this.forcedReason.set(value);
  }

  cancel(): void {
    this.closed.emit('cancel');
  }

  submitOffboarding(): void {
    if (this.busy() || !this.reasonValid()) {
      return;
    }
    this.busy.set(true);
    this.repeatRun.set(this.state() === 'confirmRepeat');
    this.go('running');
    this.api.offboard(this.participant().id, this.reason()).subscribe({
      next: (attempt) => this.showResult(attempt),
      error: (err: unknown) => this.showError(err, 'offboard'),
    });
  }

  private showResult(attempt: Offboarding): void {
    this.busy.set(false);
    this.result.set(attempt);
    if (attempt.result === 'STOPPED') {
      this.stoppedResult = attempt;
    }
    this.go('result');
    this.changed.emit();
  }

  resultHeading(): string {
    const attempt = this.result();
    const organization = this.org();
    switch (attempt?.result) {
      case 'COMPLETED':
        return this.texts.t('offb.result.completed.heading', { organization });
      case 'FORCED':
        return this.texts.t('offb.result.forced.heading', { organization });
      case 'STOPPED':
        return this.texts.t('offb.result.stopped.heading', { organization });
      case 'INTERRUPTED':
        return this.texts.t('offb.result.interrupted.heading', { organization });
      default:
        return '';
    }
  }

  /** The error state, shown only after the participant is read again (P6). */
  showError(err: unknown, context: ErrorContext): void {
    const failure: Failure = classify(err);
    const code = knownCode(failure);
    const instance = failure.kind === 'answer' ? failure.instance : undefined;
    const base: ErrorView = {
      textKey: errorTextKey(failure, context),
      context,
      instance,
      statusLine: 'none',
      showRepeat: false,
      notFound: code === 'resourceNotFound',
      loginOnClose: code === 'authenticationRequired',
    };
    if (base.notFound || base.loginOnClose) {
      this.finishError(base);
      return;
    }
    this.api.getParticipant(this.participant().id).subscribe({
      next: (read) =>
        this.finishError({
          ...base,
          textKey: errorTextKey(failure, context, { status: read.status, isAuthority: read.isAuthority }),
          statusLine: 'status',
          status: read.status,
          showRepeat: read.status === 'OFFBOARDING' && this.auth.canManage(),
        }),
      error: () => this.finishError({ ...base, statusLine: 'unreadable' }),
    });
  }

  private finishError(view: ErrorView): void {
    this.busy.set(false);
    this.error.set(view);
    this.go('error');
    this.changed.emit();
  }

  close(): void {
    const error = this.state() === 'error' ? this.error() : null;
    if (error?.loginOnClose) {
      this.auth.login();
      return;
    }
    this.closed.emit(error?.notFound ? 'notFound' : 'close');
  }

  repeat(): void {
    this.reason.set('');
    this.reasonTouched.set(false);
    this.error.set(null);
    this.go('confirmRepeat');
  }

  // ----- D2 -----

  openForcedRequest(): void {
    this.forcedReason.set('');
    this.forcedReasonTouched.set(false);
    this.go('forcedRequest');
  }

  cancelForcedRequestDialog(): void {
    if (this.stoppedResult) {
      this.result.set(this.stoppedResult);
      this.go('result');
    } else {
      this.cancel();
    }
  }

  sendForcedRequest(): void {
    if (this.busy() || !this.forcedReasonValid()) {
      return;
    }
    this.busy.set(true);
    this.api.createForcedRequest(this.participant().id, this.forcedReason()).subscribe({
      next: (request) => {
        this.busy.set(false);
        this.request.set(request);
        this.go('forcedSent');
        this.changed.emit();
      },
      error: (err: unknown) => this.showError(err, 'forcedRequest'),
    });
  }

  confirmForced(): void {
    const request = this.request();
    if (this.busy() || !request || this.ownRequest()) {
      return;
    }
    this.busy.set(true);
    this.repeatRun.set(false);
    this.go('running');
    this.api.confirmForcedRequest(this.participant().id, request.id).subscribe({
      next: (attempt) => this.showResult(attempt),
      error: (err: unknown) => this.showError(err, 'forcedReview'),
    });
  }

  cancelForced(): void {
    const request = this.request();
    if (this.busy() || !request) {
      return;
    }
    this.busy.set(true);
    this.api.cancelForcedRequest(this.participant().id, request.id).subscribe({
      next: () => {
        this.busy.set(false);
        this.go('forcedCancelled');
        this.changed.emit();
      },
      error: (err: unknown) => this.showError(err, 'forcedReview'),
    });
  }

  // ----- view helpers -----

  statusText(status: ParticipantStatus | undefined): string {
    return status ? this.texts.t(`participants.status.${status}`) : '';
  }

  outcomeText(check: CheckOutcome): string {
    return this.texts.t(`offb.result.outcome.${check.outcome}`, { activeCount: check.activeCount });
  }

  outcomeHelp(check: CheckOutcome): string {
    if (check.outcome === 'NOT_POSSIBLE' || check.outcome === 'NOT_APPLICABLE') {
      return this.texts.t(`offb.result.outcome.${check.outcome}.help.${check.check}`);
    }
    return '';
  }

  checkName(check: CheckOutcome): string {
    return this.texts.t(`offb.result.check.${check.check}`);
  }
}

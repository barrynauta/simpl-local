import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  Injector,
  OnInit,
  afterNextRender,
  computed,
  effect,
  inject,
  input,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { NgTemplateOutlet } from '@angular/common';
import { ApiService } from './api.service';
import { AuthService } from './auth.service';
import { formatDateTime } from './format';
import { CheckOutcome, ForcedRequest, Offboarding, ParticipantStatus } from './models';
import {
  CloseAction,
  FlowState,
  OffboardFlow,
  StatusLine,
  canRequestForced,
  hasFailed,
  hasNotPossible,
} from './offboard-flow';
import { ReasonFieldComponent, isReasonValid } from './reason-field.component';
import { RunningState } from './running-state';
import { t } from './texts';

export type DialogStart = 'confirm' | 'confirmRepeat' | 'review';

const MARKS: Record<string, string> = { PASSED: '[ok]', FAILED: '[x]', NOT_POSSIBLE: '[?]', NOT_APPLICABLE: '[-]' };

/** D1 (off-boarding) and D2 (forced request) in one modal dialog that moves through its states (P1, P3, P4, P5, P8, P9). */
@Component({
  selector: 'offb-offboard-dialog',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [NgTemplateOutlet, ReasonFieldComponent],
  template: `
    <div class="backdrop">
      <div
        #dialog
        class="dialog"
        role="dialog"
        aria-modal="true"
        tabindex="-1"
        aria-labelledby="dlg-title"
        [attr.aria-describedby]="describedBy()"
        (keydown)="onKeydown($event)"
      >
        <h2 id="dlg-title" class="dialog-title">{{ title() }}</h2>
        <div class="sr-only" role="status" aria-live="polite">{{ announcement() }}</div>

        @switch (kind()) { @case ('confirm') { @if (confirm(); as c) {
        <p id="dlg-intro">{{ text(c.repeat ? 'offb.confirmRepeat.intro' : 'offb.confirm.intro') }}</p>
        @if (!c.repeat) {
        <p>{{ text('offb.confirm.checks') }}</p>
        }
        <p>{{ text(c.repeat ? 'offb.confirmRepeat.effects' : 'offb.confirm.effects') }}</p>
        <p id="dlg-final" class="final">{{ text('offb.confirm.final') }}</p>
        <p class="participant-id">{{ text('offb.confirm.participantId', { participantId: participantId() }) }}</p>
        <offb-reason-field
          [label]="text('offb.confirm.reason.label')"
          [help]="text('offb.confirm.reason.help')"
          [error]="text('offb.confirm.reason.error')"
          [value]="reason()"
          (valueChange)="reason.set($event)"
        />
        <div class="buttons">
          <button type="button" id="dlg-cancel" class="btn" (click)="cancel()">
            {{ text('offb.confirm.cancel') }}
          </button>
          <button
            type="button"
            id="dlg-submit"
            class="btn btn-danger"
            [disabled]="!reasonValid() || flow.busy()"
            (click)="flow.submitOffboard(reason())"
          >
            {{ text(c.repeat ? 'offb.confirmRepeat.submit' : 'offb.confirm.submit') }}
          </button>
        </div>
        } } @case ('running') {
        <p role="status" class="running-status">{{ text('offb.running.aria') }}</p>
        <div class="progress" aria-hidden="true"><div class="progress-bar"></div></div>
        <p>{{ text(running()?.repeat ? 'offb.running.bodyRepeat' : 'offb.running.body') }}</p>
        <p>{{ text('offb.running.keepOpen') }}</p>
        } @case ('result') { @if (result(); as a) {
        <ng-container *ngTemplateOutlet="resultTpl; context: { $implicit: a }" />
        } } @case ('forcedRequest') { @if (forcedRequest(); as f) {
        <p>{{ text('offb.forced.request.intro') }}</p>
        <ng-container
          *ngTemplateOutlet="checksTpl; context: { $implicit: notPossible(f.from.checks), heading: true }"
        />
        <p>{{ text('offb.forced.request.fourEyes') }}</p>
        <p>{{ text('offb.forced.request.notFailed') }}</p>
        <p class="participant-id">{{ text('offb.confirm.participantId', { participantId: participantId() }) }}</p>
        <offb-reason-field
          [label]="text('offb.forced.request.reason.label')"
          [help]="text('offb.forced.request.reason.help')"
          [error]="text('offb.forced.request.reason.error')"
          [value]="reason()"
          (valueChange)="reason.set($event)"
        />
        <div class="buttons">
          <button type="button" id="dlg-cancel" class="btn" (click)="flow.backToResult()">
            {{ text('offb.confirm.cancel') }}
          </button>
          <button
            type="button"
            id="dlg-submit"
            class="btn btn-danger"
            [disabled]="!reasonValid() || flow.busy()"
            (click)="flow.submitForcedRequest(reason())"
          >
            {{ text('offb.forced.request.submit') }}
          </button>
        </div>
        } } @case ('forcedSent') { @if (forcedSent(); as s) {
        <h3 id="dlg-heading" tabindex="-1">{{ text('offb.forced.pending.heading') }}</h3>
        <p>{{ text('offb.forced.pending.body', { expiresAt: date(s.request.expiresAt) }) }}</p>
        <p>{{ text('offb.forced.reason', { reason: s.reason }) }}</p>
        <p>{{ text('offb.forced.reference', { requestId: s.request.id }) }}</p>
        <div class="buttons">
          <button type="button" class="btn" (click)="close()">{{ text('offb.result.close') }}</button>
        </div>
        } } @case ('review') { @if (review(); as r) {
        <p>
          {{
            text('offb.forced.review.intro', {
              requestedBy: r.request.requestedBy,
              requestedAt: date(r.request.requestedAt)
            })
          }}
        </p>
        <p class="reason">{{ text('offb.forced.reason', { reason: r.request.reason }) }}</p>
        <p>{{ text('offb.forced.review.expires', { expiresAt: date(r.request.expiresAt) }) }}</p>
        @if (r.checks !== null) {
        <ng-container *ngTemplateOutlet="checksTpl; context: { $implicit: notPossible(r.checks), heading: true }" />
        } @if (r.own) {
        <p>{{ text('offb.forced.review.ownRequest') }}</p>
        } @else {
        <p>{{ text('offb.forced.review.effects') }}</p>
        <p class="final">{{ text('offb.confirm.final') }}</p>
        }
        <p>{{ text('offb.forced.reference', { requestId: r.request.id }) }}</p>
        <div class="buttons">
          <button type="button" id="dlg-close" class="btn" (click)="close()">{{ text('offb.result.close') }}</button>
          <button type="button" class="btn" [disabled]="flow.busy()" (click)="flow.cancelRequest()">
            {{ text('offb.forced.review.cancelRequest') }}
          </button>
          @if (!r.own) {
          <button type="button" class="btn btn-danger" [disabled]="flow.busy()" (click)="flow.confirmForced()">
            {{ text('offb.forced.review.confirm') }}
          </button>
          }
        </div>
        } } @case ('cancelled') {
        <p id="dlg-heading" tabindex="-1">{{ text('offb.forced.cancelled') }}</p>
        <div class="buttons">
          <button type="button" class="btn" (click)="close()">{{ text('offb.result.close') }}</button>
        </div>
        } @case ('error') { @if (error(); as e) {
        <h3 id="dlg-heading" tabindex="-1">{{ text('offb.error.heading') }}</h3>
        <p class="error-text">{{ text(e.textKey, { organization: organization() }) }}</p>
        @switch (e.line.kind) { @case ('status') {
        <p>{{ text('offb.result.statusNow', { status: statusText(statusOf(e.line)) }) }}</p>
        } @case ('unreadable') {
        <p>{{ text('participants.status.unreadable', { organization: organization() }) }}</p>
        } } @if (e.instance) {
        <p>{{ text('offb.error.reference', { instance: e.instance }) }}</p>
        }
        <div class="buttons">
          <button type="button" class="btn" (click)="close()">{{ text('offb.result.close') }}</button>
          @if (e.canRepeat) {
          <button type="button" class="btn btn-danger" (click)="flow.repeat()">{{ text('offb.result.repeat') }}</button>
          }
        </div>
        } } }
      </div>
    </div>

    <ng-template #checksTpl let-checks let-heading="heading">
      @if (checks.length === 0 && !heading) {
      <p class="checks-not-run">{{ text('offb.result.checks.notRun') }}</p>
      } @else if (checks.length > 0) {
      <h3 class="checks-heading">{{ text('offb.result.checks.heading') }}</h3>
      <ul class="checks">
        @for (c of checks; track c.check) {
        <li class="check" [attr.data-check]="c.check" [attr.data-outcome]="c.outcome">
          <span class="check-name">{{ text('offb.result.check.' + c.check) }}</span>
          <span class="check-outcome"
            ><span class="mark" aria-hidden="true">{{ mark(c) }}</span> {{ outcomeText(c) }}</span
          >
          @if (helpText(c); as help) {
          <span class="check-help">{{ help }}</span>
          }
        </li>
        }
      </ul>
      }
    </ng-template>

    <ng-template #resultTpl let-a>
      <h3 id="dlg-heading" tabindex="-1">{{ resultHeading(a) }}</h3>
      <p>{{ resultBody(a) }}</p>
      @if (a.result === 'FORCED' && a.forcedRequest) {
      <p>{{ text('offb.forced.requestedBy', { requestedBy: a.forcedRequest.requestedBy }) }}</p>
      <p>{{ text('offb.forced.confirmedBy', { confirmedBy: a.forcedRequest.confirmedBy }) }}</p>
      <p>{{ text('offb.forced.reason', { reason: a.forcedRequest.reason }) }}</p>
      }
      <p class="status-now">{{ text('offb.result.statusNow', { status: statusText(a.participant.status) }) }}</p>
      <ng-container *ngTemplateOutlet="checksTpl; context: { $implicit: a.checks, heading: false }" />
      @if (a.result === 'COMPLETED' || a.result === 'FORCED') {
      <p>{{ text('offb.result.revokedCredentials', { revokedCredentials: a.revokedCredentials }) }}</p>
      <p>{{ text('offb.result.disabledAccounts', { disabledAccounts: a.disabledAccounts }) }}</p>
      @if (a.notification !== 'NOT_APPLICABLE') {
      <p class="notification">
        {{ text('offb.result.notification.label') }}: {{ text('offb.result.notification.' + a.notification) }}
      </p>
      } } @if (a.result === 'INTERRUPTED') {
      <p>{{ text('offb.result.revokedCredentials', { revokedCredentials: a.revokedCredentials }) }}</p>
      <p>{{ text('offb.result.disabledAccounts', { disabledAccounts: a.disabledAccounts }) }}</p>
      @if (a.failedRevocations > 0) {
      <p>{{ text('offb.result.failedRevocations', { failedRevocations: a.failedRevocations }) }}</p>
      } @if (a.failedAccounts > 0) {
      <p>{{ text('offb.result.failedAccounts', { failedAccounts: a.failedAccounts }) }}</p>
      } } @if (a.result === 'STOPPED') { @if (failed(a)) {
      <p>{{ text('offb.result.stopped.next.failed') }}</p>
      } @if (notPossibleIn(a)) {
      <p>{{ text('offb.result.stopped.next.notPossible') }}</p>
      } @if (forcedAllowed(a)) {
      <p>{{ text('offb.result.stopped.forcedHint') }}</p>
      } }
      <p>{{ text('offb.result.reference', { offboardingId: a.id }) }}</p>
      <div class="buttons">
        <button type="button" class="btn" (click)="close()">{{ text('offb.result.close') }}</button>
        @if (a.result === 'INTERRUPTED') {
        <button type="button" class="btn btn-danger" (click)="flow.repeat()">{{ text('offb.result.repeat') }}</button>
        } @if (forcedAllowed(a)) {
        <button type="button" class="btn btn-danger" (click)="flow.requestForced()">
          {{ text('offb.result.requestForced') }}
        </button>
        }
      </div>
    </ng-template>
  `,
})
export class OffboardDialogComponent implements OnInit {
  readonly participantId = input.required<string>();
  readonly organization = input.required<string>();
  readonly start = input<DialogStart>('confirm');
  readonly request = input<ForcedRequest | null>(null);
  readonly closed = output<CloseAction>();

  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthService);
  private readonly runningState = inject(RunningState);
  private readonly injector = inject(Injector);
  private readonly dialog = viewChild.required<ElementRef<HTMLElement>>('dialog');

  private flowInstance?: OffboardFlow;
  /** created on first use, when the inputs are set */
  get flow(): OffboardFlow {
    return (this.flowInstance ??= new OffboardFlow(this.api, this.runningState, {
      participantId: this.participantId(),
      organization: this.organization(),
      isOperator: this.auth.isOperator(),
    }));
  }
  readonly reason = signal('');
  readonly reasonValid = computed(() => isReasonValid(this.reason()));

  readonly kind = computed(() => this.flow.state().kind);
  private pick<K extends FlowState['kind']>(kind: K) {
    return computed(() => {
      const s = this.flow.state();
      return s.kind === kind ? (s as Extract<FlowState, { kind: K }>) : null;
    });
  }
  readonly confirm = this.pick('confirm');
  readonly running = this.pick('running');
  readonly forcedRequest = this.pick('forcedRequest');
  readonly forcedSent = this.pick('forcedSent');
  readonly review = this.pick('review');
  readonly error = this.pick('error');
  readonly resultState = this.pick('result');
  readonly result = computed(() => this.resultState()?.attempt ?? null);

  readonly title = computed(() => {
    const org = { organization: this.organization() };
    const s = this.flow.state();
    switch (s.kind) {
      case 'confirm':
        return t(s.repeat ? 'offb.confirmRepeat.title' : 'offb.confirm.title', org);
      case 'running':
        return t('offb.running.title', org);
      case 'forcedRequest':
        return t('offb.forced.request.title', org);
      case 'forcedSent':
      case 'review':
      case 'cancelled':
        return t('offb.forced.review.title', org);
      default:
        return t('offb.result.title', org);
    }
  });

  readonly describedBy = computed(() => {
    const s = this.flow.state();
    return s.kind === 'confirm' ? 'dlg-intro dlg-final' : null;
  });

  readonly announcement = computed(() => {
    const s = this.flow.state();
    if (s.kind === 'running') return t('offb.running.aria');
    if (s.kind === 'result') return this.resultHeading(s.attempt);
    if (s.kind === 'error') return t('offb.error.heading');
    return '';
  });

  constructor() {
    // the reason is never kept from an earlier dialog or attempt (U19)
    effect(() => {
      const kind = this.kind();
      if (kind !== 'confirm' && kind !== 'forcedRequest') {
        this.reason.set('');
      }
    });
    // focus rules at every change of state (P8, M20)
    effect(() => {
      const kind = this.kind();
      afterNextRender(() => this.focusFor(kind), { injector: this.injector });
    });
  }

  ngOnInit(): void {
    const start = this.start();
    if (start === 'review' && this.request()) {
      this.flow.openReview(this.request() as ForcedRequest, this.auth.subject());
    } else {
      this.flow.openConfirm(start === 'confirmRepeat');
    }
  }

  text = t;
  date = formatDateTime;

  statusText(status: ParticipantStatus | string): string {
    return t('participants.status.' + status);
  }
  statusOf(line: StatusLine): ParticipantStatus | '' {
    return line.kind === 'status' ? line.status : '';
  }
  mark(c: CheckOutcome): string {
    return MARKS[c.outcome] ?? '';
  }
  outcomeText(c: CheckOutcome): string {
    return t('offb.result.outcome.' + c.outcome, { activeCount: c.activeCount ?? 0 });
  }
  helpText(c: CheckOutcome): string {
    return c.outcome === 'NOT_POSSIBLE' || c.outcome === 'NOT_APPLICABLE'
      ? t(`offb.result.outcome.${c.outcome}.help.${c.check}`)
      : '';
  }
  notPossible(checks: CheckOutcome[]): CheckOutcome[] {
    return checks.filter((c) => c.outcome === 'NOT_POSSIBLE');
  }
  failed(a: Offboarding): boolean {
    return hasFailed(a);
  }
  notPossibleIn(a: Offboarding): boolean {
    return hasNotPossible(a);
  }
  forcedAllowed(a: Offboarding): boolean {
    return canRequestForced(a);
  }
  resultHeading(a: Offboarding): string {
    const org = { organization: this.organization() };
    return t(
      {
        COMPLETED: 'offb.result.completed.heading',
        FORCED: 'offb.result.forced.heading',
        STOPPED: 'offb.result.stopped.heading',
        INTERRUPTED: 'offb.result.interrupted.heading',
      }[a.result],
      org,
    );
  }
  resultBody(a: Offboarding): string {
    const org = { organization: this.organization() };
    return t(
      {
        COMPLETED: 'offb.result.completed.body',
        FORCED: 'offb.result.forced.body',
        STOPPED: 'offb.result.stopped.body',
        INTERRUPTED: 'offb.result.interrupted.body',
      }[a.result],
      org,
    );
  }

  cancel(): void {
    this.closed.emit('cancel');
  }
  close(): void {
    this.closed.emit(this.flow.close());
  }

  onKeydown(event: KeyboardEvent): void {
    if (event.key === 'Escape') {
      event.stopPropagation();
      const action = this.flow.escape();
      if (action) {
        this.closed.emit(action);
      }
      return;
    }
    if (event.key === 'Tab') {
      this.trapFocus(event);
    }
  }

  private trapFocus(event: KeyboardEvent): void {
    const root = this.dialog().nativeElement;
    const focusable = Array.from(
      root.querySelectorAll<HTMLElement>(
        'button:not([disabled]), textarea:not([disabled]), a[href], [tabindex]:not([tabindex="-1"])',
      ),
    );
    if (focusable.length === 0) {
      event.preventDefault();
      root.focus();
      return;
    }
    const first = focusable[0];
    const last = focusable[focusable.length - 1];
    const active = document.activeElement;
    if (event.shiftKey && (active === first || active === root)) {
      event.preventDefault();
      last.focus();
    } else if (!event.shiftKey && active === last) {
      event.preventDefault();
      first.focus();
    } else if (!root.contains(active)) {
      event.preventDefault();
      first.focus();
    }
  }

  private focusFor(kind: FlowState['kind']): void {
    const root = this.dialog().nativeElement;
    let target: HTMLElement | null = root;
    if (kind === 'confirm' || kind === 'forcedRequest') {
      target = root.querySelector('#dlg-cancel');
    } else if (kind === 'review') {
      target = root.querySelector('#dlg-close');
    } else if (kind !== 'running') {
      target = root.querySelector('#dlg-heading');
    }
    (target ?? root).focus();
  }
}

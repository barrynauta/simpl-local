import { HttpErrorResponse } from '@angular/common/http';
import { NgTemplateOutlet } from '@angular/common';
import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  OnInit,
  computed,
  inject,
  input,
  output,
  signal,
} from '@angular/core';
import { TimeoutError } from 'rxjs';
import { ApiService } from './api.service';
import { AuthService } from './auth.service';
import { Check, ForcedRequest, Offboarding, Participant } from './models';
import { errorKey, Operation, problemCode } from './problem';
import { RunningService } from './running.service';
import { formatDateTime, t } from './texts';

export type DialogMode = 'offboard' | 'repeat' | 'review';
export interface DialogClosed {
  refresh: boolean;
  removed: boolean;
}
type State = 'confirm' | 'running' | 'result' | 'error' | 'forcedRequest' | 'forcedSent' | 'review' | 'cancelled';

const MARKS: Record<string, string> = { PASSED: '✓', FAILED: '✗', NOT_POSSIBLE: '?', NOT_APPLICABLE: '-' };

/** D1 (off-boarding: confirm, running, results, errors) and D2 (forced request, review). */
@Component({
  selector: 'offb-dialog',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [NgTemplateOutlet],
  template: `
    <div class="backdrop">
      <div
        class="dialog"
        role="dialog"
        aria-modal="true"
        id="offb-dialog"
        data-testid="offb-dialog"
        tabindex="-1"
        [attr.aria-labelledby]="'offb-title'"
        [attr.aria-describedby]="describedBy()"
        (keydown)="onKey($event)"
      >
        <h2 id="offb-title" tabindex="-1">{{ title() }}</h2>
        <div class="sr-only" role="status" data-testid="offb-live">{{ live() }}</div>

        @switch (state()) { @case ('confirm') {
        <p id="offb-intro">
          {{ t(variant() === 'repeat' ? 'offb.confirmRepeat.intro' : 'offb.confirm.intro', ctx()) }}
        </p>
        @if (variant() === 'repeat') {
        <p>{{ t('offb.confirmRepeat.effects') }}</p>
        } @else {
        <p>{{ t('offb.confirm.checks') }}</p>
        <p>{{ t('offb.confirm.effects') }}</p>
        }
        <p id="offb-final">{{ t('offb.confirm.final') }}</p>
        <p>{{ t('offb.confirm.participantId', ctx()) }}</p>
        <ng-container
          [ngTemplateOutlet]="reasonTpl"
          [ngTemplateOutletContext]="{
            id: 'offb-reason',
            error: 'offb.confirm.reason.error',
            label: 'offb.confirm.reason.label',
            help: 'offb.confirm.reason.help'
          }"
        />
        <div class="buttons">
          <button
            type="button"
            class="btn"
            id="offb-confirm-cancel"
            data-testid="offb-confirm-cancel"
            data-initial-focus
            (click)="cancelDialog()"
          >
            {{ t('offb.confirm.cancel') }}
          </button>
          <button
            type="button"
            class="btn btn-danger"
            id="offb-submit"
            data-testid="offb-submit"
            [attr.aria-disabled]="!reasonValid() || busy() ? 'true' : null"
            (click)="submitOffboard()"
          >
            {{ t(variant() === 'repeat' ? 'offb.confirmRepeat.submit' : 'offb.confirm.submit') }}
          </button>
        </div>
        } @case ('running') {
        <div class="progress" aria-hidden="true"><div class="bar"></div></div>
        <p>{{ t(variant() === 'repeat' ? 'offb.running.bodyRepeat' : 'offb.running.body') }}</p>
        <p>{{ t('offb.running.keepOpen') }}</p>
        } @case ('result') { @if (result(); as r) {
        <h3 id="offb-heading" data-testid="offb-result-heading" tabindex="-1">{{ resultHeading() }}</h3>
        <p>{{ resultBody() }}</p>
        <p data-testid="offb-status-now">
          {{ t('offb.result.statusNow', { status: t('participants.status.' + r.participant.status) }) }}
        </p>
        @if (r.result === 'FORCED' && r.forcedRequest; as f) {
        <p>{{ t('offb.forced.requestedBy', { requestedBy: f.requestedBy }) }}</p>
        <p>{{ t('offb.forced.confirmedBy', { confirmedBy: f.confirmedBy }) }}</p>
        <p>{{ t('offb.forced.reason', { reason: f.reason }) }}</p>
        } @if (r.result !== 'STOPPED') {
        <h4>{{ t('offb.result.checks.heading') }}</h4>
        @if (r.checks.length === 0) {
        <p data-testid="offb-checks-notrun">{{ t('offb.result.checks.notRun') }}</p>
        } @else {
        <ng-container [ngTemplateOutlet]="checksTpl" [ngTemplateOutletContext]="{ $implicit: r.checks }" />
        }
        <p>{{ t('offb.result.revokedCredentials', { revokedCredentials: r.revokedCredentials }) }}</p>
        <p>{{ t('offb.result.disabledAccounts', { disabledAccounts: r.disabledAccounts }) }}</p>
        @if (r.result === 'INTERRUPTED') { @if (r.failedRevocations > 0) {
        <p>{{ t('offb.result.failedRevocations', { failedRevocations: r.failedRevocations }) }}</p>
        } @if (r.failedAccounts > 0) {
        <p>{{ t('offb.result.failedAccounts', { failedAccounts: r.failedAccounts }) }}</p>
        } } @else {
        <p data-testid="offb-notification">
          <strong>{{ t('offb.result.notification.label') }}:</strong>
          {{ notificationText(r) }}
        </p>
        } } @else {
        <h4>{{ t('offb.result.checks.heading') }}</h4>
        <ng-container [ngTemplateOutlet]="checksTpl" [ngTemplateOutletContext]="{ $implicit: r.checks }" />
        @if (hasFailed(r.checks)) {
        <p>{{ t('offb.result.stopped.next.failed') }}</p>
        } @if (hasNotPossible(r.checks)) {
        <p>{{ t('offb.result.stopped.next.notPossible') }}</p>
        } @if (canForce(r)) {
        <p data-testid="offb-forced-hint">{{ t('offb.result.stopped.forcedHint') }}</p>
        } }
        <p data-testid="offb-reference">{{ t('offb.result.reference', { offboardingId: r.id }) }}</p>
        <div class="buttons">
          <button type="button" class="btn" id="offb-close" data-testid="offb-close" (click)="close()">
            {{ t('offb.result.close') }}
          </button>
          @if (r.result === 'INTERRUPTED') {
          <button type="button" class="btn btn-danger" id="offb-repeat" data-testid="offb-repeat" (click)="toRepeat()">
            {{ t('offb.result.repeat') }}
          </button>
          } @if (canForce(r) && auth.isOperator()) {
          <button
            type="button"
            class="btn"
            id="offb-request-forced"
            data-testid="offb-request-forced"
            (click)="toForcedRequest()"
          >
            {{ t('offb.result.requestForced') }}
          </button>
          }
        </div>
        } } @case ('error') {
        <h3 id="offb-heading" data-testid="offb-error-heading" tabindex="-1">{{ t('offb.error.heading') }}</h3>
        <p data-testid="offb-error-text" id="offb-error">{{ errorText() }}</p>
        @if (errCode() !== 'authenticationRequired' && errCode() !== 'resourceNotFound') {
        <p data-testid="offb-error-status">{{ statusLine() }}</p>
        } @if (errInstance()) {
        <p data-testid="offb-error-reference">{{ t('offb.error.reference', { instance: errInstance() }) }}</p>
        }
        <div class="buttons">
          <button type="button" class="btn" id="offb-close" data-testid="offb-close" (click)="close()">
            {{ t('offb.result.close') }}
          </button>
          @if (latest()?.status === 'OFFBOARDING' && auth.isOperator()) {
          <button type="button" class="btn btn-danger" id="offb-repeat" data-testid="offb-repeat" (click)="toRepeat()">
            {{ t('offb.result.repeat') }}
          </button>
          }
        </div>
        } @case ('forcedRequest') {
        <p id="offb-intro">{{ t('offb.forced.request.intro') }}</p>
        <ng-container [ngTemplateOutlet]="checksTpl" [ngTemplateOutletContext]="{ $implicit: notPossible() }" />
        <p>{{ t('offb.forced.request.fourEyes') }}</p>
        <p id="offb-final">{{ t('offb.forced.request.notFailed') }}</p>
        <p>{{ t('offb.confirm.participantId', ctx()) }}</p>
        <ng-container
          [ngTemplateOutlet]="reasonTpl"
          [ngTemplateOutletContext]="{
            id: 'forced-reason',
            error: 'offb.forced.request.reason.error',
            label: 'offb.forced.request.reason.label',
            help: 'offb.forced.request.reason.help'
          }"
        />
        <div class="buttons">
          <button
            type="button"
            class="btn"
            id="forced-cancel"
            data-testid="forced-cancel"
            data-initial-focus
            (click)="backToResult()"
          >
            {{ t('offb.confirm.cancel') }}
          </button>
          <button
            type="button"
            class="btn btn-danger"
            id="forced-submit"
            data-testid="forced-submit"
            [attr.aria-disabled]="!reasonValid() || busy() ? 'true' : null"
            (click)="submitForced()"
          >
            {{ t('offb.forced.request.submit') }}
          </button>
        </div>
        } @case ('forcedSent') { @if (created(); as c) {
        <h3 id="offb-heading" data-testid="offb-forced-sent" tabindex="-1">{{ t('offb.forced.pending.heading') }}</h3>
        <p>{{ t('offb.forced.pending.body', { expiresAt: fmt(c.expiresAt) }) }}</p>
        <p>{{ t('offb.forced.reason', { reason: c.reason }) }}</p>
        <p>{{ t('offb.forced.reference', { requestId: c.id }) }}</p>
        }
        <div class="buttons">
          <button type="button" class="btn" id="offb-close" data-testid="offb-close" (click)="close()">
            {{ t('offb.result.close') }}
          </button>
        </div>
        } @case ('review') { @if (forced(); as f) {
        <p id="offb-intro">
          {{ t('offb.forced.review.intro', { requestedBy: f.requestedBy, requestedAt: fmt(f.requestedAt) }) }}
        </p>
        <p data-testid="forced-reason-shown">{{ t('offb.forced.reason', { reason: f.reason }) }}</p>
        <p>{{ t('offb.forced.review.expires', { expiresAt: fmt(f.expiresAt) }) }}</p>
        @if (notPossible().length > 0) {
        <h4>{{ t('offb.result.checks.heading') }}</h4>
        <ng-container [ngTemplateOutlet]="checksTpl" [ngTemplateOutletContext]="{ $implicit: notPossible() }" />
        } @if (own()) {
        <p id="offb-final" data-testid="forced-own">{{ t('offb.forced.review.ownRequest') }}</p>
        } @else {
        <p>{{ t('offb.forced.review.effects') }}</p>
        <p id="offb-final">{{ t('offb.confirm.final') }}</p>
        }
        <p>{{ t('offb.forced.reference', { requestId: f.id }) }}</p>
        }
        <div class="buttons">
          <button
            type="button"
            class="btn"
            id="offb-close"
            data-testid="offb-close"
            data-initial-focus
            (click)="close()"
          >
            {{ t('offb.result.close') }}
          </button>
          <button
            type="button"
            class="btn"
            id="forced-cancel-request"
            data-testid="forced-cancel-request"
            [attr.aria-disabled]="busy() ? 'true' : null"
            (click)="cancelRequest()"
          >
            {{ t('offb.forced.review.cancelRequest') }}
          </button>
          @if (!own()) {
          <button
            type="button"
            class="btn btn-danger"
            id="forced-confirm"
            data-testid="forced-confirm"
            [attr.aria-disabled]="busy() ? 'true' : null"
            (click)="confirmForced()"
          >
            {{ t('offb.forced.review.confirm') }}
          </button>
          }
        </div>
        } @case ('cancelled') {
        <p id="offb-heading" data-testid="forced-cancelled" tabindex="-1">{{ t('offb.forced.cancelled') }}</p>
        <div class="buttons">
          <button type="button" class="btn" id="offb-close" data-testid="offb-close" (click)="close()">
            {{ t('offb.result.close') }}
          </button>
        </div>
        } }
      </div>
    </div>

    <ng-template #reasonTpl let-id="id" let-error="error" let-label="label" let-help="help">
      <div class="field">
        <label [for]="id">{{ t(label) }}</label>
        <textarea
          [id]="id"
          [attr.data-testid]="id"
          rows="4"
          maxlength="2000"
          [value]="reason()"
          [attr.aria-describedby]="id + '-help' + (showReasonError() ? ' ' + id + '-error' : '')"
          [attr.aria-invalid]="showReasonError() ? 'true' : null"
          (input)="onReason($event)"
          (blur)="touched.set(true)"
        ></textarea>
        <div class="help" [id]="id + '-help'">{{ t(help) }}</div>
        @if (showReasonError()) {
        <div class="field-error" [id]="id + '-error'" [attr.data-testid]="id + '-error'">{{ t(error) }}</div>
        }
      </div>
    </ng-template>

    <ng-template #checksTpl let-list>
      <ul class="checks" data-testid="offb-checks">
        @for (c of list; track c.check) {
        <li [attr.data-testid]="'check-' + c.check" [class]="'check check-' + c.outcome">
          <span class="mark" aria-hidden="true">{{ mark(c.outcome) }}</span>
          <strong>{{ t('offb.result.check.' + c.check) }}</strong
          >: <span>{{ outcomeText(c) }}</span>
          @if (c.outcome === 'NOT_POSSIBLE' || c.outcome === 'NOT_APPLICABLE') {
          <div class="help">{{ t('offb.result.outcome.' + c.outcome + '.help.' + c.check) }}</div>
          }
        </li>
        }
      </ul>
    </ng-template>
  `,
})
export class OffboardDialogComponent implements OnInit {
  protected readonly t = t;
  protected readonly auth = inject(AuthService);
  private readonly api = inject(ApiService);
  private readonly running = inject(RunningService);
  private readonly host = inject(ElementRef<HTMLElement>);

  readonly participant = input.required<Participant>();
  readonly mode = input<DialogMode>('offboard');
  readonly forced = input<ForcedRequest | null>(null);
  readonly closed = output<DialogClosed>();

  protected readonly state = signal<State>('confirm');
  protected readonly reason = signal('');
  protected readonly touched = signal(false);
  protected readonly refused = signal(false);
  protected readonly busy = signal(false);
  protected readonly result = signal<Offboarding | null>(null);
  protected readonly created = signal<ForcedRequest | null>(null);
  protected readonly latest = signal<Participant | null>(null);
  protected readonly rereadFailed = signal(false);
  protected readonly errCode = signal<string | null>(null);
  protected readonly errNoAnswer = signal(false);
  protected readonly errInstance = signal('');
  protected readonly errOp = signal<Operation>('offboard');
  protected readonly reviewChecks = signal<Check[]>([]);
  protected readonly variant = signal<DialogMode>('offboard');

  protected readonly ctx = computed(() => ({
    organization: this.participant().organization,
    participantId: this.participant().id,
  }));
  protected readonly reasonValid = computed(() => {
    const r = this.reason();
    return r.length >= 20 && r.length <= 2000 && /\S/.test(r) && r.trim().length >= 20;
  });
  protected readonly showReasonError = computed(() => this.refused() || (this.touched() && !this.reasonValid()));
  protected readonly own = computed(() => this.auth.isSelf(this.forced()?.requestedBy ?? ''));
  protected readonly notPossible = computed<Check[]>(() => {
    const checks = this.state() === 'review' ? this.reviewChecks() : this.result()?.checks ?? [];
    return checks.filter((c) => c.outcome === 'NOT_POSSIBLE');
  });
  protected readonly describedBy = computed(() => {
    const s = this.state();
    return s === 'confirm' || s === 'forcedRequest' || s === 'review'
      ? 'offb-intro offb-final'
      : s === 'error'
      ? 'offb-error'
      : null;
  });
  protected readonly title = computed(() => {
    switch (this.state()) {
      case 'confirm':
        return t(this.variant() === 'repeat' ? 'offb.confirmRepeat.title' : 'offb.confirm.title', this.ctx());
      case 'running':
        return t('offb.running.title', this.ctx());
      case 'result':
      case 'error':
        return t('offb.result.title', this.ctx());
      case 'forcedRequest':
        return t('offb.forced.request.title', this.ctx());
      default:
        return t('offb.forced.review.title', this.ctx());
    }
  });
  protected readonly live = computed(() => {
    if (this.state() === 'running') {
      return t('offb.running.aria');
    }
    return this.state() === 'result' ? this.resultHeading() : this.state() === 'error' ? t('offb.error.heading') : '';
  });
  protected readonly errorText = computed(() => {
    if (this.errNoAnswer()) {
      return t('offb.error.noAnswer');
    }
    const p = this.latest();
    return t(
      errorKey(this.errCode(), { operation: this.errOp(), status: p?.status, isAuthority: p?.isAuthority }),
      this.ctx()
    );
  });
  protected readonly statusLine = computed(() => {
    const p = this.latest();
    return this.rereadFailed() || !p
      ? t('participants.status.unreadable', this.ctx())
      : t('offb.result.statusNow', { status: t('participants.status.' + p.status) });
  });

  ngOnInit(): void {
    this.variant.set(this.mode());
    if (this.mode() === 'review') {
      this.state.set('review');
      const f = this.forced();
      if (f) {
        this.api.getOffboarding(this.participant().id, f.basedOnOffboardingId).subscribe({
          next: (o) => this.reviewChecks.set(o.checks ?? []),
          error: () => this.reviewChecks.set([]),
        });
      }
    }
    this.focusSoon('[data-initial-focus]');
  }

  protected fmt = formatDateTime;
  protected mark(outcome: string): string {
    return MARKS[outcome] ?? '';
  }

  protected outcomeText(c: Check): string {
    return t('offb.result.outcome.' + c.outcome, { activeCount: c.activeCount });
  }

  protected hasFailed(checks: Check[]): boolean {
    return checks.some((c) => c.outcome === 'FAILED');
  }

  protected hasNotPossible(checks: Check[]): boolean {
    return checks.some((c) => c.outcome === 'NOT_POSSIBLE');
  }

  protected canForce(r: Offboarding): boolean {
    return r.result === 'STOPPED' && this.hasNotPossible(r.checks) && !this.hasFailed(r.checks);
  }

  protected notificationText(r: Offboarding): string {
    return r.notification === 'NOT_APPLICABLE' ? '' : t('offb.result.notification.' + r.notification);
  }

  protected resultHeading(): string {
    const r = this.result();
    return r ? t('offb.result.' + r.result.toLowerCase() + '.heading', this.ctx()) : '';
  }

  protected resultBody(): string {
    const r = this.result();
    return r ? t('offb.result.' + r.result.toLowerCase() + '.body', this.ctx()) : '';
  }

  protected onReason(ev: Event): void {
    this.reason.set((ev.target as HTMLTextAreaElement).value);
    this.refused.set(false);
  }

  protected onKey(ev: KeyboardEvent): void {
    if (ev.key === 'Escape') {
      ev.preventDefault();
      const s = this.state();
      if (s === 'running') {
        return;
      }
      if (s === 'confirm') {
        this.cancelDialog();
      } else if (s === 'forcedRequest') {
        this.backToResult();
      } else {
        this.close();
      }
    } else if (ev.key === 'Tab') {
      const items = Array.from(
        (this.host.nativeElement as HTMLElement).querySelectorAll<HTMLElement>(
          'button, textarea, [href], [tabindex="0"]'
        )
      );
      if (items.length === 0) {
        ev.preventDefault();
        return;
      }
      const first = items[0];
      const last = items[items.length - 1];
      const active = document.activeElement;
      if (ev.shiftKey && (active === first || !items.includes(active as HTMLElement))) {
        ev.preventDefault();
        last.focus();
      } else if (!ev.shiftKey && active === last) {
        ev.preventDefault();
        first.focus();
      }
    }
  }

  protected cancelDialog(): void {
    this.closed.emit({ refresh: false, removed: false });
  }

  protected close(): void {
    if (this.state() === 'error' && this.errCode() === 'authenticationRequired') {
      void this.auth.login();
      return;
    }
    this.closed.emit({ refresh: true, removed: this.state() === 'error' && this.errCode() === 'resourceNotFound' });
  }

  protected toRepeat(): void {
    this.resetForm();
    this.variant.set('repeat');
    this.state.set('confirm');
    this.focusSoon('[data-initial-focus]');
  }

  protected toForcedRequest(): void {
    this.resetForm();
    this.state.set('forcedRequest');
    this.focusSoon('[data-initial-focus]');
  }

  protected backToResult(): void {
    this.state.set('result');
    this.focusSoon('#offb-heading');
  }

  private resetForm(): void {
    this.reason.set('');
    this.touched.set(false);
    this.refused.set(false);
    this.busy.set(false);
  }

  protected submitOffboard(): void {
    this.touched.set(true);
    if (!this.reasonValid() || this.busy()) {
      return;
    }
    this.busy.set(true);
    this.begin();
    this.api.offboard(this.participant().id, this.reason()).subscribe({
      next: (o) => this.show(o),
      error: (e) => this.fail(e, 'offboard'),
    });
  }

  protected confirmForced(): void {
    const f = this.forced();
    if (!f || this.busy() || this.own()) {
      return;
    }
    this.busy.set(true);
    this.begin();
    this.api.confirmForced(this.participant().id, f.id).subscribe({
      next: (o) => this.show(o),
      error: (e) => this.fail(e, 'forcedConfirm'),
    });
  }

  protected cancelRequest(): void {
    const f = this.forced();
    if (!f || this.busy()) {
      return;
    }
    this.busy.set(true);
    this.api.cancelForced(this.participant().id, f.id).subscribe({
      next: () => {
        this.busy.set(false);
        this.state.set('cancelled');
        this.focusSoon('#offb-heading');
      },
      error: (e) => this.fail(e, 'forcedCancel'),
    });
  }

  protected submitForced(): void {
    this.touched.set(true);
    if (!this.reasonValid() || this.busy()) {
      return;
    }
    this.busy.set(true);
    this.api.createForcedRequest(this.participant().id, this.reason()).subscribe({
      next: (c) => {
        this.busy.set(false);
        this.created.set(c);
        this.state.set('forcedSent');
        this.focusSoon('#offb-heading');
      },
      error: (e) => this.fail(e, 'forcedCreate'),
    });
  }

  private begin(): void {
    this.running.running.set(true);
    this.state.set('running');
    this.focusSoon('#offb-dialog');
  }

  private end(): void {
    this.running.running.set(false);
    this.busy.set(false);
  }

  private show(o: Offboarding): void {
    this.end();
    this.result.set(o);
    this.state.set('result');
    this.focusSoon('#offb-heading');
  }

  private fail(e: unknown, op: Operation): void {
    this.end();
    const http = e instanceof HttpErrorResponse ? e : null;
    const noAnswer =
      e instanceof TimeoutError ||
      (e as { name?: string })?.name === 'TimeoutError' ||
      (http !== null && http.status === 0);
    const code = noAnswer || !http ? null : problemCode(http.error);
    const detail = (http?.error as { detail?: string } | null)?.detail ?? '';
    const form = op === 'offboard' || op === 'forcedCreate';
    if (code === 'invalidInput' && form && /reason/i.test(detail)) {
      this.refused.set(true);
      this.state.set(op === 'offboard' ? 'confirm' : 'forcedRequest');
      this.focusSoon('textarea');
      return;
    }
    this.errOp.set(op);
    this.errNoAnswer.set(noAnswer || (!http && !code));
    this.errCode.set(code);
    this.errInstance.set((http?.error as { instance?: string } | null)?.instance ?? '');
    this.latest.set(null);
    this.rereadFailed.set(false);
    this.state.set('error');
    this.focusSoon('#offb-heading');
    if (code === 'authenticationRequired' || code === 'resourceNotFound') {
      return;
    }
    this.api.getParticipant(this.participant().id).subscribe({
      next: (p) => this.latest.set(p),
      error: () => this.rereadFailed.set(true),
    });
  }

  private focusSoon(selector: string): void {
    setTimeout(() => (this.host.nativeElement as HTMLElement).querySelector<HTMLElement>(selector)?.focus(), 0);
  }
}

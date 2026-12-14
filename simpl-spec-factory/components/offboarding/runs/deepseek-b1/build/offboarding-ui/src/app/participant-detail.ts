import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { NgFor, NgIf, SlicePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { api, Participant, Offboarding, ForcedRequest, ApiError } from './api';
import { t, statusLabels, checkLabels, outcomeLabels } from './texts';
import { hasRole, userId, login } from './config';

@Component({
  selector: 'app-participant-detail',
  standalone: true,
  imports: [RouterLink, NgFor, NgIf, SlicePipe, FormsModule],
  template: `
    <div class="container">
      <a [routerLink]="['/identity-provider/participants']">{{ back }}</a>
      <h1>{{ p?.organization || '' }}</h1>

      <p *ngIf="loading">{{ loadingText }}</p>
      <p *ngIf="error">{{ errorText }}</p>

      <div *ngIf="p && !loading">
        <dl>
          <dt>{{ fieldOrganisation }}</dt><dd>{{ p.organization }}</dd>
          <dt>{{ fieldId }}</dt><dd>{{ p.id }}</dd>
          <dt>{{ fieldStatus }}</dt><dd>{{ statusLabels[p.status || ''] || p.status }}</dd>
          <dt>{{ fieldStatusSince }}</dt><dd>{{ (p.statusChangeTimestamp || '') | slice:0:10 }}</dd>
          <dt>{{ fieldContactEmail }}</dt><dd>{{ p.applicantEmail || '' }}</dd>
          <dt>{{ fieldCreated }}</dt><dd>{{ (p.creationTimestamp || '') | slice:0:10 }}</dd>
        </dl>

        <div *ngIf="canAct" style="margin:16px 0;">
          <span *ngIf="p.status === 'ACTIVE' || p.status === 'OFFBOARDING'">
            <button class="primary"
              [attr.aria-label]="(p.status === 'ACTIVE' ? offboardAria : repeatAria).replace('{organization}', p.organization)"
              (click)="startOffboard()">{{ p.status === 'ACTIVE' ? offboardLabel : repeatLabel }}</button>
          </span>
          <span *ngIf="p.status === 'OFFBOARDED'" class="tooltip-wrap" tabindex="0">
            <button class="primary" aria-disabled="true" tabindex="-1">{{ offboardLabel }}</button>
            <span class="tooltip">{{ disabledOffboarded }}</span>
          </span>
          <button class="secondary" *ngIf="forcedRequest?.state === 'PENDING'" (click)="openReview()" style="margin-left:8px;">{{ reviewLabel }}</button>
        </div>

        <div *ngIf="p.status === 'OFFBOARDING'" class="note">{{ offboardingNote }}</div>
        <div *ngIf="forcedRequest?.state === 'PENDING'" class="note">{{ forcedPending }}</div>
      </div>
    </div>

    <dialog [open]="dialogState !== 'closed'" (close)="dialogState = 'closed'">

      <div *ngIf="dialogState === 'confirm' || dialogState === 'repeat'">
        <h2>{{ dialogTitle }}</h2>
        <p>{{ dialogIntro }}</p>
        <p>{{ dialogChecks }}</p>
        <p>{{ dialogEffects }}</p>
        <p>{{ dialogFinal }}</p>
        <label for="reason">{{ reasonLabel }}</label>
        <textarea id="reason" [(ngModel)]="reason" rows="4" [attr.aria-describedby]="'reason-help'"></textarea>
        <p id="reason-help" class="help">{{ reasonHelp }}</p>
        <p *ngIf="reasonError" class="error">{{ reasonErrorText }}</p>
        <div style="margin-top:12px;">
          <button class="secondary" (click)="closeDialog()">{{ cancel }}</button>
          <button class="danger" (click)="submit()" style="margin-left:8px;">{{ submitLabel }}</button>
        </div>
      </div>

      <div *ngIf="dialogState === 'request'">
        <h2>{{ dialogTitle }}</h2>
        <p>{{ dialogIntro }}</p>
        <p>{{ dialogFourEyes }}</p>
        <p *ngIf="dialogNotFailed">{{ dialogNotFailed }}</p>
        <label for="reason">{{ reasonLabel }}</label>
        <textarea id="reason" [(ngModel)]="reason" rows="4" [attr.aria-describedby]="'reason-help'"></textarea>
        <p id="reason-help" class="help">{{ reasonHelp }}</p>
        <p *ngIf="reasonError" class="error">{{ reasonErrorText }}</p>
        <div style="margin-top:12px;">
          <button class="secondary" (click)="closeDialog()">{{ cancel }}</button>
          <button class="danger" (click)="submit()" style="margin-left:8px;">{{ submitLabel }}</button>
        </div>
      </div>

      <div *ngIf="dialogState === 'review'">
        <h2>{{ dialogTitle }}</h2>
        <p>{{ dialogIntro }}</p>
        <p>{{ reviewReason }}</p>
        <p *ngIf="reviewExpires">{{ reviewExpires }}</p>
        <p>{{ dialogEffects }}</p>
        <div style="margin-top:12px;">
          <button class="secondary" (click)="closeDialog()">{{ cancel }}</button>
          <button *ngIf="!ownRequest" class="danger" (click)="submit()" style="margin-left:8px;">{{ submitLabel }}</button>
          <button *ngIf="ownRequest" class="danger" (click)="cancelRequest()" style="margin-left:8px;">{{ cancelRequestLabel }}</button>
        </div>
      </div>

      <div *ngIf="dialogState === 'running'">
        <h2>{{ runningTitle }}</h2>
        <p>{{ runningBody }}</p>
        <p>{{ runningKeepOpen }}</p>
      </div>

      <div *ngIf="dialogState === 'result' && result">
        <h2>{{ resultHeading }}</h2>
        <p>{{ resultBody }}</p>
        <p>{{ statusNow }}</p>
        <p>{{ reference }}</p>
        <p *ngIf="result.failedRevocations !== undefined">{{ failedRevocationsText }}</p>
        <p *ngIf="result.failedAccounts !== undefined">{{ failedAccountsText }}</p>
        <p *ngIf="result.notification">{{ notificationLabel }}: {{ notificationLabelFor(result.notification) }}</p>
        <h3>{{ checksHeading }}</h3>
        <ul>
          <li *ngFor="let c of result.checks">
            {{ checkLabels[c.check] }}: {{ outcomeLabel(c) }}
            <span *ngIf="c.outcome === 'NOT_POSSIBLE'" class="help">{{ notPossibleHelp(c.check) }}</span>
          </li>
        </ul>
        <div *ngIf="result.result === 'STOPPED'">
          <p>{{ stoppedNext }}</p>
          <p *ngIf="forceable" class="help">{{ forcedHint }}</p>
          <button *ngIf="forceable" class="danger" (click)="openRequest()" style="margin-top:12px;">{{ requestForcedLabel }}</button>
        </div>
        <div style="margin-top:12px;">
          <button class="primary" (click)="closeDialog()">{{ close }}</button>
        </div>
      </div>

      <div *ngIf="dialogState === 'error'">
        <h2>{{ errorHeading }}</h2>
        <p>{{ errorMessage }}</p>
        <p *ngIf="errorInstance">{{ errorInstance }}</p>
        <div style="margin-top:12px;">
          <button class="primary" (click)="closeAfterError()">{{ close }}</button>
        </div>
      </div>

      <div *ngIf="dialogState === 'requested'">
        <h2>{{ requestedHeading }}</h2>
        <p>{{ requestedBody }}</p>
        <p>{{ requestReference }}</p>
        <div style="margin-top:12px;">
          <button class="primary" (click)="closeDialog()">{{ close }}</button>
        </div>
      </div>

      <div *ngIf="dialogState === 'cancelled'">
        <h2>{{ cancelledHeading }}</h2>
        <p>{{ cancelledBody }}</p>
        <div style="margin-top:12px;">
          <button class="primary" (click)="closeDialog()">{{ close }}</button>
        </div>
      </div>
    </dialog>
  `,
  styles: [
    '.tooltip-wrap { position: relative; display: inline-block; }',
    '.tooltip { visibility: hidden; position: absolute; background: #333; color: #fff; padding: 6px 8px; border-radius: 4px; bottom: 120%; left: 0; white-space: nowrap; z-index: 10; }',
    '.tooltip-wrap:hover .tooltip, .tooltip-wrap:focus .tooltip, .tooltip-wrap:focus-within .tooltip { visibility: visible; }',
    'dt { font-weight: 600; margin-top: 8px; } dd { margin-left: 0; }',
  ],
})
export class ParticipantDetail implements OnInit {
  back = t('participants.detail.back');
  loadingText = t('participants.list.loading');
  errorText = t('participants.list.error');
  fieldOrganisation = t('participants.detail.field.organisation');
  fieldId = t('participants.detail.field.id');
  fieldStatus = t('participants.detail.field.status');
  fieldStatusSince = t('participants.detail.field.statusSince');
  fieldContactEmail = t('participants.detail.field.contactEmail');
  fieldCreated = t('participants.detail.field.created');
  offboardLabel = t('participants.action.offboard');
  offboardAria = t('participants.action.offboard.aria');
  repeatLabel = t('participants.action.repeatOffboard');
  repeatAria = t('participants.action.repeatOffboard.aria');
  reviewLabel = t('participants.action.reviewForced');
  disabledOffboarded = t('participants.action.disabled.offboarded');
  offboardingNote = t('participants.status.OFFBOARDING.detail');
  forcedPending = t('participants.status.forcedPending');
  cancel = t('offb.confirm.cancel');
  close = t('offb.result.close');
  checksHeading = t('offb.result.checks.heading');
  statusLabels = statusLabels;
  checkLabels = checkLabels;
  outcomeLabels = outcomeLabels;
  reasonLabel = t('offb.confirm.reason.label');
  reasonHelp = t('offb.confirm.reason.help');
  reasonErrorText = t('offb.confirm.reason.error');
  errorHeading = t('offb.error.heading');
  requestForcedLabel = t('offb.result.requestForced');
  cancelRequestLabel = t('offb.forced.review.cancelRequest');
  notificationLabel = t('offb.result.notification.label');

  p: Participant | null = null;
  loading = false;
  error = false;
  forcedRequest: ForcedRequest | null = null;
  ownRequest = false;

  dialogState: string = 'closed';
  reason = '';
  result: Offboarding | null = null;
  dialogTitle = '';
  dialogIntro = '';
  dialogChecks = '';
  dialogEffects = '';
  dialogFinal = '';
  dialogFourEyes = '';
  dialogNotFailed = '';
  submitLabel = '';
  runningTitle = '';
  runningBody = '';
  runningKeepOpen = t('offb.running.keepOpen');
  reasonError = false;
  resultHeading = '';
  resultBody = '';
  statusNow = '';
  reference = '';
  failedRevocationsText = '';
  failedAccountsText = '';
  stoppedNext = '';
  forcedHint = '';
  forceable = false;
  errorMessage = '';
  errorInstance = '';
  requestedHeading = '';
  requestedBody = '';
  requestReference = '';
  reviewReason = '';
  reviewExpires = '';
  cancelledHeading = t('offb.forced.review.title');
  cancelledBody = t('offb.forced.cancelled');

  private participantId = '';

  constructor(private route: ActivatedRoute, private router: Router) {}

  get canAct(): boolean {
    return hasRole('IATTR_M');
  }

  ngOnInit() {
    this.participantId = this.route.snapshot.paramMap.get('participantId') || '';
    this.load();
    this.route.queryParamMap.subscribe((q) => {
      if (q.get('offboard') === '1') this.startOffboard();
      if (q.get('review') === '1') this.openReview();
    });
  }

  load() {
    this.loading = true;
    this.error = false;
    api.getParticipant(this.participantId)
      .then((p) => {
        this.p = p;
        this.loading = false;
        return api.listForcedRequests(this.participantId).catch(() => ({ items: [] as ForcedRequest[] }));
      })
      .then((fr) => {
        this.forcedRequest = (fr.items || []).find((r) => r.state === 'PENDING') || null;
      })
      .catch(() => {
        this.error = true;
        this.loading = false;
      });
  }

  startOffboard() {
    const repeat = this.p?.status === 'OFFBOARDING';
    this.dialogState = repeat ? 'repeat' : 'confirm';
    this.reason = '';
    this.reasonError = false;
    const org = this.p?.organization || '';
    if (repeat) {
      this.dialogTitle = t('offb.confirmRepeat.title', { organization: org });
      this.dialogIntro = t('offb.confirmRepeat.intro', { organization: org });
      this.dialogChecks = '';
      this.dialogEffects = t('offb.confirmRepeat.effects', { organization: org });
      this.dialogFinal = t('offb.confirm.final');
      this.submitLabel = t('offb.confirmRepeat.submit');
    } else {
      this.dialogTitle = t('offb.confirm.title', { organization: org });
      this.dialogIntro = t('offb.confirm.intro', { organization: org });
      this.dialogChecks = t('offb.confirm.checks');
      this.dialogEffects = t('offb.confirm.effects', { organization: org });
      this.dialogFinal = t('offb.confirm.final');
      this.submitLabel = t('offb.confirm.submit');
    }
  }

  openReview() {
    const fr = this.forcedRequest;
    if (!fr) return;
    this.ownRequest = fr.requestedBy === userId();
    this.dialogState = 'review';
    const org = this.p?.organization || '';
    this.dialogTitle = t('offb.forced.review.title', { organization: org });
    this.dialogIntro = this.ownRequest
      ? t('offb.forced.review.ownRequest')
      : t('offb.forced.review.intro', { requestedBy: fr.requestedBy, requestedAt: fr.requestedAt });
    this.reviewReason = t('offb.forced.reason', { reason: fr.reason });
    this.reviewExpires = this.ownRequest ? '' : t('offb.forced.review.expires', { expiresAt: fr.expiresAt });
    this.dialogEffects = t('offb.forced.review.effects', {});
    this.submitLabel = t('offb.forced.review.confirm');
  }

  openRequest() {
    this.dialogState = 'request';
    this.reason = '';
    this.reasonError = false;
    const org = this.p?.organization || '';
    this.dialogTitle = t('offb.forced.request.title', { organization: org });
    this.dialogIntro = t('offb.forced.request.intro');
    this.dialogFourEyes = t('offb.forced.request.fourEyes');
    this.dialogNotFailed = t('offb.forced.request.notFailed');
    this.submitLabel = t('offb.forced.request.submit');
    this.reasonLabel = t('offb.forced.request.reason.label');
    this.reasonHelp = t('offb.forced.request.reason.help');
    this.reasonErrorText = t('offb.forced.request.reason.error');
  }

  submit() {
    if (this.dialogState === 'confirm' || this.dialogState === 'repeat') {
      if (!this.validReason()) return;
      this.runningTitle = t('offb.running.title', { organization: this.p?.organization || '' });
      this.runningBody = t(this.dialogState === 'repeat' ? 'offb.running.bodyRepeat' : 'offb.running.body', {});
      this.dialogState = 'running';
      api.offboard(this.participantId, this.reason)
        .then((r) => this.showResult(r))
        .catch((e) => this.showError(e));
    } else if (this.dialogState === 'review') {
      this.runningTitle = t('offb.running.title', { organization: this.p?.organization || '' });
      this.runningBody = t('offb.running.body', {});
      this.dialogState = 'running';
      api.confirmForcedRequest(this.participantId, this.forcedRequest!.id)
        .then((r) => this.showResult(r))
        .catch((e) => this.showError(e));
    } else if (this.dialogState === 'request') {
      if (!this.validReason()) return;
      api.createForcedRequest(this.participantId, this.reason)
        .then((fr) => {
          this.dialogState = 'requested';
          this.requestedHeading = t('offb.forced.pending.heading', {});
          this.requestedBody = t('offb.forced.pending.body', { expiresAt: fr.expiresAt });
          this.requestReference = t('offb.forced.reference', { requestId: fr.id });
          this.load();
        })
        .catch((e) => this.showError(e));
    }
  }

  cancelRequest() {
    api.cancelForcedRequest(this.participantId, this.forcedRequest!.id)
      .then(() => {
        this.dialogState = 'cancelled';
        this.load();
      })
      .catch((e) => this.showError(e));
  }

  validReason(): boolean {
    if (this.reason.trim().length < 20) {
      this.reasonError = true;
      return false;
    }
    this.reasonError = false;
    return true;
  }

  showResult(r: Offboarding) {
    this.result = r;
    this.dialogState = 'result';
    const org = this.p?.organization || '';
    if (r.result === 'COMPLETED') {
      this.resultHeading = t('offb.result.completed.heading', { organization: org });
      this.resultBody = t('offb.result.completed.body', { organization: org });
    } else if (r.result === 'FORCED') {
      this.resultHeading = t('offb.result.forced.heading', { organization: org });
      this.resultBody = t('offb.result.forced.body', { organization: org });
    } else if (r.result === 'STOPPED') {
      this.resultHeading = t('offb.result.stopped.heading');
      this.resultBody = t('offb.result.stopped.body', { organization: org });
      const notPossible = (r.checks || []).some((c) => c.outcome === 'NOT_POSSIBLE');
      const anyFailed = (r.checks || []).some((c) => c.outcome === 'FAILED');
      const anyActive = (r.checks || []).some((c) => c.outcome === 'FAILED' && (c.activeCount ?? 0) > 0);
      this.forceable = notPossible && !anyActive;
      this.forcedHint = t('offb.result.stopped.forcedHint');
      this.stoppedNext = t(this.forceable ? 'offb.result.stopped.next.notPossible' : 'offb.result.stopped.next.failed');
    } else {
      this.resultHeading = t('offb.result.interrupted.heading');
      this.resultBody = t('offb.result.interrupted.body', { organization: org });
    }
    this.statusNow = t('offb.result.statusNow', { status: statusLabels[r.participant.status] || r.participant.status });
    this.reference = t('offb.result.reference', { offboardingId: r.id });
    this.failedRevocationsText = t('offb.result.failedRevocations', { failedRevocations: r.failedRevocations });
    this.failedAccountsText = t('offb.result.failedAccounts', { failedAccounts: r.failedAccounts });
    this.load();
  }

  notificationLabelFor(n: string): string {
    return t('offb.result.notification.' + n);
  }

  outcomeLabel(c: { check: string; outcome: string; activeCount?: number }): string {
    if (c.outcome === 'FAILED') {
      return t('offb.result.outcome.FAILED', { activeCount: c.activeCount ?? 0 });
    }
    return outcomeLabels[c.outcome] || c.outcome;
  }

  notPossibleHelp(check: string): string {
    return t('offb.result.outcome.NOT_POSSIBLE.help.' + check);
  }

  showError(e: unknown) {
    this.dialogState = 'error';
    this.errorInstance = '';
    if (e instanceof ApiError) {
      const suffix = (e.problem?.type || '').split(':').pop() || 'unknown';
      if (e.status === 401) {
        this.errorMessage = t('offb.error.authenticationRequired');
      } else {
        this.errorMessage = t('offb.error.' + suffix, { organization: this.p?.organization || '' });
      }
      if (e.problem?.instance) {
        this.errorInstance = t('offb.error.reference', { instance: e.problem.instance });
      }
    } else {
      this.errorMessage = t('offb.error.unknown');
    }
  }

  closeAfterError() {
    if (this.errorMessage === t('offb.error.authenticationRequired')) {
      login();
      return;
    }
    this.closeDialog();
  }

  closeDialog() {
    this.dialogState = 'closed';
    this.reason = '';
    this.reasonError = false;
  }
}

import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  Injector,
  OnInit,
  afterNextRender,
  computed,
  inject,
  signal,
} from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { ActionButtonComponent } from './action-button.component';
import { participantActions } from './actions';
import { ApiService, asApiError } from './api.service';
import { AuthService } from './auth.service';
import { CredentialAction, credentialCall } from './credential-actions';
import { formatDateTime } from './format';
import { toQueryParams } from './list-query';
import { parseStatuses, parsePage } from './list-query';
import { ForcedRequest, Participant } from './models';
import { CloseAction } from './offboard-flow';
import { DialogStart, OffboardDialogComponent } from './offboard-dialog.component';
import { t } from './texts';

interface OpenDialog {
  start: DialogStart;
  request: ForcedRequest | null;
  opener: HTMLElement | null;
}

/** SC2: one participant, its status and since when, and the actions on it (OFFB-18, OFFB-20, OFFB-27). */
@Component({
  selector: 'offb-participant-detail',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink, ActionButtonComponent, OffboardDialogComponent],
  template: `
    <div [attr.inert]="dialog() ? '' : null">
      <a class="back-link" id="back-link" routerLink="/identity-provider/participants" [queryParams]="backQuery()">{{
        text('participants.detail.back')
      }}</a>

      @if (loading()) {
      <p class="loading" role="status">{{ text('participants.list.loading') }}</p>
      } @else if (loadError()) {
      <p class="error" role="alert">{{ text('participants.list.error') }}</p>
      <button type="button" class="btn" (click)="load()">{{ text('participants.list.retry') }}</button>
      } @else if (participant(); as p) {
      <h1 id="detail-title" tabindex="-1">{{ p.organization }}</h1>

      <dl class="fields">
        <div class="field-row">
          <dt>{{ text('participants.detail.field.organisation') }}</dt>
          <dd>{{ p.organization }}</dd>
        </div>
        <div class="field-row">
          <dt>{{ text('participants.detail.field.id') }}</dt>
          <dd class="mono">{{ p.id }}</dd>
        </div>
        <div class="field-row">
          <dt>{{ text('participants.detail.field.contactEmail') }}</dt>
          <dd>{{ p.applicantEmail ?? '' }}</dd>
        </div>
        <div class="field-row">
          <dt>{{ text('participants.detail.field.created') }}</dt>
          <dd>{{ date(p.creationTimestamp) }}</dd>
        </div>
      </dl>

      <section aria-labelledby="status-heading">
        <h2 id="status-heading" tabindex="-1">{{ text('participants.detail.field.status') }}</h2>
        <p class="status-line">
          <span class="badge" [attr.data-status]="p.status">{{ statusText(p.status) }}</span>
        </p>
        @if (p.status === 'OFFBOARDING') {
        <p>{{ text('participants.status.OFFBOARDING.note') }}</p>
        <p class="status-detail">{{ text('participants.status.OFFBOARDING.detail') }}</p>
        } @if (p.status === 'OFFBOARDED') {
        <p class="status-detail">{{ text('participants.status.OFFBOARDED.detail') }}</p>
        } @if (pending()) {
        <p class="forced-pending">{{ text('participants.status.forcedPending') }}</p>
        }
        <h3 class="field-label">{{ text('participants.detail.field.statusSince') }}</h3>
        <p>{{ date(p.statusChangeTimestamp) }}</p>
      </section>

      <section class="action-bar" aria-label="Actions">
        @let a = actions(); @if (a.offboard) {
        <offb-action-button
          kind="primary"
          [label]="text('participants.action.offboard')"
          [ariaLabel]="text('participants.action.offboard.aria', { organization: p.organization })"
          (pressed)="openDialog('confirm')"
        />
        } @if (a.repeat) {
        <offb-action-button
          kind="primary"
          [label]="text('participants.action.repeatOffboard')"
          [ariaLabel]="text('participants.action.repeatOffboard.aria', { organization: p.organization })"
          (pressed)="openDialog('confirmRepeat')"
        />
        } @if (a.review) {
        <offb-action-button
          kind="primary"
          [label]="text('participants.action.reviewForced')"
          [ariaLabel]="text('participants.action.reviewForced.aria', { organization: p.organization })"
          (pressed)="openDialog('review')"
        />
        }
      </section>

      @if (isOperator) {
      <section aria-labelledby="credentials-heading">
        <h2 id="credentials-heading">{{ text('participants.detail.credentials') }}</h2>
        <div class="action-bar">
          @if (a.revoke.shown) {
          <offb-action-button
            [label]="text('participants.action.revoke')"
            [reason]="reasonText(a.revoke.reasonKey)"
            (pressed)="credentialAction('revoke')"
          />
          } @if (a.suspend.shown) {
          <offb-action-button
            [label]="text('participants.action.suspend')"
            [reason]="reasonText(a.suspend.reasonKey)"
            (pressed)="credentialAction('suspend')"
          />
          } @if (a.reactivate.shown) {
          <offb-action-button
            [label]="text('participants.action.reactivate')"
            [reason]="reasonText(a.reactivate.reasonKey)"
            (pressed)="credentialAction('reactivate')"
          />
          } @if (a.renew.shown) {
          <offb-action-button
            label="Renew"
            [reason]="reasonText(a.renew.reasonKey)"
            (pressed)="credentialAction('renew')"
          />
          }
        </div>
      </section>
      } }
    </div>

    @if (dialog(); as d) {
    <offb-offboard-dialog
      [participantId]="id"
      [organization]="participant()?.organization ?? ''"
      [start]="d.start"
      [request]="d.request"
      (closed)="onDialogClosed($event)"
    />
    }
  `,
})
export class ParticipantDetailComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly injector = inject(Injector);
  private readonly host = inject(ElementRef<HTMLElement>);

  readonly text = t;
  readonly isOperator = this.auth.isOperator();
  readonly participant = signal<Participant | null>(null);
  readonly pending = signal<ForcedRequest | null>(null);
  readonly loading = signal(true);
  readonly loadError = signal(false);
  readonly dialog = signal<OpenDialog | null>(null);
  readonly backQuery = signal<Record<string, string | null>>({});
  readonly actions = computed(() => {
    const p = this.participant();
    return participantActions(
      p ?? { status: 'ACTIVE', isAuthority: undefined },
      this.isOperator,
      true,
      this.pending() !== null,
    );
  });
  id = '';

  ngOnInit(): void {
    this.id = this.route.snapshot.paramMap.get('participantId') ?? '';
    // the list's filter and page travel in the address, so Back to participants keeps them (U9)
    const query = this.route.snapshot.queryParamMap;
    this.backQuery.set(toQueryParams(parseStatuses(query.getAll('statuses')).statuses, parsePage(query.get('page'))));
    void this.load();
  }

  statusText(status: string): string {
    return t('participants.status.' + status);
  }
  date(iso?: string): string {
    return formatDateTime(iso);
  }
  reasonText(key?: string): string | null {
    return key ? t(key) : null;
  }

  async load(quiet = false): Promise<void> {
    this.loading.set(!quiet);
    this.loadError.set(false);
    try {
      const participant = await firstValueFrom(this.api.getParticipant(this.id));
      this.participant.set(participant);
      this.pending.set(null);
      if (this.isOperator && participant.status === 'ACTIVE') {
        try {
          const requests = await firstValueFrom(this.api.listPendingForcedRequests(this.id));
          this.pending.set(requests.find((r) => r.state === 'PENDING') ?? null);
        } catch {
          this.pending.set(null);
        }
      }
      this.loading.set(false);
    } catch (error) {
      if (asApiError(error).status === 404) {
        await this.router.navigate(['/identity-provider/participants'], { queryParams: this.backQuery() });
        return;
      }
      this.loadError.set(true);
      this.loading.set(false);
    }
  }

  openDialog(start: DialogStart): void {
    this.dialog.set({
      start,
      request: start === 'review' ? this.pending() : null,
      opener: document.activeElement as HTMLElement | null,
    });
  }

  async onDialogClosed(action: CloseAction): Promise<void> {
    const open = this.dialog();
    this.dialog.set(null);
    if (!open) return;
    if (action === 'login') {
      await this.auth.login();
      return;
    }
    if (action === 'cancel') {
      // the participant is read again after D1 closes (P6), Cancel included; focus returns to the opener (P8)
      await this.load(true);
      afterNextRender(() => open.opener?.focus(), { injector: this.injector });
      return;
    }
    if (action === 'list') {
      await this.router.navigate(['/identity-provider/participants'], { queryParams: this.backQuery() });
      return;
    }
    // the participant is read again (P6); focus goes to the status heading (P8, M20)
    await this.load(true);
    afterNextRender(
      () => (this.host.nativeElement as HTMLElement).querySelector<HTMLElement>('#status-heading')?.focus(),
      { injector: this.injector },
    );
  }

  async credentialAction(action: CredentialAction): Promise<void> {
    const participant = this.participant();
    if (!participant) return;
    const call = credentialCall(this.api, action, participant);
    try {
      if (call) await firstValueFrom(call);
    } catch {
      // the participant is read again below
    }
    await this.load(true);
  }
}

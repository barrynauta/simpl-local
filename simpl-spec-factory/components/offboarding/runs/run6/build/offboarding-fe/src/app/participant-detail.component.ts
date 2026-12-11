import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, ElementRef, OnInit, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { ActionButtonComponent } from './action-button.component';
import { ApiService } from './api.service';
import { AuthService } from './auth.service';
import { ForcedRequest, Participant } from './models';
import { DialogClosed, DialogMode, OffboardDialogComponent } from './offboard-dialog.component';
import { canOffboard, canRepeat, otherState, revokeState } from './participant-actions';
import { formatDateTime, t } from './texts';

@Component({
  selector: 'offb-participant-detail',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink, ActionButtonComponent, OffboardDialogComponent],
  template: `
    <a
      id="back-link"
      data-testid="back-link"
      routerLink="/identity-provider/participants"
      queryParamsHandling="preserve"
      >{{ t('participants.detail.back') }}</a
    >
    @if (loading()) {
    <p>{{ t('participants.list.loading') }}</p>
    } @else if (failed()) {
    <p class="error" data-testid="detail-error">{{ t('participants.list.error') }}</p>
    <button type="button" class="btn" id="detail-retry" data-testid="detail-retry" (click)="load()">
      {{ t('participants.list.retry') }}
    </button>
    } @else if (p(); as p) {
    <h1 data-testid="detail-title">{{ p.organization }}</h1>
    <dl>
      <dt>{{ t('participants.detail.field.organisation') }}</dt>
      <dd>{{ p.organization }}</dd>
      <dt>{{ t('participants.detail.field.id') }}</dt>
      <dd data-testid="detail-id">{{ p.id }}</dd>
      <dt>{{ t('participants.detail.field.contactEmail') }}</dt>
      <dd>{{ p.applicantEmail }}</dd>
      <dt>{{ t('participants.detail.field.created') }}</dt>
      <dd>{{ fmt(p.creationTimestamp) }}</dd>
      <dt id="status-heading" tabindex="-1" data-testid="status-heading">
        {{ t('participants.detail.field.status') }}
      </dt>
      <dd>
        <span [class]="'badge badge-' + p.status" data-testid="detail-status">{{
          t('participants.status.' + p.status)
        }}</span>
        @if (p.status === 'OFFBOARDING' || p.status === 'OFFBOARDED') {
        <div class="note-small" data-testid="status-detail">{{ t('participants.status.' + p.status + '.detail') }}</div>
        } @if (pending()) {
        <div class="note-small" data-testid="forced-pending">{{ t('participants.status.forcedPending') }}</div>
        }
      </dd>
      <dt>{{ t('participants.detail.field.statusSince') }}</dt>
      <dd data-testid="detail-since">{{ fmt(p.statusChangeTimestamp) }}</dd>
    </dl>

    @if (operator) {
    <div class="actions" data-testid="detail-actions">
      @if (canOffboard(p, true) && !pending()) {
      <offb-action
        testId="offboard-button"
        [label]="t('participants.action.offboard')"
        [ariaLabel]="t('participants.action.offboard.aria', { organization: p.organization })"
        [danger]="true"
        (pressed)="openDialog('offboard')"
      />
      } @if (canRepeat(p, true)) {
      <offb-action
        testId="repeat-offboard-button"
        [label]="t('participants.action.repeatOffboard')"
        [ariaLabel]="t('participants.action.repeatOffboard.aria', { organization: p.organization })"
        [danger]="true"
        (pressed)="openDialog('repeat')"
      />
      } @if (pending() && p.status === 'ACTIVE') {
      <offb-action
        testId="review-forced-button"
        [label]="t('participants.action.reviewForced')"
        [ariaLabel]="t('participants.action.reviewForced.aria', { organization: p.organization })"
        [danger]="true"
        (pressed)="openDialog('review')"
      />
      }
    </div>
    }

    <h2>{{ t('participants.detail.credentials') }}</h2>
    <table data-testid="credentials-table">
      <tbody>
        @for (c of credentials(); track c.credentialId) {
        <tr [attr.data-testid]="'credential-' + c.credentialId">
          <td>{{ c.tier2Fqdn }}</td>
          <td>{{ c.status }}</td>
          <td class="actions">
            @if (operator) {
            <offb-action
              [testId]="'revoke-' + c.credentialId"
              [label]="t('participants.action.revoke')"
              [disabled]="revoke().disabled"
              [reason]="revoke().reason"
              (pressed)="credential(c.credentialId, 'REVOKED')"
            />
            @if (c.status === 'SUSPENDED') {
            <offb-action
              [testId]="'reactivate-' + c.credentialId"
              [label]="t('participants.action.reactivate')"
              [disabled]="other().disabled"
              [reason]="other().reason"
              (pressed)="credential(c.credentialId, 'VALID')"
            />
            } @else {
            <offb-action
              [testId]="'suspend-' + c.credentialId"
              [label]="t('participants.action.suspend')"
              [disabled]="other().disabled"
              [reason]="other().reason"
              (pressed)="credential(c.credentialId, 'SUSPENDED')"
            />
            }
            <offb-action
              [testId]="'renew-' + c.credentialId"
              label="Renew"
              [disabled]="other().disabled"
              [reason]="other().reason"
              (pressed)="renew()"
            />
            }
          </td>
        </tr>
        }
      </tbody>
    </table>
    } @if (dialog(); as d) {
    <offb-dialog [participant]="p()!" [mode]="d" [forced]="pending()" (closed)="onClosed($event)" />
    }
  `,
})
export class ParticipantDetailComponent implements OnInit {
  protected readonly t = t;
  protected readonly fmt = formatDateTime;
  protected readonly canOffboard = canOffboard;
  protected readonly canRepeat = canRepeat;
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly host = inject(ElementRef<HTMLElement>);
  protected readonly operator = this.auth.isOperator();

  protected readonly p = signal<Participant | null>(null);
  protected readonly pending = signal<ForcedRequest | null>(null);
  protected readonly loading = signal(true);
  protected readonly failed = signal(false);
  protected readonly dialog = signal<DialogMode | null>(null);
  protected readonly credentials = computed(() => {
    const p = this.p();
    const list = p?.agents && p.agents.length ? p.agents : p?.credential ? [p.credential] : [];
    return list.map((c) => ({
      credentialId: c.credentialId,
      tier2Fqdn: c.tier2Fqdn ?? '',
      status: c.status ?? c.credentialStatus ?? '',
    }));
  });
  private id = '';

  ngOnInit(): void {
    this.route.paramMap.subscribe((m) => {
      this.id = m.get('participantId') ?? '';
      this.load();
    });
  }

  protected load(focus = false): void {
    this.api.getParticipant(this.id).subscribe({
      next: (p) => {
        this.p.set(p);
        this.loading.set(false);
        this.failed.set(false);
        this.pending.set(null);
        if (this.operator && p.status === 'ACTIVE') {
          this.api.listPendingForced(this.id).subscribe({
            next: (r) => this.pending.set(r.items?.find((x) => x.state === 'PENDING') ?? null),
            error: () => this.pending.set(null),
          });
        }
        if (focus) {
          setTimeout(
            () => (this.host.nativeElement as HTMLElement).querySelector<HTMLElement>('#status-heading')?.focus(),
            0
          );
        }
      },
      error: (e: unknown) => {
        this.loading.set(false);
        if (e instanceof HttpErrorResponse && e.status === 404) {
          void this.router.navigate(['/identity-provider/participants'], { queryParamsHandling: 'preserve' });
        } else {
          this.failed.set(true);
        }
      },
    });
  }

  protected revoke() {
    return revokeState(this.p()?.status ?? '');
  }

  protected other() {
    return otherState(this.p()?.status ?? '');
  }

  protected credential(id: string, status: 'REVOKED' | 'SUSPENDED' | 'VALID'): void {
    this.api.updateCredential(id, status, 'Set by the governance authority operator').subscribe({
      next: () => this.load(),
      error: () => this.load(),
    });
  }

  protected renew(): void {
    this.api.createCredential(this.id).subscribe({ next: () => this.load(), error: () => this.load() });
  }

  protected openDialog(mode: DialogMode): void {
    this.dialog.set(mode);
  }

  protected onClosed(e: DialogClosed): void {
    this.dialog.set(null);
    if (e.removed) {
      void this.router.navigate(['/identity-provider/participants'], { queryParamsHandling: 'preserve' });
    } else if (e.refresh) {
      this.load(true);
    }
  }
}

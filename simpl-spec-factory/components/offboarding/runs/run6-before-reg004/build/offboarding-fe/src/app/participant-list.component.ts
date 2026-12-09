import { ChangeDetectionStrategy, Component, ElementRef, OnInit, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { ActionButtonComponent } from './action-button.component';
import { ApiService, PAGE_SIZE } from './api.service';
import { AuthService } from './auth.service';
import { Participant, STATUSES, Status } from './models';
import { DialogClosed, DialogMode, OffboardDialogComponent } from './offboard-dialog.component';
import { canOffboard, canRepeat, credentialOf, otherState, revokeState } from './participant-actions';
import { formatDateTime, t } from './texts';

/** Reads `statuses` (repeated or comma separated); unknown values are dropped (U9, m33). */
export function parseStatuses(values: string[]): { valid: Status[]; dropped: boolean } {
  const valid: Status[] = [];
  let dropped = false;
  for (const raw of values.flatMap((v) => v.split(','))) {
    const v = raw.trim();
    if (!v) {
      continue;
    }
    if ((STATUSES as string[]).includes(v)) {
      if (!valid.includes(v as Status)) {
        valid.push(v as Status);
      }
    } else {
      dropped = true;
    }
  }
  return { valid, dropped };
}

export function parsePage(v: string | null): number {
  const n = Number(v);
  return Number.isInteger(n) && n >= 1 ? n : 1;
}

@Component({
  selector: 'offb-participant-list',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink, ActionButtonComponent, OffboardDialogComponent],
  template: `
    <h1 id="list-heading" tabindex="-1">{{ t('participants.list.title') }}</h1>

    <div class="filter" role="group" [attr.aria-label]="t('participants.filter.status.aria')">
      <span class="filter-label">{{ t('participants.filter.status.label') }}</span>
      <div class="dropdown">
        <button
          type="button"
          class="btn"
          id="status-filter-toggle"
          data-testid="status-filter-toggle"
          aria-haspopup="true"
          [attr.aria-expanded]="open()"
          (click)="open.set(!open())"
          (keydown.escape)="open.set(false)"
        >
          {{ toggleText() }}
          <svg class="icon" aria-hidden="true" focusable="false" viewBox="0 0 12 12" width="12" height="12">
            <path d="M2 4l4 4 4-4" fill="none" stroke="currentColor" stroke-width="2" />
          </svg>
        </button>
        @if (open()) {
        <div
          class="panel"
          id="status-filter-panel"
          data-testid="status-filter-panel"
          (keydown.escape)="open.set(false)"
        >
          @for (s of statusList; track s) {
          <label class="option">
            <input
              type="checkbox"
              [id]="'status-option-' + s"
              [attr.data-testid]="'status-option-' + s"
              [checked]="statuses().includes(s)"
              (change)="toggle(s)"
            />
            {{ t('participants.status.' + s) }}
          </label>
          }
        </div>
        }
      </div>
      @for (s of statuses(); track s) {
      <span class="chip" [attr.data-testid]="'chip-' + s">
        {{ t('participants.status.' + s) }}
        <button
          type="button"
          class="chip-x"
          [attr.data-testid]="'chip-remove-' + s"
          [attr.aria-label]="t('participants.filter.chip.remove.aria', { status: t('participants.status.' + s) })"
          (click)="toggle(s)"
        >
          <svg class="icon" aria-hidden="true" focusable="false" viewBox="0 0 12 12" width="10" height="10">
            <path d="M2 2l8 8M10 2l-8 8" stroke="currentColor" stroke-width="2" />
          </svg>
        </button>
      </span>
      } @if (statuses().length > 0) {
      <button type="button" class="btn" id="clear-filter" data-testid="clear-filter" (click)="clear()">
        {{ t('participants.filter.clear') }}
      </button>
      }
    </div>
    @if (dropped()) {
    <p class="note" role="status" id="filter-note" data-testid="filter-note">
      {{ t('participants.filter.invalidDropped') }}
    </p>
    } @if (loading()) {
    <p data-testid="list-loading">{{ t('participants.list.loading') }}</p>
    } @else if (failed()) {
    <p class="error" data-testid="list-error">{{ t('participants.list.error') }}</p>
    <button type="button" class="btn" id="list-retry" data-testid="list-retry" (click)="load()">
      {{ t('participants.list.retry') }}
    </button>
    } @else {
    <p role="status" aria-live="polite" data-testid="result-count">{{ countText() }}</p>
    @if (items().length === 0) {
    <p data-testid="list-empty">
      {{ t(statuses().length ? 'participants.list.emptyFiltered' : 'participants.list.empty') }}
    </p>
    } @else {
    <table id="participants-table" data-testid="participants-table">
      <thead>
        <tr>
          <th scope="col">{{ t('participants.list.column.organisation') }}</th>
          <th scope="col">{{ t('participants.list.column.id') }}</th>
          <th scope="col">{{ t('participants.list.column.created') }}</th>
          <th scope="col">{{ t('participants.list.column.status') }}</th>
          <th scope="col">{{ t('participants.list.column.actions') }}</th>
        </tr>
      </thead>
      <tbody>
        @for (p of items(); track p.id) {
        <tr [attr.data-testid]="'row-' + p.id">
          <td>
            <a
              [routerLink]="['/identity-provider/participants', p.id]"
              queryParamsHandling="preserve"
              [attr.data-testid]="'org-link-' + p.id"
              >{{ p.organization }}</a
            >
          </td>
          <td>{{ p.id }}</td>
          <td>{{ fmt(p.creationTimestamp) }}</td>
          <td>
            <span [class]="'badge badge-' + p.status" [attr.data-testid]="'status-' + p.id">{{
              t('participants.status.' + p.status)
            }}</span>
            @if (p.status === 'OFFBOARDING') {
            <div class="note-small">{{ t('participants.status.OFFBOARDING.note') }}</div>
            }
          </td>
          <td class="actions">
            @if (operator) { @if (cred(p); as c) {
            <offb-action
              [testId]="'revoke-' + p.id"
              [label]="t('participants.action.revoke')"
              [disabled]="revoke(p).disabled"
              [reason]="revoke(p).reason"
              (pressed)="credential(p, 'REVOKED')"
            />
            @if (c.status === 'SUSPENDED') {
            <offb-action
              [testId]="'reactivate-' + p.id"
              [label]="t('participants.action.reactivate')"
              [disabled]="other(p).disabled"
              [reason]="other(p).reason"
              (pressed)="credential(p, 'VALID')"
            />
            } @else {
            <offb-action
              [testId]="'suspend-' + p.id"
              [label]="t('participants.action.suspend')"
              [disabled]="other(p).disabled"
              [reason]="other(p).reason"
              (pressed)="credential(p, 'SUSPENDED')"
            />
            } } @if (canOffboard(p, true)) {
            <offb-action
              [testId]="'offboard-' + p.id"
              [label]="t('participants.action.offboard')"
              [ariaLabel]="t('participants.action.offboard.aria', { organization: p.organization })"
              [danger]="true"
              (pressed)="open1(p, 'offboard')"
            />
            } @if (canRepeat(p, true)) {
            <offb-action
              [testId]="'repeat-offboard-' + p.id"
              [label]="t('participants.action.repeatOffboard')"
              [ariaLabel]="t('participants.action.repeatOffboard.aria', { organization: p.organization })"
              [danger]="true"
              (pressed)="open1(p, 'repeat')"
            />
            } }
          </td>
        </tr>
        }
      </tbody>
    </table>
    @if (total() > 0) {
    <nav class="pager" [attr.aria-label]="t('participants.list.title')" data-testid="pager">
      <button
        type="button"
        class="btn"
        id="pager-prev"
        data-testid="pager-prev"
        [disabled]="page() <= 1"
        (click)="go(page() - 1)"
      >
        {{ t('participants.pager.previous') }}
      </button>
      <span id="pager-status" data-testid="pager-status">{{
        t('participants.pager.status', { page: page(), pageCount: pageCount() })
      }}</span>
      <button
        type="button"
        class="btn"
        id="pager-next"
        data-testid="pager-next"
        [disabled]="page() >= pageCount()"
        (click)="go(page() + 1)"
      >
        {{ t('participants.pager.next') }}
      </button>
    </nav>
    } } } @if (dialog(); as d) {
    <offb-dialog [participant]="d.p" [mode]="d.mode" (closed)="onClosed($event)" />
    }
  `,
})
export class ParticipantListComponent implements OnInit {
  protected readonly t = t;
  protected readonly fmt = formatDateTime;
  protected readonly statusList = STATUSES;
  protected readonly canOffboard = canOffboard;
  protected readonly canRepeat = canRepeat;
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly host = inject(ElementRef<HTMLElement>);
  protected readonly operator = this.auth.isOperator();

  protected readonly statuses = signal<Status[]>([]);
  protected readonly dropped = signal(false);
  protected readonly page = signal(1);
  protected readonly items = signal<Participant[]>([]);
  protected readonly total = signal(0);
  protected readonly loading = signal(true);
  protected readonly failed = signal(false);
  protected readonly open = signal(false);
  protected readonly dialog = signal<{ p: Participant; mode: DialogMode } | null>(null);
  protected readonly pageCount = computed(() => Math.max(1, Math.ceil(this.total() / PAGE_SIZE)));
  protected readonly toggleText = computed(() =>
    this.statuses().length
      ? this.statuses()
          .map((s) => t('participants.status.' + s))
          .join(', ')
      : t('participants.filter.status.all')
  );
  protected readonly countText = computed(() =>
    this.total() === 1 ? t('participants.list.countOne') : t('participants.list.count', { count: this.total() })
  );
  private seq = 0;
  private focusId = '';

  ngOnInit(): void {
    this.route.queryParamMap.subscribe((q) => {
      const parsed = parseStatuses(q.getAll('statuses'));
      this.statuses.set(parsed.valid);
      this.dropped.set(parsed.dropped);
      this.page.set(parsePage(q.get('page')));
      this.load();
    });
  }

  protected load(): void {
    const n = ++this.seq;
    this.loading.set(true);
    this.failed.set(false);
    this.api.listParticipants(this.statuses(), this.page() - 1).subscribe({
      next: (r) => {
        if (n !== this.seq) {
          return;
        }
        this.items.set(r.items ?? []);
        this.total.set(r.total ?? 0);
        this.loading.set(false);
        if ((r.items ?? []).length === 0 && r.total > 0 && this.page() > 1) {
          this.go(this.pageCount());
          return;
        }
        this.restoreFocus();
      },
      error: () => {
        if (n === this.seq) {
          this.loading.set(false);
          this.failed.set(true);
        }
      },
    });
  }

  private restoreFocus(): void {
    const id = this.focusId;
    this.focusId = '';
    if (!id) {
      return;
    }
    setTimeout(() => {
      const el = (this.host.nativeElement as HTMLElement).querySelector<HTMLElement>(
        '[data-testid="org-link-' + id + '"]'
      );
      (el ?? (this.host.nativeElement as HTMLElement).querySelector<HTMLElement>('#list-heading'))?.focus();
    }, 0);
  }

  private navigate(statuses: Status[], page: number): void {
    void this.router.navigate([], {
      queryParams: { statuses: statuses.length ? statuses : null, page: page > 1 ? page : null },
    });
  }

  protected toggle(s: Status): void {
    const cur = this.statuses();
    this.navigate(cur.includes(s) ? cur.filter((x) => x !== s) : [...cur, s], 1);
  }

  protected clear(): void {
    this.open.set(false);
    this.navigate([], 1);
  }

  protected go(p: number): void {
    this.navigate(this.statuses(), p);
  }

  protected cred(p: Participant) {
    return credentialOf(p);
  }

  protected revoke(p: Participant) {
    return revokeState(p.status);
  }

  protected other(p: Participant) {
    return otherState(p.status);
  }

  protected credential(p: Participant, status: 'REVOKED' | 'SUSPENDED' | 'VALID'): void {
    const c = credentialOf(p);
    if (!c) {
      return;
    }
    this.api.updateCredential(c.credentialId, status, 'Set by the governance authority operator').subscribe({
      next: () => this.load(),
      error: () => this.load(),
    });
  }

  protected open1(p: Participant, mode: DialogMode): void {
    this.focusId = p.id;
    this.dialog.set({ p, mode });
  }

  protected onClosed(e: DialogClosed): void {
    this.dialog.set(null);
    if (e.refresh) {
      this.load();
    } else {
      this.restoreFocus();
    }
  }
}

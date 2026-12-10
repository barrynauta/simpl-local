import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  ElementRef,
  OnInit,
  afterNextRender,
  computed,
  inject,
  signal,
  Injector,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { ActionButtonComponent } from './action-button.component';
import { participantActions } from './actions';
import { ApiService } from './api.service';
import { AuthService } from './auth.service';
import { CredentialAction, credentialCall } from './credential-actions';
import { formatDate } from './format';
import { pageCount, parsePage, parseStatuses, toQueryParams } from './list-query';
import { PARTICIPANT_STATUSES, Participant, ParticipantStatus } from './models';
import { CloseAction } from './offboard-flow';
import { DialogStart, OffboardDialogComponent } from './offboard-dialog.component';
import { t } from './texts';

interface OpenDialog {
  participant: Participant;
  start: DialogStart;
  opener: HTMLElement | null;
}

/** SC1: the participant list with its status filter, pager and row actions (OFFB-18, OFFB-20). */
@Component({
  selector: 'offb-participant-list',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink, ActionButtonComponent, OffboardDialogComponent],
  template: `
    <div [attr.inert]="dialog() ? '' : null">
      <h1 id="list-heading" tabindex="-1">{{ text('participants.list.title') }}</h1>

      <div class="filter-bar">
        <div class="filter">
          <span id="status-filter-label" class="filter-label">{{ text('participants.filter.status.label') }}</span>
          <button
            type="button"
            id="status-filter-toggle"
            class="btn filter-toggle"
            aria-haspopup="true"
            [attr.aria-expanded]="filterOpen()"
            aria-controls="status-filter-panel"
            (click)="filterOpen.set(!filterOpen())"
          >
            {{ toggleText() }}
            <svg class="chevron" aria-hidden="true" focusable="false" width="12" height="12" viewBox="0 0 12 12">
              <path d="M2 4l4 4 4-4" fill="none" stroke="currentColor" stroke-width="2" />
            </svg>
          </button>
          @if (filterOpen()) {
          <div
            id="status-filter-panel"
            class="filter-panel"
            role="group"
            [attr.aria-label]="text('participants.filter.status.aria')"
            (keydown.escape)="filterOpen.set(false)"
          >
            @for (status of allStatuses; track status) {
            <label class="filter-option">
              <input type="checkbox" [checked]="statuses().includes(status)" (change)="toggleStatus(status)" />
              {{ statusText(status) }}
            </label>
            }
          </div>
          }
        </div>
        @if (statuses().length > 0) {
        <ul class="chips">
          @for (status of statuses(); track status) {
          <li class="chip">
            {{ statusText(status) }}
            <button
              type="button"
              class="chip-remove"
              [attr.aria-label]="text('participants.filter.chip.remove.aria', { status: statusText(status) })"
              (click)="toggleStatus(status)"
            >
              <svg aria-hidden="true" focusable="false" width="10" height="10" viewBox="0 0 10 10">
                <path d="M1 1l8 8M9 1l-8 8" stroke="currentColor" stroke-width="2" />
              </svg>
            </button>
          </li>
          }
        </ul>
        <button type="button" class="btn" (click)="clearFilter()">{{ text('participants.filter.clear') }}</button>
        }
      </div>

      @if (dropped()) {
      <p class="note" role="status" id="filter-dropped">{{ text('participants.filter.invalidDropped') }}</p>
      }

      <p class="count" role="status" aria-live="polite">{{ countText() }}</p>

      @if (loading()) {
      <p class="loading" role="status">{{ text('participants.list.loading') }}</p>
      } @else if (loadError()) {
      <p class="error" role="alert">{{ text('participants.list.error') }}</p>
      <button type="button" class="btn" (click)="load()">{{ text('participants.list.retry') }}</button>
      } @else if (items().length === 0) {
      <p class="empty">
        {{ text(statuses().length > 0 ? 'participants.list.emptyFiltered' : 'participants.list.empty') }}
      </p>
      } @else {
      <table class="table">
        <thead>
          <tr>
            <th scope="col">{{ text('participants.list.column.organisation') }}</th>
            <th scope="col">{{ text('participants.list.column.id') }}</th>
            <th scope="col">{{ text('participants.list.column.created') }}</th>
            <th scope="col">{{ text('participants.list.column.status') }}</th>
            <th scope="col">{{ text('participants.list.column.actions') }}</th>
          </tr>
        </thead>
        <tbody>
          @for (p of items(); track p.id) {
          <tr [attr.data-participant-id]="p.id" [attr.data-status]="p.status">
            <td>
              <a
                [id]="'org-' + p.id"
                class="org-link"
                [routerLink]="['/identity-provider/participants', p.id]"
                [queryParams]="currentQuery()"
                >{{ p.organization }}</a
              >
            </td>
            <td class="mono">{{ p.id }}</td>
            <td>{{ date(p.creationTimestamp) }}</td>
            <td class="status-cell">
              <span class="badge" [attr.data-status]="p.status">{{ statusText(p.status) }}</span>
              @if (p.status === 'OFFBOARDING') {
              <span class="status-note">{{ text('participants.status.OFFBOARDING.note') }}</span>
              }
            </td>
            <td class="actions-cell">
              @let a = actionsOf(p); @if (a.revoke.shown) {
              <offb-action-button
                [label]="text('participants.action.revoke')"
                [reason]="reasonText(a.revoke.reasonKey)"
                (pressed)="credentialAction('revoke', p)"
              />
              } @if (a.suspend.shown) {
              <offb-action-button
                [label]="text('participants.action.suspend')"
                [reason]="reasonText(a.suspend.reasonKey)"
                (pressed)="credentialAction('suspend', p)"
              />
              } @if (a.reactivate.shown) {
              <offb-action-button
                [label]="text('participants.action.reactivate')"
                [reason]="reasonText(a.reactivate.reasonKey)"
                (pressed)="credentialAction('reactivate', p)"
              />
              } @if (a.offboard) {
              <offb-action-button
                kind="primary"
                [label]="text('participants.action.offboard')"
                [ariaLabel]="text('participants.action.offboard.aria', { organization: p.organization })"
                (pressed)="openDialog(p, 'confirm')"
              />
              } @if (a.repeat) {
              <offb-action-button
                kind="primary"
                [label]="text('participants.action.repeatOffboard')"
                [ariaLabel]="text('participants.action.repeatOffboard.aria', { organization: p.organization })"
                (pressed)="openDialog(p, 'confirmRepeat')"
              />
              }
            </td>
          </tr>
          }
        </tbody>
      </table>
      @if (total() > 0) {
      <nav class="pager" aria-label="Pager">
        <button type="button" class="btn" id="pager-previous" [disabled]="page() <= 1" (click)="goToPage(page() - 1)">
          {{ text('participants.pager.previous') }}
        </button>
        <span class="pager-status" id="pager-status">{{
          text('participants.pager.status', { page: page(), pageCount: pages() })
        }}</span>
        <button type="button" class="btn" id="pager-next" [disabled]="page() >= pages()" (click)="goToPage(page() + 1)">
          {{ text('participants.pager.next') }}
        </button>
      </nav>
      } }
    </div>

    @if (dialog(); as d) {
    <offb-offboard-dialog
      [participantId]="d.participant.id"
      [organization]="d.participant.organization"
      [start]="d.start"
      (closed)="onDialogClosed($event)"
    />
    }
  `,
})
export class ParticipantListComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);
  private readonly injector = inject(Injector);
  private readonly host = inject(ElementRef<HTMLElement>);

  readonly text = t;
  readonly allStatuses = PARTICIPANT_STATUSES;
  readonly statuses = signal<ParticipantStatus[]>([]);
  readonly page = signal(1);
  readonly dropped = signal(false);
  readonly items = signal<Participant[]>([]);
  readonly total = signal(0);
  readonly loading = signal(true);
  readonly loadError = signal(false);
  readonly filterOpen = signal(false);
  readonly dialog = signal<OpenDialog | null>(null);
  readonly pages = computed(() => pageCount(this.total()));
  readonly currentQuery = computed(() => toQueryParams(this.statuses(), this.page()));
  readonly isOperator = this.auth.isOperator();
  readonly toggleText = computed(() =>
    this.statuses().length === 0
      ? t('participants.filter.status.all')
      : this.statuses()
          .map((s) => t('participants.status.' + s))
          .join(', '),
  );
  readonly countText = computed(() => {
    if (this.loading() || this.loadError()) return '';
    return this.total() === 1 ? t('participants.list.countOne') : t('participants.list.count', { count: this.total() });
  });

  private requestNo = 0;
  private pendingFocus: string | null = null;

  ngOnInit(): void {
    this.route.queryParamMap.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((query) => {
      const parsed = parseStatuses(query.getAll('statuses'));
      this.statuses.set(parsed.statuses);
      this.dropped.set(parsed.dropped);
      this.page.set(parsePage(query.get('page')));
      void this.load();
    });
  }

  statusText(status: string): string {
    return t('participants.status.' + status);
  }

  date(iso?: string): string {
    return formatDate(iso);
  }

  actionsOf(p: Participant) {
    return participantActions(p, this.isOperator, false);
  }

  reasonText(key?: string): string | null {
    return key ? t(key) : null;
  }

  async load(quiet = false): Promise<void> {
    const no = ++this.requestNo;
    this.loading.set(!quiet);
    this.loadError.set(false);
    try {
      const result = await firstValueFrom(this.api.listParticipants(this.statuses(), this.page()));
      if (no !== this.requestNo) return;
      const total = result.total ?? result.items?.length ?? 0;
      if (total > 0 && this.page() > pageCount(total)) {
        await this.router.navigate([], {
          queryParams: toQueryParams(this.statuses(), pageCount(total)),
          replaceUrl: true,
        });
        return;
      }
      this.items.set(result.items ?? []);
      this.total.set(total);
      this.loading.set(false);
      this.applyPendingFocus();
    } catch {
      if (no !== this.requestNo) return;
      this.items.set([]);
      this.total.set(0);
      this.loadError.set(true);
      this.loading.set(false);
      this.applyPendingFocus();
    }
  }

  toggleStatus(status: ParticipantStatus): void {
    const current = this.statuses();
    const next = current.includes(status) ? current.filter((s) => s !== status) : [...current, status];
    void this.navigateFilter(next);
  }

  clearFilter(): void {
    void this.navigateFilter([]);
  }

  /** Changing the filter returns to page 1 and drops an unknown value from the address (U22). */
  private navigateFilter(statuses: ParticipantStatus[]): Promise<boolean> {
    return this.router.navigate([], { queryParams: toQueryParams(statuses, 1) });
  }

  goToPage(page: number): void {
    void this.router.navigate([], { queryParams: toQueryParams(this.statuses(), page) });
  }

  openDialog(participant: Participant, start: DialogStart): void {
    this.dialog.set({ participant, start, opener: document.activeElement as HTMLElement | null });
  }

  onDialogClosed(action: CloseAction): void {
    const open = this.dialog();
    this.dialog.set(null);
    if (!open) return;
    if (action === 'login') {
      void this.auth.login();
      return;
    }
    if (action === 'cancel') {
      // Cancel makes no call to the Offboarding service (OFFB-18 AC5); the list is still read again with the same
      // filter and page (OFFB-20 AC10, P6), and focus returns to the opener (P8)
      void this.load(true).then(() =>
        afterNextRender(
          () => {
            const root = this.host.nativeElement as HTMLElement;
            const target = open.opener?.isConnected
              ? open.opener
              : root.querySelector<HTMLElement>(`[id="org-${open.participant.id}"]`);
            target?.focus();
          },
          { injector: this.injector },
        ),
      );
      return;
    }
    // the list is read again with the same filter (P6); focus follows (P8, M20)
    this.pendingFocus = action === 'list' ? 'list-heading' : 'org-' + open.participant.id;
    void this.load();
  }

  private applyPendingFocus(): void {
    const id = this.pendingFocus;
    if (!id) return;
    this.pendingFocus = null;
    afterNextRender(
      () => {
        const root = this.host.nativeElement as HTMLElement;
        const target =
          root.querySelector<HTMLElement>(`[id="${id}"]`) ?? root.querySelector<HTMLElement>('#list-heading');
        target?.focus();
      },
      { injector: this.injector },
    );
  }

  async credentialAction(action: CredentialAction, participant: Participant): Promise<void> {
    const call = credentialCall(this.api, action, participant);
    try {
      if (call) await firstValueFrom(call);
    } catch {
      // the list is read again below, so the row shows the credential as it is now
    }
    await this.load(true);
  }
}

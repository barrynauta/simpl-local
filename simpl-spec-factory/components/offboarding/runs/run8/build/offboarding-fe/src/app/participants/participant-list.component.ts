import { DatePipe } from '@angular/common';
import { Component, ElementRef, OnInit, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, ParamMap, Params, Router, RouterLink } from '@angular/router';
import { ApiService, PAGE_SIZE } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { ListStateService } from '../core/list-state.service';
import { DialogParticipant, KNOWN_STATUSES, Participant, ParticipantPage, ParticipantStatus } from '../core/models';
import { TextsService } from '../core/texts.service';
import { OffboardingDialogComponent, DialogClose, DialogStart } from '../offboarding/offboarding-dialog.component';
import { ActionButtonComponent } from '../shared/action-button.component';
import { StatusBadgeComponent } from '../shared/status-badge.component';
import { ActionView, canOffboard, canRepeat, credentialActions } from './participant-actions';

interface OpenDialog {
  participant: DialogParticipant;
  start: DialogStart;
}

/** Reads statuses= (repeated or comma separated) and page= (from 1) from the page address (U9, U22, m33). */
export function parseListQuery(query: ParamMap): { statuses: ParticipantStatus[]; page: number; dropped: boolean } {
  const raw = query
    .getAll('statuses')
    .flatMap((value) => value.split(','))
    .map((value) => value.trim())
    .filter((value) => value !== '');
  const statuses: ParticipantStatus[] = [];
  let dropped = false;
  for (const value of raw) {
    const upper = value.toUpperCase() as ParticipantStatus;
    if (KNOWN_STATUSES.includes(upper)) {
      if (!statuses.includes(upper)) {
        statuses.push(upper);
      }
    } else {
      dropped = true;
    }
  }
  const pageText = query.get('page');
  const page = pageText && /^\d+$/.test(pageText) && Number(pageText) >= 1 ? Number(pageText) : 1;
  return { statuses: KNOWN_STATUSES.filter((s) => statuses.includes(s)), page, dropped };
}

/** SC1 participant list (SCREENS.md). */
@Component({
  selector: 'app-participant-list',
  standalone: true,
  imports: [RouterLink, DatePipe, StatusBadgeComponent, ActionButtonComponent, OffboardingDialogComponent],
  templateUrl: './participant-list.component.html',
})
export class ParticipantListComponent implements OnInit {
  readonly texts = inject(TextsService);
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly listState = inject(ListStateService);
  private readonly host = inject(ElementRef<HTMLElement>);

  readonly knownStatuses = KNOWN_STATUSES;
  readonly statuses = signal<ParticipantStatus[]>([]);
  readonly page = signal(1);
  readonly invalidDropped = signal(false);
  readonly loading = signal(true);
  readonly loadError = signal(false);
  readonly data = signal<ParticipantPage | null>(null);
  readonly filterOpen = signal(false);
  readonly dialog = signal<OpenDialog | null>(null);
  readonly canManage = signal(false);
  private loadSeq = 0;

  readonly total = computed(() => this.data()?.total ?? this.data()?.items.length ?? 0);
  readonly pageCount = computed(() => Math.max(1, Math.ceil(this.total() / PAGE_SIZE)));
  readonly items = computed(() => this.data()?.items ?? []);

  ngOnInit(): void {
    this.canManage.set(this.auth.canManage());
    this.route.queryParamMap.subscribe((query) => this.onQuery(query));
  }

  private onQuery(query: ParamMap): void {
    const parsed = parseListQuery(query);
    if (parsed.dropped) {
      // Unknown statuses are dropped before the list is read, with a note (OFFB-20 AC11).
      this.invalidDropped.set(true);
      void this.router.navigate([], {
        relativeTo: this.route,
        queryParams: this.queryParams(parsed.statuses, parsed.page),
        replaceUrl: true,
      });
      return;
    }
    this.statuses.set(parsed.statuses);
    this.page.set(parsed.page);
    this.listState.save(this.queryParams(parsed.statuses, parsed.page));
    this.load();
  }

  queryParams(statuses: ParticipantStatus[], page: number): Params {
    return { statuses: statuses.length > 0 ? statuses : null, page: page > 1 ? page : null };
  }

  load(afterLoad?: () => void): void {
    const seq = ++this.loadSeq;
    this.loading.set(true);
    this.loadError.set(false);
    this.api.listParticipants(this.statuses(), this.page() - 1).subscribe({
      next: (answer) => {
        if (seq !== this.loadSeq) {
          return;
        }
        this.loading.set(false);
        this.data.set({ ...answer, items: answer.items ?? [] });
        const lastPage = Math.max(1, Math.ceil((answer.total ?? 0) / PAGE_SIZE));
        if ((answer.items ?? []).length === 0 && this.page() > lastPage) {
          this.goPage(lastPage, true);
          return;
        }
        setTimeout(() => (afterLoad ? afterLoad() : this.focusPending()));
      },
      error: () => {
        if (seq !== this.loadSeq) {
          return;
        }
        this.loading.set(false);
        this.loadError.set(true);
        if (afterLoad) {
          setTimeout(afterLoad);
        }
      },
    });
  }

  // ----- filter and pager -----

  setStatuses(statuses: ParticipantStatus[]): void {
    this.invalidDropped.set(false);
    const ordered = KNOWN_STATUSES.filter((s) => statuses.includes(s));
    void this.router.navigate([], { relativeTo: this.route, queryParams: this.queryParams(ordered, 1) });
  }

  toggleStatus(status: ParticipantStatus, checked: boolean): void {
    const current = this.statuses().filter((s) => s !== status);
    this.setStatuses(checked ? [...current, status] : current);
  }

  removeStatus(status: ParticipantStatus): void {
    this.setStatuses(this.statuses().filter((s) => s !== status));
  }

  clearFilter(): void {
    this.filterOpen.set(false);
    this.setStatuses([]);
  }

  goPage(page: number, replaceUrl = false): void {
    if (page < 1 || page > this.pageCount()) {
      return;
    }
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: this.queryParams(this.statuses(), page),
      replaceUrl,
    });
  }

  onFilterKeydown(event: KeyboardEvent): void {
    if (event.key === 'Escape' && this.filterOpen()) {
      event.stopPropagation();
      this.filterOpen.set(false);
      (this.host.nativeElement as HTMLElement).querySelector<HTMLElement>('#status-filter-toggle')?.focus();
    }
  }

  filterToggleLabel(): string {
    const aria = this.texts.t('participants.filter.status.aria');
    return this.statuses().length === 0 ? `${aria}: ${this.texts.t('participants.filter.status.all')}` : aria;
  }

  countText(): string {
    const total = this.total();
    return total === 1
      ? this.texts.t('participants.list.countOne')
      : this.texts.t('participants.list.count', { count: total });
  }

  // ----- actions -----

  actionsFor(participant: Participant): ActionView[] {
    return this.canManage() ? credentialActions(participant, ['revoke', 'suspend', 'reactivate']) : [];
  }

  canOffboard(participant: Participant): boolean {
    return canOffboard(participant, this.canManage());
  }

  canRepeat(participant: Participant): boolean {
    return canRepeat(participant, this.canManage());
  }

  runCredentialAction(participant: Participant, view: ActionView): void {
    const credentialId = participant.credential?.credentialId;
    if (!credentialId || !view.target) {
      return;
    }
    this.api.updateCredential(credentialId, view.target).subscribe({
      next: () => this.load(),
      error: () => this.load(),
    });
  }

  openDialog(participant: Participant, start: DialogStart): void {
    this.dialog.set({
      participant: { id: participant.id, organization: participant.organization, status: participant.status },
      start,
    });
  }

  /** After D1 closes, Cancel included, the list is read again with the same filter and page (P6, OFFB-20 AC10). */
  onDialogClosed(how: DialogClose): void {
    const open = this.dialog();
    this.dialog.set(null);
    const participantId = how === 'notFound' ? null : open?.participant.id ?? null;
    this.load(() => this.focusAfterDialog(participantId));
  }

  focusAfterDialog(participantId: string | null): void {
    const root = this.host.nativeElement as HTMLElement;
    const link = participantId ? root.querySelector<HTMLElement>(`[id="org-link-${participantId}"]`) : null;
    (link ?? root.querySelector<HTMLElement>('#participants-heading'))?.focus();
  }

  focusPending(): void {
    const pending = this.listState.pendingFocusParticipantId;
    if (pending !== null) {
      this.listState.pendingFocusParticipantId = null;
      this.focusAfterDialog(pending || null);
    }
  }
}

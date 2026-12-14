import { Injectable, computed, inject, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import type { OnboardingRequestPageResponse, OnboardingStatus } from '../../generated/onboarding-v1';
import { ApiService } from '../core/api.service';
import { type ParsedProblem, parseProblem } from '../core/problem';
import { type ListQueryState, STATUS_LABELS, STATUS_VALUES, type SortDirection, buildListQuery, hasActiveFilter } from '../core/request-rules';

export interface StatusOption {
  readonly value: string;
  readonly label: string;
}

const FILTER_DEBOUNCE_MS = 400;

/** State and loading of a paginated, filtered and sorted request list (applicant and NOTARY). */
// Provided per list component on purpose, so each list has its own state (see UI-NOTES.md).
// eslint-disable-next-line @angular-eslint/use-injectable-provided-in
@Injectable()
export class RequestListStore {
  readonly state = signal<ListQueryState>({ page: 0, size: 10, sortField: 'creationTimestamp', sortDirection: 'desc' });
  readonly loading = signal(false);
  readonly error = signal<ParsedProblem | null>(null);
  readonly result = signal<OnboardingRequestPageResponse | null>(null);
  readonly statusOptions = signal<StatusOption[]>(STATUS_VALUES.map((value) => ({ value, label: STATUS_LABELS[value] })));
  readonly rows = computed(() => this.result()?.content ?? []);
  readonly totalPages = computed(() => this.result()?.page?.totalPages ?? 0);
  readonly totalElements = computed(() => this.result()?.page?.totalElements ?? 0);
  readonly filtered = computed(() => hasActiveFilter(this.state()));

  private readonly api = inject(ApiService);
  private debounceHandle: ReturnType<typeof setTimeout> | undefined;
  private loadSequence = 0;

  async loadStatuses(): Promise<void> {
    try {
      const statuses: OnboardingStatus[] = await firstValueFrom(this.api.statuses().getStatus());
      const options = (statuses ?? [])
        .filter((s): s is OnboardingStatus & { value: NonNullable<OnboardingStatus['value']> } => s.value !== undefined)
        .map((s) => ({ value: s.value, label: s.label && s.label.trim() !== '' ? s.label : STATUS_LABELS[s.value] }));
      if (options.length > 0) {
        this.statusOptions.set(options);
      }
    } catch {
      // The fixed labels (D28) stay as options.
    }
  }

  async load(): Promise<void> {
    const sequence = ++this.loadSequence;
    const query = buildListQuery(this.state());
    this.loading.set(true);
    this.error.set(null);
    try {
      const page = await firstValueFrom(this.api.requests().search(query.page, query.size, query.sort, query.filter));
      if (sequence === this.loadSequence) {
        this.result.set(page);
      }
    } catch (error: unknown) {
      if (sequence === this.loadSequence) {
        this.result.set(null);
        this.error.set(parseProblem(error));
      }
    } finally {
      if (sequence === this.loadSequence) {
        this.loading.set(false);
      }
    }
  }

  update(patch: Partial<ListQueryState>, debounce = false): void {
    this.state.update((s) => ({ ...s, ...patch }));
    clearTimeout(this.debounceHandle);
    if (debounce) {
      this.debounceHandle = setTimeout(() => {
        void this.load();
      }, FILTER_DEBOUNCE_MS);
    } else {
      void this.load();
    }
  }

  setFilter(patch: Partial<Pick<ListQueryState, 'status' | 'email' | 'organization'>>, debounce = false): void {
    this.update({ ...patch, page: 0 }, debounce);
  }

  sortBy(field: string): void {
    const s = this.state();
    const direction: SortDirection = s.sortField === field && s.sortDirection === 'asc' ? 'desc' : 'asc';
    this.update({ sortField: field, sortDirection: direction });
  }

  ariaSort(field: string): 'ascending' | 'descending' | 'none' {
    const s = this.state();
    if (s.sortField !== field) {
      return 'none';
    }
    return s.sortDirection === 'asc' ? 'ascending' : 'descending';
  }

  resetFilters(): void {
    this.update({ status: undefined, email: undefined, organization: undefined, page: 0 });
  }
}
